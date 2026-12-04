package dev.lpextras.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Utilitários de texto (MiniMessage, legado, cores). */
public final class Text {

    public static final MiniMessage MM = MiniMessage.miniMessage();
    private static final LegacyComponentSerializer LEGACY_AMP = LegacyComponentSerializer.builder()
            .character('&').hexColors().useUnusualXRepeatedCharacterHexFormat().build();
    private static final LegacyComponentSerializer LEGACY_SECTION = LegacyComponentSerializer.builder()
            .character('§').hexColors().useUnusualXRepeatedCharacterHexFormat().build();

    private Text() {}

    /** MiniMessage -> Component, sem itálico (útil para lore/itens). */
    public static Component mm(String s, TagResolver... resolvers) {
        if (s == null) return Component.empty();
        return MM.deserialize(s, resolvers).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    public static String esc(String s) {
        return s == null ? "" : MM.escapeTags(s);
    }

    public static String plain(Component c) {
        return c == null ? "" : PlainTextComponentSerializer.plainText().serialize(c);
    }

    /** Converte um prefixo do LuckPerms (códigos & / § / hex ou MiniMessage) em Component. */
    public static Component lp(String raw) {
        if (raw == null || raw.isEmpty()) return Component.empty();
        if (raw.indexOf('§') >= 0) raw = raw.replace('§', '&');
        boolean mini = raw.indexOf('<') >= 0 && raw.indexOf('>') > raw.indexOf('<');
        if (raw.indexOf('#') >= 0) raw = normalizeHex(raw, mini);
        boolean legacy = raw.indexOf('&') >= 0;
        if (mini && !legacy) {
            try {
                return MM.deserialize(raw);
            } catch (Exception ignored) {
                // cai no legado
            }
        }
        return LEGACY_AMP.deserialize(raw);
    }

    private static final java.util.regex.Pattern HEX_BRACES = java.util.regex.Pattern.compile("\\{#([0-9A-Fa-f]{6})}");
    private static final java.util.regex.Pattern HEX_ANGLE = java.util.regex.Pattern.compile("#<([0-9A-Fa-f]{6})>");
    private static final java.util.regex.Pattern HEX_BARE = java.util.regex.Pattern.compile("(?<![&<{/:#])#([0-9A-Fa-f]{6})");

    /**
     * Outros formatos de cor hex que o TAB/plugins de chat aceitam em prefixos ({#RRGGBB}, #<RRGGBB> e
     * #RRGGBB sem &) viram &#RRGGBB, que o leitor legado entende. Em texto MiniMessage o # solto não é
     * mexido (ele faz parte de tags como <#FF0000> ou <color:#FF0000>).
     */
    static String normalizeHex(String raw, boolean mini) {
        raw = HEX_BRACES.matcher(raw).replaceAll("&#$1");
        raw = HEX_ANGLE.matcher(raw).replaceAll("&#$1");
        if (!mini) raw = HEX_BARE.matcher(raw).replaceAll("&#$1");
        return raw;
    }

    /** Remove toda formatação de um prefixo do LP, retornando apenas o texto. */
    public static String stripLp(String raw) {
        return plain(lp(raw)).trim();
    }

    public static String legacySection(Component c) {
        return LEGACY_SECTION.serialize(c);
    }

    /** Lê uma cor: "#RRGGBB", "RRGGBB", "&c"/nome de cor (red, gold...). */
    public static TextColor color(String s, TextColor def) {
        if (s == null) return def;
        s = s.trim();
        if (s.isEmpty()) return def;
        if (s.startsWith("#")) s = s.substring(1);
        if (s.length() == 6 && s.matches("[0-9a-fA-F]{6}")) {
            return TextColor.color(Integer.parseInt(s, 16));
        }
        NamedTextColor named = NamedTextColor.NAMES.value(s.toLowerCase(Locale.ROOT));
        return named != null ? named : def;
    }

    public static List<TextColor> colors(List<String> raw) {
        List<TextColor> out = new ArrayList<>();
        if (raw != null) for (String s : raw) {
            TextColor c = color(s, null);
            if (c != null) out.add(c);
        }
        if (out.isEmpty()) out.add(NamedTextColor.WHITE);
        return out;
    }

    /** Lê uma lista de cores separada por vírgula/espaço. */
    public static List<TextColor> colorsCsv(String csv) {
        List<String> parts = new ArrayList<>();
        if (csv != null) for (String p : csv.split("[,;\\s]+")) if (!p.isBlank()) parts.add(p);
        return colors(parts);
    }

    public static String hex(TextColor c) {
        return c == null ? "#FFFFFF" : String.format(Locale.ROOT, "#%06X", c.value() & 0xFFFFFF);
    }

    public static String hexCsv(List<TextColor> colors) {
        StringBuilder sb = new StringBuilder();
        for (TextColor c : colors) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(hex(c));
        }
        return sb.toString();
    }

    public static TextColor lerp(TextColor a, TextColor b, double t) {
        if (t <= 0) return a;
        if (t >= 1) return b;
        int ar = a.red(), ag = a.green(), ab = a.blue();
        int r = (int) Math.round(ar + (b.red() - ar) * t);
        int g = (int) Math.round(ag + (b.green() - ag) * t);
        int bl = (int) Math.round(ab + (b.blue() - ab) * t);
        return TextColor.color(r, g, bl);
    }

    /** Luminância relativa mínima para texto sobre o fundo escuro do chat/TAB. */
    private static final double MIN_LUMINANCE = 0.10;

    /**
     * Garante legibilidade sobre fundo escuro: cores muito escuras (ex.: preto/roxo-escuro de um
     * gradiente "eclipse") são clareadas em direção ao branco só o necessário, mantendo o tom.
     */
    public static TextColor readable(TextColor c) {
        double l = luminance(c);
        if (l >= MIN_LUMINANCE) return c;
        double lo = 0, hi = 1;
        for (int i = 0; i < 8; i++) {
            double mid = (lo + hi) / 2;
            if (luminance(lerp(c, WHITE_TC, mid)) >= MIN_LUMINANCE) hi = mid;
            else lo = mid;
        }
        return lerp(c, WHITE_TC, hi);
    }

    private static final TextColor WHITE_TC = TextColor.color(0xFFFFFF);

    private static double luminance(TextColor c) {
        return 0.2126 * lin(c.red()) + 0.7152 * lin(c.green()) + 0.0722 * lin(c.blue());
    }

    private static double lin(int v) {
        double s = v / 255.0;
        return s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
    }

    public static TextColor scale(TextColor c, double f) {
        f = Math.max(0, Math.min(1, f));
        return TextColor.color((int) (c.red() * f), (int) (c.green() * f), (int) (c.blue() * f));
    }

    public static org.bukkit.Color bukkit(TextColor c) {
        return org.bukkit.Color.fromRGB(c.value() & 0xFFFFFF);
    }

    /** Pré-visualização em MiniMessage de uma lista de cores (quadradinhos coloridos). */
    public static String swatches(List<TextColor> colors) {
        StringBuilder sb = new StringBuilder();
        for (TextColor c : colors) sb.append("<color:").append(hex(c)).append(">■</color>");
        return sb.toString();
    }

    public static String yesNo(boolean b) {
        return b ? "<green>Sim</green>" : "<red>Não</red>";
    }

    public static String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, Math.max(0, max - 1)) + "…";
    }
}
