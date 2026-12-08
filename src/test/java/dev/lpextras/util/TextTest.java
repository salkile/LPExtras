package dev.lpextras.util;

import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextTest {

    @Test
    void mmAndPlain() {
        assertEquals("ok", Text.plain(Text.mm("<green>ok</green>")));
        assertEquals("ab", Text.plain(Text.mm("<red>a</red><blue>b</blue>")));
        assertEquals("", Text.plain(Text.mm("")));
        assertEquals("texto", Text.plain(Text.mm("texto")));
    }

    @Test
    void mmStripsItalicByDefault() {
        // mm() removes italic decorations so lore/items don't look italicized
        String plain = Text.plain(Text.mm("<i>italico</i>"));
        assertEquals("italico", plain);
    }

    @Test
    void colorParsesHexAndNamed() {
        assertEquals(NamedTextColor.GREEN, Text.color("green", NamedTextColor.WHITE));
        TextColor hex = Text.color("#FF8800", NamedTextColor.WHITE);
        assertEquals(0xFF8800, hex.red() << 16 | hex.green() << 8 | hex.blue());
        // fallback para string inválida
        assertEquals(NamedTextColor.WHITE, Text.color("nao-e-cor", NamedTextColor.WHITE));
    }

    @Test
    void colorsListAndCsv() {
        List<TextColor> fromList = Text.colors(List.of("#FF0000", "#00FF00"));
        assertEquals(2, fromList.size());
        List<TextColor> fromCsv = Text.colorsCsv("#FF0000, #0000FF");
        assertEquals(2, fromCsv.size());
        assertNotNull(Text.colors(List.of()));
    }

    @Test
    void hexRoundTrip() {
        TextColor c = Text.color("#112233", NamedTextColor.WHITE);
        assertEquals("#112233", Text.hex(c).toLowerCase());
    }

    @Test
    void lerpIsBetween() {
        TextColor a = TextColor.color(0x000000);
        TextColor b = TextColor.color(0xFFFFFF);
        TextColor mid = Text.lerp(a, b, 0.5);
        assertTrue(mid.red() > 0 && mid.red() < 255);
        assertEquals(a, Text.lerp(a, b, 0));
        assertEquals(b, Text.lerp(a, b, 1));
    }

    @Test
    void readableLightensDark() {
        TextColor dark = TextColor.color(0x111111);
        TextColor light = Text.readable(dark);
        assertTrue(light.red() > dark.red());
    }

    @Test
    void escHandlesNullAndPlain() {
        assertEquals("", Text.esc(null));
        assertEquals("texto simples", Text.esc("texto simples"));
    }
}
