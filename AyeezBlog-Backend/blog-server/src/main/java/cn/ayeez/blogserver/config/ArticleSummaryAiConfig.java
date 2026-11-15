package cn.ayeez.blogserver.config;

import org.springframework.ai.model.chat.client.autoconfigure.ChatClientAutoConfiguration;
import org.springframework.ai.model.openai.autoconfigure.OpenAiChatAutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({ArticleSummaryAiProperties.class, ArticleCoverImageProperties.class})
public class ArticleSummaryAiConfig {

    /** 仅在启用文章简介时装配 DeepSeek 对话模型。 */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(prefix = "blog.ai.summary", name = "enabled", havingValue = "true")
    @Import({OpenAiChatAutoConfiguration.class, ChatClientAutoConfiguration.class})
    static class ChatModelConfig {
    }
}
