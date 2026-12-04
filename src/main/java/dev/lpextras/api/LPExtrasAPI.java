package dev.lpextras.api;

import dev.lpextras.LPExtrasPlugin;
import dev.lpextras.engine.AnimationEngine;
import dev.lpextras.visual.Movements;
import dev.lpextras.visual.TagRenderer;
import dev.lpextras.visual.VisualProfile;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.List;

/**
 * API pública do LPExtras para outros plugins.
 * <pre>
 * LPExtrasAPI api = LPExtrasAPI.get();
 * api.registerMovement("ZIGZAG", (phase, dist, f) -> { f.sx = dist * (2 * phase - 1); });
 * Component tag = api.renderTag(player);
 * </pre>
 * Também disponível pelo ServicesManager do Bukkit.
 */
public final class LPExtrasAPI {

    private static LPExtrasAPI instance;
    private final LPExtrasPlugin plugin;

    public LPExtrasAPI(LPExtrasPlugin plugin) {
        this.plugin = plugin;
        instance = this;
    }

    /** @throws IllegalStateException se o LPExtras não estiver habilitado. */
    public static LPExtrasAPI get() {
        if (instance == null) throw new IllegalStateException("LPExtras não está habilitado");
        return instance;
    }

    public static void clear() {
        instance = null;
    }

    /** Registra um movimento personalizado, utilizável em qualquer efeito pelo id. */
    public void registerMovement(String id, MovementFunction function) {
        Movements.register(id, function);
    }

    public void unregisterMovement(String id) {
        Movements.unregister(id);
    }

    public List<String> movements() {
        return Movements.ids();
    }

    /** Perfil visual de um grupo do LuckPerms (null se não houver). Altere e chame {@link #save()}. */
    public VisualProfile getProfile(String group) {
        return plugin.profiles().get(group);
    }

    public VisualProfile getOrCreateProfile(String group) {
        return plugin.profiles().getOrCreate(group);
    }

    public Collection<VisualProfile> getProfiles() {
        return plugin.profiles().all().values();
    }

    /** Salva visuals.yml e recria as animações. */
    public void save() {
        plugin.saveVisuals();
    }

    /** Grupo cujo visual está ativo no jogador (null se nenhum). */
    public String getActiveGroup(Player player) {
        AnimationEngine.Active a = plugin.engine().active(player.getUniqueId());
        return a == null ? null : a.group();
    }

    /** Frame atual da tag do jogador (gradiente congelado no instante atual). */
    public Component renderTag(Player player) {
        AnimationEngine.Active a = plugin.engine().active(player.getUniqueId());
        return a == null ? Component.empty() : TagRenderer.renderInline(a.profile().tag, a.tagText(), System.currentTimeMillis());
    }

    public void refresh(Player player) {
        plugin.engine().refresh(player, true);
    }

    public void refreshAll() {
        plugin.engine().refreshAll(true);
    }

    /** Mostra a pré-visualização de um grupo para o jogador. */
    public void preview(Player player, String group) {
        plugin.menus().visual.preview(player, group);
    }

    /** Abre o painel principal (respeitando as permissões do jogador). */
    public void openPanel(Player player) {
        plugin.menus().openMain(player);
    }
}
