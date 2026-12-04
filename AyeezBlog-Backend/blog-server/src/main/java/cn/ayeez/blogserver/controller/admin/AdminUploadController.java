package cn.ayeez.blogserver.controller.admin;

import cn.ayeez.blogcommon.util.Result;
import cn.ayeez.blogserver.service.QiniuImagePublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/upload")
public class AdminUploadController {
    private final QiniuImagePublisher publisher;

    @PostMapping("/qiniu/image")
    public Result<QiniuImagePublisher.PublishedImage> upload(
            @RequestParam MultipartFile file, @RequestParam String dir) {
        if (file.isEmpty() || file.getSize() > QiniuImagePublisher.MAX_BYTES) {
            return Result.error(400, "图片为空或超过 8 MB");
        }
        try (var input = file.getInputStream()) {
            var image = publisher.publish(dir, input);
            log.info("管理员图片已发布，key={}", image.key());
            return Result.success(image);
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        } catch (IllegalStateException e) {
            return Result.error(429, e.getMessage());
        } catch (IOException e) {
            log.warn("图片处理或存储失败，type={}", e.getClass().getSimpleName());
            return Result.error(502, "无法处理或保存图片");
        }
    }
}
