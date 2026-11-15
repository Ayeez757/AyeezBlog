package cn.ayeez.blogserver;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class ArticleSummaryAiStartupTest {

    @Test
    void disabledSummaryStartsWithoutApiKey() {
        try (var context = start(false, "")) {
            assertNull(context.getBeanProvider(ChatClient.Builder.class).getIfAvailable());
        }
    }

    @Test
    void enabledSummaryRegistersChatClient() {
        try (var context = start(true, "test-key")) {
            assertNotNull(context.getBean(ChatClient.Builder.class));
        }
    }

    private ConfigurableApplicationContext start(boolean enabled, String apiKey) {
        // 仅装配应用，测试不连接数据库或调用模型。
        return new SpringApplicationBuilder(BlogServerApplication.class)
                .web(WebApplicationType.NONE)
                .profiles("dev")
                .run("--hm.db.host=127.0.0.1", "--hm.db.username=test", "--hm.db.password=test",
                        "--hm.jwt.secret-key=" + UUID.randomUUID(), "--hm.deepseek.api-key=" + apiKey,
                        "--hm.deepseek.summary-enabled=" + enabled);
    }
}
