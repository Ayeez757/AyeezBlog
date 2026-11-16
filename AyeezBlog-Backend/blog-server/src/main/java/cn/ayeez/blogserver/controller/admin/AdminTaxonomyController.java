package cn.ayeez.blogserver.controller.admin;

import cn.ayeez.blogcommon.util.Result;
import cn.ayeez.blogpojo.entity.BlogCategory;
import cn.ayeez.blogpojo.entity.BlogTag;
import cn.ayeez.blogpojo.entity.Post;
import cn.ayeez.blogserver.mapper.BlogCategoryMapper;
import cn.ayeez.blogserver.mapper.BlogTagMapper;
import cn.ayeez.blogserver.mapper.PostMapper;
import cn.ayeez.blogserver.service.TaxonomyService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/admin")
public class AdminTaxonomyController {

    private final BlogCategoryMapper blogCategoryMapper;

    private final BlogTagMapper blogTagMapper;

    private final PostMapper postMapper;

    private final TaxonomyService taxonomyService;

    /**
     * 查看分类列表
     *
     * @param keyword 分类名称关键字（可选）
     * @return 分类列表
     */
    @GetMapping("/category/list")
    public Result listCategory(@RequestParam(required = false) String keyword) {
        List<BlogCategory> list = blogCategoryMapper.list(keyword);
        return Result.success(list);
    }

    /**
     * 添加分类
     *
     * @param category 分类信息
     * @return 添加结果
     */
    @PostMapping("/category/add")
    public Result addCategory(@RequestBody BlogCategory category) {
        return taxonomyService.addCategory(category);
    }

    /**
     * 修改分类
     *
     * @param category 分类信息（需包含 ID）
     * @return 修改结果
     */
    @PutMapping("/category/update")
    public Result updateCategory(@RequestBody BlogCategory category) {
        return taxonomyService.updateCategory(category);
    }

    /**
     * 删除分类
     *
     * @param id 分类 ID
     * @return 删除结果
     */
    @DeleteMapping("/category/delete")
    public Result deleteCategory(@RequestParam Long id) {
        return taxonomyService.deleteCategory(id);
    }

    /**
     * 查看标签列表
     *
     * @param keyword 标签名称关键字（可选）
     * @return 标签列表
     */
    @GetMapping("/tag/list")
    public Result listTag(@RequestParam(required = false) String keyword) {
        List<BlogTag> list = blogTagMapper.list(keyword);
        return Result.success(list);
    }

    /**
     * 查看分类下的文章列表
     *
     * @param id 分类 ID
     * @return 文章列表
     */
    @GetMapping("/category/posts")
    public Result listCategoryPosts(@RequestParam Long id) {
        if (id == null) {
            return Result.error(400, "分类ID不能为空");
        }
        List<Post> posts = postMapper.listByCategoryId(id);
        return Result.success(posts);
    }

    /**
     * 查看标签下的文章列表
     *
     * @param id 标签 ID
     * @return 文章列表
     */
    @GetMapping("/tag/posts")
    public Result listTagPosts(@RequestParam Long id) {
        if (id == null) {
            return Result.error(400, "标签ID不能为空");
        }
        List<Post> posts = postMapper.listByTagId(id);
        return Result.success(posts);
    }

    /**
     * 添加标签。
     *
     * @param tag 标签信息
     * @return 添加结果
     */
    @PostMapping("/tag/add")
    public Result addTag(@RequestBody BlogTag tag) {
        return taxonomyService.addTag(tag);
    }

    /**
     * 修改标签
     *
     * @param tag 标签信息（需包含 ID）
     * @return 修改结果
     */
    @PutMapping("/tag/update")
    public Result updateTag(@RequestBody BlogTag tag) {
        return taxonomyService.updateTag(tag);
    }

    /**
     * 删除标签
     *
     * @param id 标签 ID
     * @return 删除结果
     */
    @DeleteMapping("/tag/delete")
    public Result deleteTag(@RequestParam Long id) {
        return taxonomyService.deleteTag(id);
    }
}
