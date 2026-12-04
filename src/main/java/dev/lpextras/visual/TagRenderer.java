package dev.lpextras.visual;

import dev.lpextras.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;

import java.util.List;

/**
 * Motor de gradientes. Todas as cores derivam de uma posição contínua no ciclo (fase 0..1)
 * calculada a partir do relógio global, então texto, itens e partículas ficam sincronizados
 * e a animação nunca "reinicia" de forma desconexa.
 */
public final class TagRenderer {

    private TagRenderer() {}

    /** Amostra a paleta em t (0..1). Com loop, a última cor transiciona de volta para a primeira. */
    public static TextColor sample(List<TextColor> colors, double t, boolean loop) {
        int n = colors.size();
        if (n == 0) return TextColor.color(0xFFFFFF);
        if (n == 1) return colors.get(0);
        t = t - Math.floor(t);
        if (loop) {
            double p = t * n;
            int i = ((int) Math.floor(p)) % n;
            double f = smooth(p - Math.floor(p));
            return Text.lerp(colors.get(i), colors.get((i + 1) % n), f);
        }
        // sem loop: vai e volta (ping-pong) para continuar contínuo
        double tri = 1 - Math.abs(2 * t - 1);
        double p = tri * (n - 1);
        int i = Math.min((int) Math.floor(p), n - 2);
        return Text.lerp(colors.get(i), colors.get(i + 1), smooth(p - i));
    }

    private static double smooth(double f) {
        return f * f * (3 - 2 * f);
    }

    /** Cor "principal" atual do perfil (usada por itens/partículas sincronizados). */
    public static TextColor current(TagStyle s, long now) {
        double phase = s.phase(now);
        return switch (s.mode) {
            case STATIC -> s.colors.get(0);
            case PULSE -> colorAt(s, 0.5, 0, phase);
            case REVERSE -> sample(s.colors, 1 - Math.abs(2 * phase - 1), s.loop);
            case STEPS -> colorAt(s, 0, 0, phase);
            default -> sample(s.colors, phase, s.loop);
        };
    }

    /**
     * Cor de um caractere.
     * @param x posição horizontal normalizada (0..1)
     * @param y posição vertical normalizada (0..1, linhas)
     */
    public static TextColor colorAt(TagStyle s, double x, double y, double phase) {
        double dir = s.direction;
        switch (s.mode) {
            case STATIC:
                return sample(s.colors, x * s.spread, s.loop);
            case HORIZONTAL:
                return sample(s.colors, x * s.spread - phase * dir, s.loop);
            case VERTICAL:
                return sample(s.colors, y * s.spread - phase * dir, s.loop);
            case DIAGONAL:
                return sample(s.colors, (x + y) * 0.5 * s.spread - phase * dir, s.loop);
            case PULSE: {
                TextColor base = sample(s.colors, x * s.spread, s.loop);
                double k = 0.5 + 0.5 * Math.sin(phase * Math.PI * 2);
                return Text.lerp(Text.scale(base, 0.35), base, k);
            }
            case REVERSE: {
                double tri = 1 - Math.abs(2 * phase - 1);
                return sample(s.colors, x * s.spread - tri, s.loop);
            }
            case CYCLIC:
                return sample(s.colors, phase * dir, s.loop);
            case STEPS: {
                int n = s.colors.size();
                if (n == 1) return s.colors.get(0);
                double p = phase * n;
                int i = ((int) Math.floor(p)) % n;
                double f = p - Math.floor(p);
                double share = s.stepTransition;
                if (share <= 0 || f < 1 - share) return s.colors.get(i);
                return Text.lerp(s.colors.get(i), s.colors.get((i + 1) % n), smooth((f - (1 - share)) / share));
            }
            case SHINE: {
                TextColor base = sample(s.colors, x * s.spread, s.loop);
                double w = 0.22;
                double pos = (dir > 0 ? phase : 1 - phase) * (1 + 2 * w) - w;
                double d = Math.abs(x - pos);
                if (d >= w) return base;
                return Text.lerp(base, s.shineColor, smooth(1 - d / w));
            }
            default:
                return s.colors.get(0);
        }
    }

    /** Renderiza um trecho de uma linha; offset/total mantêm a continuidade do gradiente entre trechos. */
    public static Component renderSegment(TagStyle s, String text, int line, int lines, double phase, int offset, int total) {
        return renderSegment(s, text, line, lines, phase, offset, total, false);
    }

