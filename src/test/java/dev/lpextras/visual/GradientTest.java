package dev.lpextras.visual;

import dev.lpextras.util.Text;
import net.kyori.adventure.text.format.TextColor;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GradientTest {

    private TagStyle style(GradientMode mode) {
        TagStyle s = new TagStyle();
        s.colors = Text.colors(List.of("#FF0000", "#000000", "#00FF00"));
        s.mode = mode;
        s.cycle = 3.0;
        return s;
    }

    @Test
    void allModesRenderTag() {
        for (GradientMode m : GradientMode.values()) {
            TagStyle s = style(m);
            var c = TagRenderer.renderTag(s, "TESTE\nLPX", 1000L);
            String plain = Text.plain(c).replace("\n", "");
            assertEquals(8, plain.length(), "modo " + m);
        }
    }

    @Test
    void sampleWrapsWithLoop() {
        List<TextColor> colors = List.of(TextColor.color(0xFF0000), TextColor.color(0x00FF00));
        // com loop, amostragem contínua: t=0 e t=1 devem dar a mesma cor (continuidade)
        TextColor a = TagRenderer.sample(colors, 0, true);
        TextColor b = TagRenderer.sample(colors, 1, true);
        assertEquals(a, b);
        // sem loop, ping-pong: também contínuo nas extremidades
        TextColor c = TagRenderer.sample(colors, 0, false);
        TextColor d = TagRenderer.sample(colors, 1, false);
        assertEquals(c, d);
    }

    @Test
    void phaseWrapsEveryCycle() {
        TagStyle s = style(GradientMode.HORIZONTAL);
        s.cycle = 3.0;
        // fase em 0 e no fim de um ciclo é a mesma (continuidade, nunca reinicia desconexamente)
        assertEquals(s.phase(0), s.phase(3000), 1e-9);
        assertEquals(s.phase(0), s.phase(6000), 1e-9);
        assertEquals(0.0, s.phase(0), 1e-9);
        assertTrue(s.phase(1500) > 0.4 && s.phase(1500) < 0.6);
    }

    @Test
    void colorAtStaysInRange() {
        for (GradientMode m : GradientMode.values()) {
            TagStyle s = style(m);
            for (double ph = 0; ph < 1; ph += 0.1) {
                TextColor c = TagRenderer.colorAt(s, 0.5, 0.5, ph);
                assertNotNull(c);
                assertTrue(c.red() >= 0 && c.red() <= 255, "red fora de range em " + m);
            }
        }
    }

    @Test
    void currentIsValidForEveryMode() {
        for (GradientMode m : GradientMode.values()) {
            TextColor c = TagRenderer.current(style(m), 1000L);
            assertNotNull(c);
        }
    }

    @Test
    void renderInlineLength() {
        TagStyle s = style(GradientMode.HORIZONTAL);
        String flat = TagRenderer.flat("A\nB");
        assertEquals("A B", flat);
        var c = TagRenderer.renderInline(s, "AB", 1000L);
        assertEquals("AB", Text.plain(c));
    }

    @Test
    void halfWidthAndLineCount() {
        TagStyle s = style(GradientMode.HORIZONTAL);
        assertTrue(TagRenderer.halfWidth(s, "TESTE") > 0);
        assertEquals(2, TagRenderer.lineCount("A\nB"));
        assertEquals(1, TagRenderer.lineCount("SÓ"));
    }

    @Test
    void staticModeUsesFirstColor() {
        TagStyle s = style(GradientMode.STATIC);
        TextColor c = TagRenderer.current(s, 1000L);
        assertEquals(s.colors.get(0), c);
    }
}
