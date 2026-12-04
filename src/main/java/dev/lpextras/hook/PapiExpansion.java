package dev.lpextras.hook;

import dev.lpextras.LPExtrasPlugin;
import dev.lpextras.engine.AnimationEngine;
import dev.lpextras.util.Text;
import dev.lpextras.visual.TagRenderer;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

/**
 * Placeholders:
 * %lpextras_tag%        tag animada (quadro atual, códigos § hex) — feita para o TAB/scoreboards: o quadro
 *                       só muda tablist.frames-per-cycle vezes por ciclo, então o TAB só reenvia quando muda
 * %lpextras_tag_chat%   tag no quadro exato do relógio (para plugins de chat)
 * %lpextras_tag_mm%     tag em MiniMessage
 * %lpextras_tag_plain%  texto da tag sem cores
 * %lpextras_name%       tag + nome formatados (sem visual: só o nome)
 * %lpextras_group%      grupo cujo visual está ativo
 * %lpextras_color%      cor atual do ciclo (hex)
 * %lpextras_mode%       tipo de gradiente
 */
public final class PapiExpansion extends PlaceholderExpansion {

    private final LPExtrasPlugin plugin;

    public PapiExpansion(LPExtrasPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getIdentifier() {
        return "lpextras";
    }

    @Override
    public String getAuthor() {
        return "LPExtras";
    }

    @Override
    public String getVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        if (player == null) return "";
        AnimationEngine.Active a = plugin.engine().active(player.getUniqueId());
        if (a == null) {
            // sem visual: %lpextras_name% devolve o nome puro (senão o jogador sumiria da lista do TAB)
            return params.equalsIgnoreCase("name") && player.getName() != null ? player.getName() : "";
        }
        AnimationEngine eng = plugin.engine();
        long now = eng.now();
        long tabNow = eng.tabNow(a.profile().tag, now);
        boolean readable = plugin.settings().tablistReadable;
        String name = player.getName() == null ? "" : player.getName();
        switch (params.toLowerCase(java.util.Locale.ROOT)) {
            case "tag":
                return eng.frames().legacyInline(a.profile().tag, a.tagText(), tabNow, readable);
            case "tag_chat":
                return eng.frames().legacyInline(a.profile().tag, a.tagText(), now, plugin.settings().chatReadable);
            case "tag_mm":
                return Text.MM.serialize(eng.frames().inline(a.profile().tag, a.tagText(), tabNow, readable));
            case "tag_plain":
                return TagRenderer.flat(a.tagText());
            case "name":
                return eng.frames().legacyLine(plugin.settings().tablistFormat, a.profile().tag, a.tagText(), name, tabNow, readable);
            case "group":
                return a.group();
            case "color":
                return Text.hex(TagRenderer.current(a.profile().tag, tabNow));
            case "mode":
                return a.profile().tag.mode.label;
            default:
                return null;
        }
    }
}
