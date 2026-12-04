package cn.ayeez.blogserver.service;

import cn.ayeez.blogserver.config.QiniuProperties;
import com.qiniu.storage.Configuration;
import com.qiniu.storage.UploadManager;
import com.qiniu.util.Auth;
import com.qiniu.util.StringMap;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Semaphore;

@Service
@RequiredArgsConstructor
public class QiniuImagePublisher {
    public static final int MAX_BYTES = 8 * 1024 * 1024;
    private static final int MAX_DIMENSION = 4096;
    private static final long MAX_PIXELS = 12_000_000;
    private static final Set<String> DIRECTORIES = Set.of("covers", "talks");

    private final QiniuProperties properties;
    private final UploadManager uploads = imageUploads();
    private final Semaphore workers = new Semaphore(2);

    public record PublishedImage(String key, String url) {
    }

    record ImageData(byte[] bytes, String type) {
    }

    public PublishedImage publish(String directory, InputStream input) throws IOException {
        if (!DIRECTORIES.contains(directory)) {
            throw new IllegalArgumentException("不支持的上传用途");
        }
        if (!StringUtils.hasText(properties.getAccessKey()) || !StringUtils.hasText(properties.getSecretKey())
                || !StringUtils.hasText(properties.getBucket()) || !StringUtils.hasText(properties.getDomain())) {
            throw new IOException("Image storage is not configured");
        }
        if (!workers.tryAcquire()) {
            throw new IllegalStateException("图片上传繁忙，请稍后再试");
        }
        try {
            ImageData image;
            try {
                image = sanitize(input);
            } catch (IOException e) {
                throw new IllegalArgumentException("图片无法解码", e);
            }
            String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
            String key = directory + "/" + date + "/" + UUID.randomUUID() + "." + image.type();
            String mime = "image/" + image.type();
            StringMap policy = new StringMap().put("insertOnly", 1).put("detectMime", 1)
                    .put("fsizeLimit", MAX_BYTES).put("mimeLimit", mime);
            String token = Auth.create(properties.getAccessKey(), properties.getSecretKey())
                    .uploadToken(properties.getBucket(), key, 180, policy);
            var response = uploads.put(image.bytes(), key, token, null, mime, true);
            if (!response.isOK()) {
                throw new IOException("Image storage rejected the file: " + response.statusCode);
            }
            String domain = properties.getDomain().trim().replaceAll("/+$", "");
            if (!domain.startsWith("https://")) {
                domain = "https://" + domain.replaceFirst("^http://", "");
            }
            return new PublishedImage(key, domain + "/" + key);
        } finally {
            workers.release();
        }
    }

    private static UploadManager imageUploads() {
        Configuration config = new Configuration();
        config.useHttpsDomains = true;
        config.connectTimeout = 10;
        config.readTimeout = 25;
        config.writeTimeout = 25;
        return new UploadManager(config);
    }

    static ImageData sanitize(InputStream input) throws IOException {
        try (var source = new MemoryCacheImageInputStream(input)) {
            var readers = ImageIO.getImageReaders(source);
            if (!readers.hasNext()) throw new IllegalArgumentException("仅支持有效的 JPEG 或 PNG 图片");
            ImageReader reader = readers.next();
            try {
                String type = reader.getFormatName().toLowerCase(Locale.ROOT);
                if (!Set.of("png", "jpeg").contains(type)) {
                    throw new IllegalArgumentException("仅支持有效的 JPEG 或 PNG 图片");
                }
                reader.setInput(source, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width > MAX_DIMENSION || height > MAX_DIMENSION || (long) width * height > MAX_PIXELS) {
                    throw new IllegalArgumentException("图片尺寸超限");
                }
                var image = reader.read(0);
                try {
                    var output = new ByteArrayOutputStream();
                    if (!ImageIO.write(image, type, output) || output.size() > MAX_BYTES) {
                        throw new IllegalArgumentException("重新编码后的图片超过 8 MB");
                    }
                    return new ImageData(output.toByteArray(), type);
                } finally {
                    image.flush();
                }
            } finally {
                reader.dispose();
            }
        }
    }
}
