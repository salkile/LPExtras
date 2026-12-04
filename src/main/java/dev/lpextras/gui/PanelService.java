package dev.lpextras.gui;

import dev.lpextras.LPExtrasPlugin;
import dev.lpextras.Settings;
import dev.lpextras.util.Msg;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/** Decide como exibir cada painel (Dialog nativo ou baú) e executa as ações com segurança. */
public final class PanelService {

    public enum Pref { AUTO, DIALOG, CHEST }

    private final LPExtrasPlugin plugin;
    private final ChatPrompt prompt = new ChatPrompt();
    private final ChestRenderer chest = new ChestRenderer(prompt);
    private final Map<UUID, Pref> prefs = new ConcurrentHashMap<>();
    private final boolean dialogsSupported;
    private boolean dialogsBroken;

    public PanelService(LPExtrasPlugin plugin) {
        this.plugin = plugin;
        this.dialogsSupported = detectDialogs();
    }

    public void register(PluginManager pm) {
        pm.registerEvents(prompt, plugin);
        pm.registerEvents(chest, plugin);
    }

    /** Detecta a Dialog API apenas por reflexão (sem carregar o DialogRenderer em servidores antigos). */
    private static boolean detectDialogs() {
        try {
            Class.forName("io.papermc.paper.dialog.Dialog");
            Class.forName("io.papermc.paper.registry.data.dialog.type.DialogType");
            Class<?> dialogLike = Class.forName("net.kyori.adventure.dialog.DialogLike");
            Player.class.getMethod("showDialog", dialogLike);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public boolean dialogsSupported() {
        return dialogsSupported && !dialogsBroken;
    }

    public ChatPrompt prompt() {
        return prompt;
    }

    public void setPreference(Player p, Pref pref) {
        if (pref == Pref.AUTO) prefs.remove(p.getUniqueId());
        else prefs.put(p.getUniqueId(), pref);
    }

    public Pref preference(Player p) {
        return prefs.getOrDefault(p.getUniqueId(), Pref.AUTO);
    }

    /** Chamado no /elp reload: volta a tentar Dialogs nativos após uma falha anterior. */
    public void resetFallback() {
        dialogsBroken = false;
    }

    public boolean usesDialogs(Player p) {
        if (!dialogsSupported()) return false;
        Pref pref = preference(p);
        if (pref == Pref.CHEST) return false;
        if (pref == Pref.DIALOG) return true;
        return plugin.settings().interfaceMode != Settings.InterfaceMode.CHEST;
    }

    public void open(Player p, Panel panel) {
        if (usesDialogs(p)) {
            try {
                DialogRenderer.open(p, panel, this::runSafely);
                return;
            } catch (Throwable t) {
                dialogsBroken = true;
                plugin.getLogger().log(Level.WARNING, "Falha ao abrir Dialog nativo — usando menus de baú a partir de agora.", t);
            }
        }
        chest.open(p, panel, this::runSafely);
    }

    private void runSafely(Runnable r) {
        try {
            r.run();
        } catch (Throwable t) {
            plugin.getLogger().log(Level.SEVERE, "Erro ao executar ação de painel", t);
        }
    }

    /** Autoteste: constrói (sem exibir) o painel como Dialog nativo e como itens de baú. */
    public String selfTest(Panel panel) {
        StringBuilder sb = new StringBuilder();
        if (dialogsSupported()) {
            Object d = DialogRenderer.build(panel, this::runSafely);
            sb.append("Dialog nativo construído (").append(d.getClass().getSimpleName()).append(")");
        } else {
            sb.append("Dialog API ausente nesta versão (menus de baú serão usados)");
        }
        int items = 0;
        for (Panel.Button b : panel.buttons) {
            if (ChestRenderer.item(b.icon() == null ? org.bukkit.Material.PAPER : b.icon(), b.label(), null) != null) items++;
        }
        sb.append("; ").append(items).append(" itens de baú gerados");
        return sb.toString();
    }

    public void closeAll(Player p) {
        p.closeInventory();
        if (dialogsSupported()) {
            try {
                DialogRenderer.close(p);
            } catch (Throwable ignored) {
                // ignora
            }
        }
    }

    public void error(Player p, String msg) {
        Msg.err(p, msg);
    }
}
