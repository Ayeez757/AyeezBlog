package cn.ayeez.blogserver;

import cn.ayeez.blogpojo.dto.request.PostBody;
import cn.ayeez.blogserver.config.ArticleSummaryAiProperties;
import cn.ayeez.blogserver.mapper.BlogPostTagMapper;
import cn.ayeez.blogserver.mapper.PostMapper;
import cn.ayeez.blogserver.service.TaxonomyService;
import cn.ayeez.blogserver.service.ai.ArticleSummaryAiService;
import cn.ayeez.blogserver.service.postServer.Impl.PostServerImpl;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PostShortLinkTest {

    @Test
    void keepsRequestedIdAndDoesNotRetryWhenItIsTaken() {
        var insertedIds = new ArrayList<String>();
        var service = serviceWithInsert(post -> {
            insertedIds.add(post.getId());
            if (insertedIds.size() == 2) {
                throw new DuplicateKeyException("短链接已存在");
            }
        });
        PostBody body = new PostBody();
        body.setId("my-post");

        service.add(body);
        assertThrows(DuplicateKeyException.class, () -> service.add(body));
        assertEquals(List.of("my-post", "my-post"), insertedIds);
    }

    @Test
    void retriesInsertOnGeneratedIdCollision() {
        var insertedIds = new ArrayList<String>();
        var service = serviceWithInsert(post -> {
            insertedIds.add(post.getId());
            if (insertedIds.size() == 1) {
                throw new DuplicateKeyException("生成的短链接碰撞");
            }
        });

        service.add(new PostBody());
        assertEquals(2, insertedIds.size());
        assertTrue(insertedIds.stream().allMatch(id -> id.matches("[0-9a-f]{6}")));
    }

    private PostServerImpl serviceWithInsert(Consumer<PostBody> insert) {
        PostMapper posts = (PostMapper) Proxy.newProxyInstance(PostMapper.class.getClassLoader(),
                new Class<?>[]{PostMapper.class}, (proxy, method, args) -> {
                    assertEquals("add", method.getName());
                    insert.accept((PostBody) args[0]);
                    return null;
                });
        BlogPostTagMapper tags = new BlogPostTagMapper() {
            @Override
            public void deleteByPostId(String postId) {
            }

            @Override
            public void insertBatch(String postId, List<Long> tagIds) {
            }
        };
        var summaries = new ArticleSummaryAiService(null, new ArticleSummaryAiProperties(), null);
        return new PostServerImpl(posts, new TaxonomyService(null, null), tags, summaries, null);
    }
}
