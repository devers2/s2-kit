package io.github.devers2.s2kit.support;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

/** reencodeToFit — 작은 사진도 다시 저장해 EXIF(GPS 등)를 남기지 않는다. */
class S2ImageReencodeTest {

    /** 작은 JPEG 에 EXIF(APP1) 조각을 끼운다 */
    private static byte[] jpegWithExif(int width, int height) throws Exception {
        var out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), "jpg", out);
        byte[] jpeg = out.toByteArray();
        byte[] payload = "Exif\0\0GPS-LOCATION-37.5,127.0".getBytes(StandardCharsets.ISO_8859_1);
        int length = payload.length + 2;
        var withExif = new ByteArrayOutputStream();
        withExif.write(jpeg, 0, 2); // SOI
        withExif.write(new byte[] { (byte) 0xFF, (byte) 0xE1, (byte) (length >> 8), (byte) length });
        withExif.write(payload);
        withExif.write(jpeg, 2, jpeg.length - 2);
        return withExif.toByteArray();
    }

    private static boolean contains(byte[] data, String text) {
        return new String(data, StandardCharsets.ISO_8859_1).contains(text);
    }

    @Test
    void 작은_사진도_EXIF_를_지운다() throws Exception {
        byte[] original = jpegWithExif(40, 30);
        assertTrue(contains(original, "GPS-LOCATION"));
        // resizeToFit 은 바꿀 것이 없으면 원본 그대로(EXIF 남음)
        assertArrayEquals(original, S2ImageUtil.resizeToFit(original, 2048, 2048));

        byte[] cleaned = S2ImageUtil.reencodeToFit(original, 2048, 2048);
        assertFalse(contains(cleaned, "GPS-LOCATION"));
        assertFalse(contains(cleaned, "Exif"));
        BufferedImage read = ImageIO.read(new ByteArrayInputStream(cleaned));
        assertEquals(40, read.getWidth());
        assertEquals(30, read.getHeight());
    }

    @Test
    void 큰_사진은_줄인다() throws Exception {
        byte[] cleaned = S2ImageUtil.reencodeToFit(jpegWithExif(400, 200), 100, 100);
        BufferedImage read = ImageIO.read(new ByteArrayInputStream(cleaned));
        assertEquals(100, read.getWidth());
        assertEquals(50, read.getHeight());
    }
}
