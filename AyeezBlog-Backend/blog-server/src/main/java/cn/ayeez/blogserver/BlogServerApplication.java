package cn.ayeez.blogserver;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.ai.model.chat.client.autoconfigure.ChatClientAutoConfiguration;
import org.springframework.ai.model.openai.autoconfigure.OpenAiChatAutoConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.server.servlet.context.ServletComponentScan;


@ServletComponentScan({"cn.ayeez.blogserver", "cn.ayeez.blogcommon"})
@SpringBootApplication(exclude = {OpenAiChatAutoConfiguration.class, ChatClientAutoConfiguration.class}, scanBasePackages = {
        "cn.ayeez.blogserver",
        "cn.ayeez.blogcommon"
})
@MapperScan("cn.ayeez.blogserver.mapper") // 扫描Mapper接口
public class BlogServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(BlogServerApplication.class, args);
    }

}
