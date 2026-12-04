package dev.lpextras.engine;

import dev.lpextras.util.Text;
import dev.lpextras.visual.TagRenderer;
import dev.lpextras.visual.TagStyle;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cache de frames compartilhado por tick.
 *
 * <p>Todas as saídas (tag acima da cabeça, TAB, chat e placeholders) usam o MESMO relógio do motor
 * ({@link AnimationEngine#now()}), amostrado uma vez por tick — por isso ficam sincronizadas. Cada frame
 * (perfil + texto + instante) é calculado uma única vez e reaproveitado por todos os jogadores do mesmo
 * grupo, em vez de cada jogador/observador recalcular o gradiente e o MiniMessage.</p>
 *
 * <p>Thread-safe: o chat (assíncrono) e o PlaceholderAPI (thread do TAB) também leem daqui.</p>
 */
public final class FrameCache {

    private enum Kind { TAG, INLINE, PARTS, LINE, LEGACY_INLINE, LEGACY_LINE }

    private record Key(Kind kind, TagStyle style, String text, String name, String format, long t, boolean readable) {}

    private final AnimationEngine engine;
    private final Map<Key, Object> frames = new ConcurrentHashMap<>();
    private long hits;
    private long misses;

    FrameCache(AnimationEngine engine) {
        this.engine = engine;
    }

    /** Chamado no início de cada tick: frames de ticks anteriores não servem mais. */
    void advance() {
        if (!frames.isEmpty()) frames.clear();
    }

    public long hits() {
        return hits;
    }

    public long misses() {
        return misses;
    }

    public int size() {
        return frames.size();
    }

    @SuppressWarnings("unchecked")
    private <T> T get(Key k, java.util.function.Function<Key, T> fn) {
        Object v = frames.get(k);
        if (v != null) {
            hits++;
            return (T) v;
        }
        misses++;
        T out = fn.apply(k);
        if (frames.size() > 8192) frames.clear(); // proteção (nunca deve acontecer)
        frames.put(k, out);
        return out;
    }

    /** Tag completa (multilinha) para a entidade acima da cabeça. */
    public Component tag(TagStyle s, String text, long now) {
        return get(new Key(Kind.TAG, s, text, null, null, now, false), k -> TagRenderer.renderTag(s, text, now));
    }

    /** Tag em uma linha (TAB/chat/placeholders). */
    public Component inline(TagStyle s, String text, long now, boolean readable) {
        return get(new Key(Kind.INLINE, s, text, null, null, now, readable), k -> TagRenderer.renderInline(s, text, now, readable));
    }

    /** [tag, nome] — com name-gradient o gradiente continua da tag para o nome. */
    public Component[] parts(TagStyle s, String text, String name, long now, boolean readable) {
        return get(new Key(Kind.PARTS, s, text, name, null, now, readable), k -> TagRenderer.renderTagAndName(s, text, name, now, readable));
    }

    /** Linha formatada ("&lt;tag&gt; &lt;name&gt;"). */
    public Component line(String format, TagStyle s, String text, String name, long now, boolean readable) {
        return get(new Key(Kind.LINE, s, text, name, format, now, readable), k -> {
            Component[] p = parts(s, text, name, now, readable);
            return engine.formatLine(format, p[0], p[1]);
        });
    }

    public String legacyInline(TagStyle s, String text, long now, boolean readable) {
        return get(new Key(Kind.LEGACY_INLINE, s, text, null, null, now, readable), k -> Text.legacySection(inline(s, text, now, readable)));
    }

    public String legacyLine(String format, TagStyle s, String text, String name, long now, boolean readable) {
        return get(new Key(Kind.LEGACY_LINE, s, text, name, format, now, readable), k -> Text.legacySection(line(format, s, text, name, now, readable)));
    }

    /** Formata sem cache (pré-visualizações/textos únicos). */
    static Component format(String format, Component tag, Component name) {
        String f = format;
        if (Text.plain(tag).isEmpty()) f = f.replace("<tag> ", "").replace("<tag>", "");
        return Text.MM.deserialize(f, Placeholder.component("tag", tag), Placeholder.component("name", name));
    }
}
