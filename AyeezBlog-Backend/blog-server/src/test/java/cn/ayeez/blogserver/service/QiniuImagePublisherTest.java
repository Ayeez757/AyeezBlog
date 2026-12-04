package cn.ayeez.blogserver.service;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class QiniuImagePublisherTest {
    @Test
    void acceptsAndReencodesImagesWithinTheAllowedDimensions() throws Exception {
        var png = QiniuImagePublisher.sanitize(new ByteArrayInputStream(image(8, 12)));
        assertEquals("png", png.type());
        assertEquals(12, ImageIO.read(new ByteArrayInputStream(png.bytes())).getHeight());
        assertThrows(IllegalArgumentException.class, () ->
                QiniuImagePublisher.sanitize(new ByteArrayInputStream(new byte[]{1, 2, 3})));
        assertThrows(IllegalArgumentException.class, () ->
                QiniuImagePublisher.sanitize(new ByteArrayInputStream(image(4097, 1))));
    }

    private byte[] image(int width, int height) throws Exception {
        var out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB), "png", out);
        return out.toByteArray();
    }
}
