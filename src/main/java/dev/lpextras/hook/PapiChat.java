package dev.lpextras.hook;

import dev.lpextras.util.Text;
import me.clip.placeholderapi.PlaceholderAPI;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Placeholders do PlaceholderAPI dentro do chat.format (ex.: %pclan_tag_color%).
 *
 * <p>Cada %placeholder% é resolvido uma vez por mensagem, convertido de legado (&amp;/§, &amp;#RRGGBB)
 * ou MiniMessage para componente e inserido no formato como uma tag própria — assim códigos de cor
 * do valor não quebram o MiniMessage do formato. Valor vazio (ex.: jogador sem clã) some junto com
 * o espaço antes dele, para não sobrar espaço duplo. Placeholder desconhecido fica como está.</p>
 *
 * <p>Só é carregada quando o PlaceholderAPI está ativo.</p>
 */
public final class PapiChat {

    private static final Pattern PH = Pattern.compile("( ?)%([A-Za-z0-9_][A-Za-z0-9_:.\\-]*)%");

    private PapiChat() {}

    public static String resolve(Player player, String format, List<TagResolver> out) {
        if (format.indexOf('%') < 0) return format;
        Matcher m = PH.matcher(format);
        StringBuilder sb = new StringBuilder();
        int n = 0;
        while (m.find()) {
            String raw = "%" + m.group(2) + "%";
            String value;
            try {
                value = PlaceholderAPI.setPlaceholders(player, raw);
            } catch (Throwable t) {
                value = raw;
            }
            if (value == null || value.equals(raw)) {
                m.appendReplacement(sb, Matcher.quoteReplacement(m.group(0)));
                continue;
            }
            Component c = Text.lp(value);
            if (Text.plain(c).isBlank()) {
                m.appendReplacement(sb, "");
                continue;
            }
            String key = "lpx_papi_" + (n++);
            out.add(Placeholder.component(key, c));
            m.appendReplacement(sb, Matcher.quoteReplacement(m.group(1) + "<" + key + ">"));
        }
        m.appendTail(sb);
        return sb.toString();
    }
}
