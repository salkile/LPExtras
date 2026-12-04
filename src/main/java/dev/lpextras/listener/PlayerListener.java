package dev.lpextras.listener;

import dev.lpextras.LPExtrasPlugin;
import dev.lpextras.engine.AnimationEngine;
import dev.lpextras.util.Sched;
import dev.lpextras.util.Text;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.luckperms.api.cacheddata.CachedMetaData;
import net.luckperms.api.model.user.User;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import io.papermc.paper.event.player.PlayerTrackEntityEvent;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.entity.EntityMountEvent;

/** Entrada/saída de jogadores e formatação do chat. */
public final class PlayerListener implements Listener {

    private final LPExtrasPlugin plugin;

    public PlayerListener(LPExtrasPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        plugin.engine().loadOptOut(p);
        Sched.later(2L, () -> {
            if (!p.isOnline()) return;
            plugin.engine().refresh(p, true);
            plugin.engine().resyncViewers();
        });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent e) {
        plugin.engine().remove(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorld(PlayerChangedWorldEvent e) {
        // per-world groups (contextos) podem mudar o perfil
        Sched.later(1L, () -> {
            if (e.getPlayer().isOnline()) plugin.engine().refresh(e.getPlayer());
        });
    }

    /**
     * Remove entidades do LPExtras que tenham sido salvas por algum motivo (segurança extra — elas são
     * não persistentes). Usa EntitiesLoadEvent: Chunk#getEntities() no ChunkLoadEvent pode bloquear a
     * thread principal esperando o carregamento assíncrono das entidades.
     */
    @EventHandler
    public void onEntitiesLoad(EntitiesLoadEvent e) {
        for (org.bukkit.entity.Entity ent : e.getEntities()) {
            if (ent instanceof org.bukkit.entity.Display && plugin.engine().isRigEntity(ent)) ent.remove();
        }
    }

    /**
     * Um jogador passou a "ver" outro jogador (ou uma entidade da tag): religa a montagem da tag no
     * cliente dele, para ela já aparecer presa à cabeça.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTrack(PlayerTrackEntityEvent e) {
        plugin.engine().onTrack(e.getPlayer(), e.getEntity());
    }

    /** Passageiros reais do jogador mudaram (outro plugin montou algo nele): reenvia a lista completa. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMount(EntityMountEvent e) {
        if (e.getMount() instanceof Player p) plugin.engine().onPassengersChanged(p);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDismount(EntityDismountEvent e) {
        if (e.getDismounted() instanceof Player p) plugin.engine().onPassengersChanged(p);
    }

    /**
     * Chat: a tag do grupo com o mesmo gradiente/estilo da tag acima da cabeça, congelada no quadro
     * atual do relógio único (o mesmo da tag e do TAB). Só a tag (e o nome, com name-gradient) é
     * colorida; a mensagem continua com a cor normal. Cores muito escuras são clareadas
     * (chat.readable-colors) para não sumirem no fundo do chat.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onChat(AsyncChatEvent e) {
        if (!plugin.settings().chatEnabled) return;
        Player source = e.getPlayer();
        AnimationEngine.Active a = plugin.engine().active(source.getUniqueId());
        long now = plugin.engine().now();
        Component tag;
        Component name;
        if (a != null) {
            Component[] parts = plugin.engine().frames().parts(a.profile().tag, a.tagText(), source.getName(), now, plugin.settings().chatReadable);
            tag = parts[0];
            name = parts[1];
        } else {
            User u = plugin.lp().api().getUserManager().getUser(source.getUniqueId());
            String prefix = null;
            if (u != null) {
                CachedMetaData meta = u.getCachedData().getMetaData(plugin.lp().queryOptions(u));
                prefix = meta.getPrefix();
            }
            tag = prefix == null ? Component.empty() : Text.lp(prefix.trim());
            name = Component.text(source.getName());
        }
        String format = plugin.settings().chatFormat;
        if (Text.plain(tag).isEmpty()) format = format.replace("<tag> ", "").replace("<tag>", "");
        // %placeholders% do PlaceholderAPI no formato (ex.: %pclan_tag_color%), resolvidos uma vez por mensagem
        java.util.List<net.kyori.adventure.text.minimessage.tag.resolver.TagResolver> extra = new java.util.ArrayList<>();
        if (plugin.papiHooked() && format.indexOf('%') >= 0) {
            format = dev.lpextras.hook.PapiChat.resolve(source, format, extra);
        }
        final String fmt = format;
        final Component fTag = tag;
        final Component fName = name;
        final net.kyori.adventure.text.minimessage.tag.resolver.TagResolver fExtra =
                net.kyori.adventure.text.minimessage.tag.resolver.TagResolver.resolver(extra);
        e.renderer((src, displayName, message, viewer) -> {
            return Text.MM.deserialize(fmt,
                    Placeholder.component("tag", fTag),
                    Placeholder.component("name", fName),
                    Placeholder.component("message", message),
                    fExtra);
        });
    }
}
