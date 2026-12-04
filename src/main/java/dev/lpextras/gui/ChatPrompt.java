package dev.lpextras.gui;

import dev.lpextras.util.Msg;
import dev.lpextras.util.Sched;
import dev.lpextras.util.Text;
import io.papermc.paper.event.player.AsyncChatEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/** Captura uma resposta digitada no chat (usado pelos menus de baú para campos de texto). */
public final class ChatPrompt implements Listener {

    private record Pending(Consumer<String> onInput, Runnable onCancel, long expires) {}

    private final Map<UUID, Pending> pending = new ConcurrentHashMap<>();

    public void ask(Player p, String questionMm, Consumer<String> onInput, Runnable onCancel) {
        pending.put(p.getUniqueId(), new Pending(onInput, onCancel, System.currentTimeMillis() + 120_000));
        p.closeInventory();
        Msg.send(p, questionMm);
        Msg.send(p, "<gray>Digite no chat. Use <white>cancelar</white> para voltar, <white>-</white> para deixar vazio.");
    }

    public boolean isWaiting(Player p) {
        return pending.containsKey(p.getUniqueId());
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = false)
    public void onChat(AsyncChatEvent e) {
        Pending pd = pending.remove(e.getPlayer().getUniqueId());
        if (pd == null) return;
        e.setCancelled(true);
        if (System.currentTimeMillis() > pd.expires()) {
            Sched.sync(() -> Msg.err(e.getPlayer(), "Tempo esgotado."));
            return;
        }
        String msg = Text.plain(e.message()).trim();
        Sched.sync(() -> {
            if (msg.equalsIgnoreCase("cancelar") || msg.equalsIgnoreCase("cancel")) {
                if (pd.onCancel() != null) pd.onCancel().run();
            } else {
                pd.onInput().accept(msg.equals("-") ? "" : msg);
            }
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        pending.remove(e.getPlayer().getUniqueId());
    }
}