    /**
     * @param readable clareia cores muito escuras (fundo escuro do chat/TAB) para manter o texto legível,
     *                 preservando o tom do gradiente.
     */
    public static Component renderSegment(TagStyle s, String text, int line, int lines, double phase, int offset, int total, boolean readable) {
        TextComponent.Builder b = Component.text();
        int[] cps = text.codePoints().toArray();
        int len = Math.max(1, total - 1);
        double y = lines <= 1 ? 0 : (double) line / (lines - 1);
        StringBuilder run = new StringBuilder();
        TextColor runColor = null;
        for (int i = 0; i < cps.length; i++) {
            double x = total <= 1 ? 0 : (double) (offset + i) / len;
            TextColor c = colorAt(s, x, y, phase);
            if (readable) c = Text.readable(c);
            if (runColor != null && !runColor.equals(c)) {
                b.append(Component.text(run.toString(), runColor));
                run.setLength(0);
            }
            runColor = c;
            run.appendCodePoint(cps[i]);
        }
        if (run.length() > 0) b.append(Component.text(run.toString(), runColor));
        Component out = b.build();
        if (s.bold) out = out.decoration(TextDecoration.BOLD, true);
        if (s.italic) out = out.decoration(TextDecoration.ITALIC, true);
        if (s.underline) out = out.decoration(TextDecoration.UNDERLINED, true);
        if (s.strikethrough) out = out.decoration(TextDecoration.STRIKETHROUGH, true);
        return out;
    }

    /** Linhas do texto da tag. */
    private static final java.util.Map<String, String[]> LINES = new java.util.concurrent.ConcurrentHashMap<>();

    public static String[] lines(String text) {
        if (text == null) return new String[]{""};
        String[] cached = LINES.get(text);
        if (cached != null) return cached;
        String[] r = text.replace("\\n", "\n").split("\n", -1);
        if (LINES.size() > 512) LINES.clear();
        LINES.put(text, r);
        return r;
    }

    /** Renderiza a tag completa (multilinha) para a entidade acima da cabeça. */
    public static Component renderTag(TagStyle s, String text, long now) {
        double phase = s.phase(now);
        String[] ls = lines(text);
        int maxLen = 0;
        for (String l : ls) maxLen = Math.max(maxLen, l.codePointCount(0, l.length()));
        TextComponent.Builder b = Component.text();
        for (int i = 0; i < ls.length; i++) {
            if (i > 0) b.append(Component.newline());
            String l = ls[i];
            int len = l.codePointCount(0, l.length());
            int pad = (maxLen - len) / 2; // centraliza o gradiente entre linhas de tamanhos diferentes
            b.append(renderSegment(s, l, i, ls.length, phase, pad, maxLen));
        }
        return b.build();
    }

    /** Tag em uma linha só (chat, TAB, placeholders). */
    public static Component renderInline(TagStyle s, String text, long now) {
        return renderInline(s, text, now, false);
    }

    public static Component renderInline(TagStyle s, String text, long now, boolean readable) {
        String flat = flat(text);
        int len = flat.codePointCount(0, flat.length());
        return renderSegment(s, flat, 0, 1, s.phase(now), 0, len, readable);
    }

    private static final java.util.regex.Pattern SPACES = java.util.regex.Pattern.compile("\\s{2,}");

    /** Texto da tag em uma linha só (linhas unidas por espaço, sem espaços duplicados). */
    public static String flat(String text) {
        return SPACES.matcher(String.join(" ", lines(text)).trim()).replaceAll(" ");
    }

    /** Tag + nome; com name-gradient o gradiente continua do texto da tag para o nome. */
    public static Component[] renderTagAndName(TagStyle s, String text, String name, long now) {
        return renderTagAndName(s, text, name, now, false);
    }

    public static Component[] renderTagAndName(TagStyle s, String text, String name, long now, boolean readable) {
        String flat = flat(text);
        int tagLen = flat.codePointCount(0, flat.length());
        int nameLen = name.codePointCount(0, name.length());
        double phase = s.phase(now);
        if (s.nameGradient) {
            int total = tagLen + 1 + nameLen;
            Component tag = renderSegment(s, flat, 0, 1, phase, 0, total, readable);
            Component nm = renderSegment(s, name, 0, 1, phase, tagLen + 1, total, readable);
            return new Component[]{tag, nm};
        }
        Component tag = renderSegment(s, flat, 0, 1, phase, 0, tagLen, readable);
        return new Component[]{tag, Component.text(name, readable ? Text.readable(s.nameColor) : s.nameColor)};
    }

    /** Largura aproximada da tag (blocos) para efeitos com distância automática. */
    public static double halfWidth(TagStyle s, String text) {
        int max = 0;
        for (String l : lines(text)) max = Math.max(max, l.codePointCount(0, l.length()));
        double w = max * 0.15 * s.scale * (s.bold ? 1.12 : 1.0);
        return Math.max(0.2, w / 2.0);
    }

    public static int lineCount(String text) {
        return lines(text).length;
    }
}
