package io.github.devers2.s2kit.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.function.ToIntFunction;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

import io.github.devers2.s2util.exception.S2RuntimeException;

/** S2Canvas — 줄 나누기(낱말 단위·말줄임표), 꽉 채운 그림, PNG */
class S2CanvasTest {

    /** 글자 하나 = 10px 로 재는 너비 */
    private static final ToIntFunction<String> TEN = s -> s.codePointCount(0, s.length()) * 10;

    @Test
    void wrap_breaks_by_words_and_keeps_korean_words_whole() {
        assertEquals(List.of("주 4일제,", "지금 도입해야", "할까?"), S2Canvas.wrap("주 4일제, 지금 도입해야 할까?", TEN, 70, 3));
        assertEquals(List.of("한 줄"), S2Canvas.wrap("  한 줄  ", TEN, 100, 2));
        assertEquals(List.of(), S2Canvas.wrap("   ", TEN, 100, 2));
        assertEquals(List.of("첫 줄", "둘째"), S2Canvas.wrap("첫 줄\n둘째", TEN, 100, 2));
    }

    @Test
    void wrap_splits_a_word_longer_than_a_line_and_adds_an_ellipsis_when_cut() {
        assertEquals(List.of("가나다라", "마바"), S2Canvas.wrap("가나다라마바", TEN, 40, 3));
        assertEquals(List.of("주 4일제,", "지금 도입해…"), S2Canvas.wrap("주 4일제, 지금 도입해야 할까?", TEN, 70, 2));
        assertEquals(List.of("첫 줄…"), S2Canvas.wrap("첫 줄\n둘째 줄", TEN, 100, 1));
        // 말줄임표까지 넣을 자리가 없으면 글자를 줄인다
        assertEquals(List.of("가나다…"), S2Canvas.wrap("가나다라 마바", TEN, 40, 1));
    }

    @Test
    void draws_cover_fit_and_encodes_png() throws Exception {
        BufferedImage src = new BufferedImage(200, 100, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < 200; x++) {
            for (int y = 0; y < 100; y++) {
                src.setRGB(x, y, x < 100 ? 0xFF0000 : 0x0000FF); // 왼쪽 빨강, 오른쪽 파랑
            }
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(src, "png", out);
        S2Canvas canvas = S2Canvas.create(100, 100, Color.WHITE).drawCover(out.toByteArray(), 0, 0, 100, 100);
        // 가운데 기준으로 잘려 왼쪽 반은 빨강, 오른쪽 반은 파랑
        assertEquals(0xFF0000, canvas.image().getRGB(10, 50) & 0xFFFFFF);
        assertEquals(0x0000FF, canvas.image().getRGB(90, 50) & 0xFFFFFF);
        canvas.drawCover(new byte[] { 1, 2, 3 }, 0, 0, 100, 100); // 읽을 수 없는 그림은 건너뜀
        canvas.roundRect(10, 10, 80, 30, 15, Color.GREEN, Color.BLACK, 2);
        byte[] png = canvas.toPng();
        BufferedImage read = ImageIO.read(new ByteArrayInputStream(png));
        assertEquals(100, read.getWidth());
        assertEquals(0x00FF00, read.getRGB(50, 25) & 0xFFFFFF);
    }

    @Test
    void rejects_bad_sizes_and_fonts() {
        assertThrows(IllegalArgumentException.class, () -> S2Canvas.create(0, 10, Color.WHITE));
        assertThrows(S2RuntimeException.class, () -> S2Canvas.loadFont(new ByteArrayInputStream(new byte[] { 1, 2, 3 })));
        assertTrue(S2Canvas.create(10, 10, Color.WHITE).textWidth("가", new java.awt.Font("Dialog", java.awt.Font.PLAIN, 20)) > 0);
    }
}
