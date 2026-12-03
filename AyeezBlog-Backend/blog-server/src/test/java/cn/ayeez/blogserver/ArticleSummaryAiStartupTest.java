package cn.ayeez.blogserver;

import cn.ayeez.blogserver.service.ai.ArticleSummaryAiService;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArticleSummaryAiStartupTest {

    @Test
    void disabledSummaryStartsWithoutApiKey() {
        try (var context = start(false, "", "http://127.0.0.1")) {
            assertNull(context.getBeanProvider(ChatClient.Builder.class).getIfAvailable());
        }
    }

    @Test
    void enabledSummaryReadsAnOpenAiCompatibleResponse() throws IOException {
        var requestPath = new AtomicReference<String>();
        var model = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        model.createContext("/", exchange -> {
            try (exchange) {
                requestPath.set(exchange.getRequestURI().getPath());
                byte[] response = """
                        {"id":"test","object":"chat.completion","created":1,"model":"deepseek-chat",
                        "choices":[{"index":0,"message":{"role":"assistant","content":"测试简介"},"finish_reason":"stop"}]}
                        """.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, response.length);
                exchange.getResponseBody().write(response);
            }
        });
        model.start();
        String baseUrl = "http://127.0.0.1:" + model.getAddress().getPort();
        try (var context = start(true, "test-key", baseUrl)) {
            var summaries = context.getBean(ArticleSummaryAiService.class);
            assertEquals("测试简介", summaries.generate("标题", "正文"));
            assertTrue(requestPath.get().endsWith("/chat/completions"));
        } finally {
            model.stop(0);
        }
    }

    private ConfigurableApplicationContext start(boolean enabled, String apiKey, String baseUrl) {
        // 测试模型使用本地地址，启动阶段无需连接数据库。
        return new SpringApplicationBuilder(BlogServerApplication.class)
                .web(WebApplicationType.NONE)
                .profiles("dev")
                .run("--hm.db.host=127.0.0.1", "--hm.db.username=test", "--hm.db.password=test",
                        "--hm.jwt.secret-key=" + UUID.randomUUID(), "--hm.deepseek.api-key=" + apiKey,
                        "--hm.deepseek.summary-enabled=" + enabled, "--spring.ai.openai.base-url=" + baseUrl);
    }
}
