package cn.ayeez.blogserver.service.postServer.Impl;

import cn.ayeez.blogcommon.util.AbbrlinkUtil;
import cn.ayeez.blogpojo.dto.request.PostBody;
import cn.ayeez.blogpojo.dto.request.PostQueryParam;
import cn.ayeez.blogpojo.dto.response.PageResult;
import cn.ayeez.blogpojo.entity.Post;
import cn.ayeez.blogpojo.entity.BlogCategory;
import cn.ayeez.blogpojo.entity.BlogTag;
import cn.ayeez.blogserver.mapper.BlogCategoryMapper;
import cn.ayeez.blogserver.mapper.BlogPostTagMapper;
import cn.ayeez.blogserver.mapper.BlogTagMapper;
import cn.ayeez.blogserver.mapper.PostMapper;
import cn.ayeez.blogserver.runtime.RuntimeConfig;
import cn.ayeez.blogserver.runtime.RuntimeConfigManager;
import cn.ayeez.blogserver.service.ai.ArticleSummaryAiService;
import cn.ayeez.blogserver.service.postServer.PostService;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class PostServerImpl implements PostService {

    private final PostMapper postMapper;
    private final BlogCategoryMapper blogCategoryMapper;
    private final BlogTagMapper blogTagMapper;
    private final BlogPostTagMapper blogPostTagMapper;
    private final ArticleSummaryAiService articleSummaryAiService;
    private final RuntimeConfigManager runtimeConfigManager;

    /**
     * 获取文章列表（详细）
     * 包括：文章标题、作者、发布时间、更新时间、分类、标签、阅读数、点赞数、评论数、封面
     *
     * @param queryParam 分页与筛选参数
     * @return 文章分页结果
     */
    @Override
    public PageResult<Post> listDetail(PostQueryParam queryParam) {
        // 兼容前端传参：优先使用 title；若为空则回退到 keyword
        if (queryParam.getTitle() == null || queryParam.getTitle().trim().isEmpty()) {
            if (queryParam.getKeyword() != null && !queryParam.getKeyword().trim().isEmpty()) {
                queryParam.setTitle(queryParam.getKeyword().trim());
            }
        } else {
            queryParam.setTitle(queryParam.getTitle().trim());
        }

        // 热重载业务差异演示策略：
        // - strictModeEnabled=false：沿用前端传入 pageSize（若非法则回退运行时配置）
        // - strictModeEnabled=true：强制使用 runtime-config.yml 的 pageSize，保证前端也能直观看到热重载效果
        RuntimeConfig runtimeConfig = runtimeConfigManager.getCurrent();
        Integer requestedPageSize = queryParam.getPageSize();
        int runtimePageSize = runtimeConfig.getPostPageSize();
        boolean strictModeEnabled = runtimeConfig.isStrictModeEnabled();

        int effectivePageSize = strictModeEnabled || requestedPageSize == null || requestedPageSize <= 0
                ? runtimePageSize : Math.min(requestedPageSize, 50);

        log.info("文章分页大小决策：strictModeEnabled={}, requestedPageSize={}, runtimePageSize={}, effectivePageSize={}",
                strictModeEnabled, requestedPageSize, runtimePageSize, effectivePageSize);

        // 开启分页
        int page = queryParam.getPage() == null ? 1 : Math.max(queryParam.getPage(), 1);
        PageHelper.startPage(page, effectivePageSize);

        // 根据查询条件执行查询（这里简化处理，实际应该根据参数动态构建SQL）
        List<Post> postList = postMapper.pages(queryParam);

        // 获取分页信息
        Page<Post> p = (Page<Post>) postList;

        // 构造返回结果
        return new PageResult<>(p.getTotal(), p.getResult(), effectivePageSize);
    }

    /**
     * 根据ID获取文章
     *
     * @param id 文章 ID
     * @return 文章详情
     */
    @Override
    public Post get(String id) {
        Post post = postMapper.get(id);
        return post;
    }

    /**
     * 添加文章
     *
     * @param postBody 文章新增参数
     */
    @Override
    @Transactional
    public void add(PostBody postBody) {
        String requestedId = postBody.getId() == null ? "" : postBody.getId().trim();
        if (!requestedId.isEmpty() && !requestedId.matches("[A-Za-z0-9_-]{1,64}")) {
            throw new IllegalArgumentException("短链接须由 1 到 64 位字母、数字、横线或下划线组成");
        }
        normalizeCardBadges(postBody);
        articleSummaryAiService.fillDescriptionIfBlank(postBody);
        // 1. 解析并落库分类，得到最终 categoryId
        Long categoryId = resolveCategoryId(postBody.getCategories());
        postBody.setCategoryId(categoryId);

        // 2. 指定短链时直接插入，由主键约束判定是否被占用。
        if (!requestedId.isEmpty()) {
            postBody.setId(requestedId);
            postMapper.add(postBody);
        } else {
            insertWithGeneratedId(postBody);
        }

        // 3. 处理标签：创建不存在的标签，并写入 blog_post_tag 关联表
        syncPostTags(postBody.getId(), postBody.getTags());
        log.info("添加文章成功，id：{}", postBody.getId());
    }

    private void insertWithGeneratedId(PostBody postBody) {
        for (int attempt = 1; ; attempt++) {
            postBody.setId(AbbrlinkUtil.getShortUrl());
            try {
                postMapper.add(postBody);
                return;
            } catch (DuplicateKeyException e) {
                // 并发写入发生主键冲突时，换一个短链再试。
                if (attempt == 10) {
                    throw new DuplicateKeyException("生成短链接失败，请重试", e);
                }
            }
        }
    }

    /**
     * 更新文章主体信息、分类与标签关联。
     *
     * @param postBody 文章更新参数
     */
    @Override
    @Transactional
    public void update(PostBody postBody) {
        log.info("更新文章，id：{}", postBody.getId());
        if (postBody.getId() == null || postBody.getId().isEmpty()) {
            throw new IllegalArgumentException("更新文章时，id 不能为空");
        }
        normalizeCardBadges(postBody);
        articleSummaryAiService.fillDescriptionIfBlank(postBody);

        // 1. 更新分类
        Long categoryId = resolveCategoryId(postBody.getCategories());
        postBody.setCategoryId(categoryId);

        // 2. 更新文章主体
        postMapper.update(postBody);

        // 3. 同步标签关联
        syncPostTags(postBody.getId(), postBody.getTags());
    }

    /**
     * 删除文章及其标签关联关系。
     *
     * @param id 文章 ID
     */
    @Override
    public void delete(String id) {
        // 先删除标签关联，再删除文章
        blogPostTagMapper.deleteByPostId(id);
        postMapper.delete(id);
    }

    /**
     * 解析分类路径（categories）为最终的分类ID：
     *  - 按顺序依次解析/创建 parent_id + name
     *  - 返回最后一个（叶子节点）的 ID
     *
     * @param categories 分类路径名称集合
     * @return 叶子分类 ID，若为空则返回 null
     */
    private Long resolveCategoryId(java.util.List<String> categories) {
        if (categories == null || categories.isEmpty()) {
            return null;
        }
        Long parentId = null;
        Long currentId = null;
        for (String rawName : categories) {
            if (rawName == null) continue;
            String name = rawName.trim();
            if (name.isEmpty()) continue;

            BlogCategory existing = blogCategoryMapper.findByParentAndName(parentId, name);
            if (existing == null) {
                BlogCategory cat = new BlogCategory();
                cat.setParentId(parentId);
                cat.setName(name);
                cat.setSort(0);
                blogCategoryMapper.insert(cat);
                currentId = cat.getId();
            } else {
                currentId = existing.getId();
            }
            parentId = currentId;
        }
        return currentId;
    }

    /**
     * 同步文章标签：
     *  - 根据名称查找/创建 blog_tag
     *  - 清空原有关联
     *  - 重新插入 blog_post_tag
     *
     * @param postId   文章 ID
     * @param tagNames 标签名称集合
     */
    private void syncPostTags(String postId, java.util.List<String> tagNames) {
        if (postId == null || postId.isEmpty()) {
            return;
        }

        // 删除旧关联
        blogPostTagMapper.deleteByPostId(postId);

        if (tagNames == null || tagNames.isEmpty()) {
            return;
        }

        java.util.List<Long> tagIds = new java.util.ArrayList<>();
        for (String rawName : tagNames) {
            if (rawName == null) continue;
            String name = rawName.trim();
            if (name.isEmpty()) continue;

            BlogTag tag = blogTagMapper.findByName(name);
            if (tag == null) {
                tag = new BlogTag();
                tag.setName(name);
                blogTagMapper.insert(tag);
            }
            if (tag.getId() != null) {
                tagIds.add(tag.getId());
            }
        }

        if (!tagIds.isEmpty()) {
            blogPostTagMapper.insertBatch(postId, tagIds);
        }
    }

    /**
     * 卡片角标布尔字段未传时默认 false，避免写入 null 与列 NOT NULL 冲突。
     */
    private void normalizeCardBadges(PostBody postBody) {
        if (postBody == null) {
            return;
        }
        if (postBody.getPinned() == null) {
            postBody.setPinned(false);
        }
        if (postBody.getFeatured() == null) {
            postBody.setFeatured(false);
        }
        if (postBody.getEditing() == null) {
            postBody.setEditing(false);
        }
        if (postBody.getWater() == null) {
            postBody.setWater(false);
        }
    }

//    @Override
//    public void update(PostBody postBody) {
//        if (postBody == null || postBody.getId() == null || postBody.getId().isEmpty()) {
//            throw new RuntimeException("文章ID不能为空");
//        }
//        if (postMapper.get(postBody.getId()) == null) {
//            throw new RuntimeException("文章不存在，无法更新");
//        }
//        postMapper.update(postBody);
//    }
}




