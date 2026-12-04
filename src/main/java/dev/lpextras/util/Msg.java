package dev.lpextras.util;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** Envio de mensagens com o prefixo configurado. */
public final class Msg {

    private static String prefix = "<gray>[LPExtras]</gray> ";
    private static String clickSound = "ui.button.click";

    private Msg() {}

    public static void configure(String p, String sound) {
        if (p != null) prefix = p;
        clickSound = sound == null ? "" : sound;
    }

    public static void send(CommandSender to, String miniMessage) {
        if (to == null) return;
        to.sendMessage(Text.mm(prefix + miniMessage));
    }

    public static void ok(CommandSender to, String msg) {
        send(to, "<green>" + msg);
    }

    public static void err(CommandSender to, String msg) {
        send(to, "<red>" + msg);
    }

    public static void click(Player p) {
        if (p == null || clickSound.isEmpty()) return;
        try {
            p.playSound(Sound.sound(Key.key(clickSound), Sound.Source.MASTER, 0.5f, 1.2f));
        } catch (Exception ignored) {
            // chave inválida: ignora
        }
    }
}
