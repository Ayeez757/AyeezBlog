package cn.ayeez.blogserver;

import cn.ayeez.blogserver.mapper.BlogPostTagMapper;
import cn.ayeez.blogserver.mapper.PostMapper;
import cn.ayeez.blogserver.service.postServer.Impl.PostServerImpl;
import cn.ayeez.blogserver.service.postServer.PostService;
import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class PostDeleteTransactionTest {

    @Test
    void rollsBackTagRemovalWhenDeletingThePostFails() {
        var removedTags = new AtomicBoolean();
        var rolledBack = new AtomicBoolean();
        var tags = (BlogPostTagMapper) Proxy.newProxyInstance(BlogPostTagMapper.class.getClassLoader(),
                new Class<?>[]{BlogPostTagMapper.class}, (proxy, method, args) -> {
                    assertEquals("deleteByPostId", method.getName());
                    assertTrue(TransactionSynchronizationManager.isActualTransactionActive());
                    removedTags.set(true);
                    return null;
                });
        var posts = (PostMapper) Proxy.newProxyInstance(PostMapper.class.getClassLoader(),
                new Class<?>[]{PostMapper.class}, (proxy, method, args) -> {
                    assertEquals("delete", method.getName());
                    assertTrue(removedTags.get());
                    throw new DataIntegrityViolationException("模拟删除文章失败");
                });
        var transactions = new AbstractPlatformTransactionManager() {
            @Override
            protected Object doGetTransaction() {
                return new Object();
            }

            @Override
            protected void doBegin(Object transaction, TransactionDefinition definition) {
            }

            @Override
            protected void doCommit(DefaultTransactionStatus status) {
                fail("删除失败时不应提交");
            }

            @Override
            protected void doRollback(DefaultTransactionStatus status) {
                rolledBack.set(true);
            }
        };
        var factory = new ProxyFactory(new PostServerImpl(posts, null, tags, null, null));
        factory.addAdvice(new TransactionInterceptor(transactions, new AnnotationTransactionAttributeSource()));
        var service = (PostService) factory.getProxy();

        assertThrows(DataIntegrityViolationException.class, () -> service.delete("example"));
        assertTrue(rolledBack.get());
    }
}
