package io.github.devers2.s2kit.support;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Random;
import java.util.zip.CRC32;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

import io.github.devers2.s2util.exception.S2RuntimeException;

/** sanitizeToFit — 이미 작고 바로 선 JPEG·PNG 는 다시 압축하지 않고 메타데이터만 뗀다. 그 밖에는 다시 저장(불투명하면 JPEG). */
class S2ImageSanitizeTest {

    /** 잡음 그림 — 압축 데이터 안에 0xFF(채움 바이트)가 많이 생겨 스캔 구간 처리를 함께 시험한다 */
    private static BufferedImage noise(int width, int height, int type) {
        var image = new BufferedImage(width, height, type);
        var random = new Random(7);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                image.setRGB(x, y, type == BufferedImage.TYPE_INT_ARGB ? random.nextInt() : random.nextInt() | 0xFF000000);
            }
        }
        return image;
    }

    private static byte[] write(BufferedImage image, String format) throws Exception {
        var out = new ByteArrayOutputStream();
        ImageIO.write(image, format, out);
        return out.toByteArray();
    }

    /** SOI 바로 뒤에 조각(표시 + 내용)을 끼운다 */
    private static byte[] insertJpegSegment(byte[] jpeg, int marker, String payload) {
        byte[] data = payload.getBytes(StandardCharsets.ISO_8859_1);
        int length = data.length + 2;
        var out = new ByteArrayOutputStream();
        out.write(jpeg, 0, 2);
        out.write(new byte[] { (byte) 0xFF, (byte) marker, (byte) (length >> 8), (byte) length }, 0, 4);
        out.write(data, 0, data.length);
        out.write(jpeg, 2, jpeg.length - 2);
        return out.toByteArray();
    }

    /** IHDR 바로 뒤(33바이트 위치)에 PNG 조각을 끼운다 */
    private static byte[] insertPngChunk(byte[] png, String type, String text) {
        byte[] data = text.getBytes(StandardCharsets.ISO_8859_1);
        byte[] head = type.getBytes(StandardCharsets.US_ASCII);
        var crc = new CRC32();
        crc.update(head);
        crc.update(data);
        var out = new ByteArrayOutputStream();
        out.write(png, 0, 33);
        out.write(new byte[] { 0, 0, (byte) (data.length >> 8), (byte) data.length }, 0, 4);
        out.write(head, 0, 4);
        out.write(data, 0, data.length);
        long c = crc.getValue();
        out.write(new byte[] { (byte) (c >> 24), (byte) (c >> 16), (byte) (c >> 8), (byte) c }, 0, 4);
        out.write(png, 33, png.length - 33);
        return out.toByteArray();
    }

    private static byte[] concat(byte[] a, String tail) {
        byte[] b = tail.getBytes(StandardCharsets.ISO_8859_1);
        byte[] out = new byte[a.length + b.length];
        System.arraycopy(a, 0, out, 0, a.length);
        System.arraycopy(b, 0, out, a.length, b.length);
        return out;
    }

    private static boolean contains(byte[] data, String text) {
        return new String(data, StandardCharsets.ISO_8859_1).contains(text);
    }

    @Test
    void 작은_JPEG_는_다시_압축하지_않고_EXIF_주석_꼬리만_뗀다() throws Exception {
        byte[] plain = write(noise(300, 200, BufferedImage.TYPE_INT_RGB), "jpg");
        byte[] dirty = insertJpegSegment(plain, 0xE1, "Exif\0\0GPS-LOCATION-37.5,127.0");
        dirty = insertJpegSegment(dirty, 0xFE, "SECRET-COMMENT");
        dirty = insertJpegSegment(dirty, 0xE2, "NOT-ICC-DATA");
        dirty = concat(dirty, "HIDDEN-AFTER-EOI");

        byte[] clean = S2ImageUtil.sanitizeToFit(dirty, 2048, 2048);
        // 그림 데이터는 손대지 않았으므로 메타데이터를 끼우기 전 JPEG 와 같다
        assertArrayEquals(plain, clean);
        assertFalse(contains(clean, "GPS-LOCATION"));
        assertFalse(contains(clean, "HIDDEN-AFTER-EOI"));
        // 꼬리 데이터가 없어도(파일이 EOI 로 끝남) 그대로 무손실
        assertArrayEquals(plain, S2ImageUtil.sanitizeToFit(plain, 2048, 2048));
    }

    @Test
    void JPEG_의_ICC_색_정보는_남긴다() throws Exception {
        byte[] plain = write(noise(50, 40, BufferedImage.TYPE_INT_RGB), "jpg");
        byte[] withIcc = insertJpegSegment(plain, 0xE2, "ICC_PROFILE\0\1\1fake-profile");
        assertArrayEquals(withIcc, S2ImageUtil.sanitizeToFit(withIcc, 2048, 2048));
    }

    @Test
    void 작은_PNG_는_무손실로_글_조각과_꼬리만_뗀다() throws Exception {
        byte[] plain = write(noise(120, 80, BufferedImage.TYPE_INT_ARGB), "png");
        byte[] dirty = concat(insertPngChunk(plain, "tEXt", "Comment\0GPS-LOCATION"), "HIDDEN");
        byte[] clean = S2ImageUtil.sanitizeToFit(dirty, 2048, 2048);
        assertArrayEquals(plain, clean);
    }

    @Test
    void 줄여야_하면_불투명은_JPEG_투명은_PNG_로_저장한다() throws Exception {
        byte[] opaque = S2ImageUtil.sanitizeToFit(write(noise(400, 200, BufferedImage.TYPE_INT_RGB), "png"), 100, 100);
        assertTrue((opaque[0] & 0xFF) == 0xFF && (opaque[1] & 0xFF) == 0xD8, "JPEG");
        BufferedImage read = ImageIO.read(new ByteArrayInputStream(opaque));
        assertEquals(100, read.getWidth());
        assertEquals(50, read.getHeight());

        byte[] transparent = S2ImageUtil.sanitizeToFit(write(noise(400, 200, BufferedImage.TYPE_INT_ARGB), "png"), 100, 100);
        assertEquals((byte) 0x89, transparent[0], "PNG");
    }

    @Test
    void JPEG_PNG_가_아니면_작아도_다시_저장한다() throws Exception {
        byte[] bmp = write(noise(30, 20, BufferedImage.TYPE_INT_RGB), "bmp");
        byte[] clean = S2ImageUtil.sanitizeToFit(bmp, 2048, 2048);
        assertTrue((clean[0] & 0xFF) == 0xFF && (clean[1] & 0xFF) == 0xD8, "불투명한 BMP 는 JPEG 로");
    }

    @Test
    void 바이트_기준을_넘으면_크기_안이라도_다시_저장한다() throws Exception {
        // 사진 같은 내용의 PNG 는 크다 — 불투명하므로 JPEG 로 다시 저장되어 작아진다
        byte[] png = write(noise(800, 600, BufferedImage.TYPE_INT_RGB), "png");
        byte[] clean = S2ImageUtil.sanitizeToFit(png, 2048, 2048, 100_000);
        assertTrue((clean[0] & 0xFF) == 0xFF && (clean[1] & 0xFF) == 0xD8, "JPEG");
        assertTrue(clean.length < png.length);
        // 기준 안이면 지금처럼 무손실
        assertArrayEquals(png, S2ImageUtil.sanitizeToFit(png, 2048, 2048, png.length));
    }

    @Test
    void 다시_저장해도_작아지지_않으면_메타데이터만_뗀_원본을_쓴다() throws Exception {
        // 투명 PNG 는 다시 저장해도 PNG — 잡음은 더 줄지 않으므로 원본(정리본)을 쓴다
        byte[] plain = write(noise(300, 200, BufferedImage.TYPE_INT_ARGB), "png");
        byte[] dirty = insertPngChunk(plain, "tEXt", "Comment\0GPS-LOCATION");
        byte[] clean = S2ImageUtil.sanitizeToFit(dirty, 2048, 2048, 1);
        assertTrue(clean.length <= plain.length);
        assertFalse(contains(clean, "GPS-LOCATION"));
    }

    @Test
    void 그림_데이터가_깨졌으면_거절한다() throws Exception {
        byte[] plain = write(noise(300, 200, BufferedImage.TYPE_INT_RGB), "png");
        byte[] broken = java.util.Arrays.copyOf(plain, plain.length / 2);
        assertThrows(S2RuntimeException.class, () -> S2ImageUtil.sanitizeToFit(broken, 2048, 2048));
    }
}
