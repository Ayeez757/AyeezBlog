package cn.ayeez.blogserver.service;

import cn.ayeez.blogcommon.util.Result;
import cn.ayeez.blogpojo.entity.BlogCategory;
import cn.ayeez.blogpojo.entity.BlogTag;
import cn.ayeez.blogserver.mapper.BlogCategoryMapper;
import cn.ayeez.blogserver.mapper.BlogTagMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 分类和标签写入规则，供管理端和文章保存共用。
 */
@Service
@RequiredArgsConstructor
public class TaxonomyService {

    private final BlogCategoryMapper categoryMapper;
    private final BlogTagMapper tagMapper;

    @Transactional
    public Result<Void> addCategory(BlogCategory category) {
        if (category == null || !StringUtils.hasText(category.getName())) {
            return Result.error(400, "分类名称不能为空");
        }
        category.setName(category.getName().trim());
        if (categoryMapper.findByParentAndName(category.getParentId(), category.getName()) != null) {
            return Result.error(400, "同级分类名称已存在");
        }
        insertCategory(category);
        return Result.success();
    }

    @Transactional
    public Result<Void> updateCategory(BlogCategory category) {
        if (category == null || category.getId() == null) {
            return Result.error(400, "分类ID不能为空");
        }
        if (!StringUtils.hasText(category.getName())) {
            return Result.error(400, "分类名称不能为空");
        }
        category.setName(category.getName().trim());
        categoryMapper.update(category);
        return Result.success();
    }

    @Transactional
    public Result<Void> deleteCategory(Long id) {
        if (id == null) {
            return Result.error(400, "分类ID不能为空");
        }
        categoryMapper.deleteById(id);
        return Result.success();
    }

    @Transactional
    public Result<Void> addTag(BlogTag tag) {
        if (tag == null || !StringUtils.hasText(tag.getName())) {
            return Result.error(400, "标签名称不能为空");
        }
        tag.setName(tag.getName().trim());
        if (tagMapper.findByName(tag.getName()) != null) {
            return Result.error(400, "标签名称已存在");
        }
        tagMapper.insert(tag);
        return Result.success();
    }

    @Transactional
    public Result<Void> updateTag(BlogTag tag) {
        if (tag == null || tag.getId() == null) {
            return Result.error(400, "标签ID不能为空");
        }
        if (!StringUtils.hasText(tag.getName())) {
            return Result.error(400, "标签名称不能为空");
        }
        tag.setName(tag.getName().trim());
        tagMapper.update(tag);
        return Result.success();
    }

    @Transactional
    public Result<Void> deleteTag(Long id) {
        if (id == null) {
            return Result.error(400, "标签ID不能为空");
        }
        tagMapper.deleteById(id);
        return Result.success();
    }

    /**
     * 在文章事务内逐级查找或创建分类，返回叶子分类 ID。
     */
    public Long resolveCategoryPath(List<String> categories) {
        if (categories == null) {
            return null;
        }
        Long parentId = null;
        for (String value : categories) {
            if (!StringUtils.hasText(value)) {
                continue;
            }
            String name = value.trim();
            BlogCategory category = categoryMapper.findByParentAndName(parentId, name);
            if (category == null) {
                category = new BlogCategory();
                category.setParentId(parentId);
                category.setName(name);
                insertCategory(category);
            }
            parentId = category.getId();
        }
        return parentId;
    }

    public Long resolveTagId(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String name = value.trim();
        BlogTag tag = tagMapper.findByName(name);
        if (tag == null) {
            tag = new BlogTag();
            tag.setName(name);
            tagMapper.insert(tag);
        }
        return tag.getId();
    }

    private void insertCategory(BlogCategory category) {
        if (category.getSort() == null) {
            category.setSort(0);
        }
        categoryMapper.insert(category);
    }
}
