package dev.lpextras.menu;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;

import java.util.Locale;

/**
 * Ícone de item dentro de um texto (componente "object" de sprite, Minecraft 1.21.9+). É assim que um
 * botão de Dialog mostra o corante como visual principal: o rótulo do botão começa com o próprio sprite
 * do corante, desenhado pelo cliente a partir da textura oficial.
 *
 * <p>Esta classe só é carregada quando a API existe (Adventure 4.25+); em versões anteriores os menus
 * usam o quadrado colorido.</p>
 */
final class DyeIcons {

    private static final Boolean SUPPORTED = detect();
    private static Key atlas;

    private DyeIcons() {}

    private static Boolean detect() {
        try {
            Class.forName("net.kyori.adventure.text.ObjectComponent");
            Class.forName("net.kyori.adventure.text.object.ObjectContents");
        } catch (Throwable t) {
            return false;
        }
        // 1.21.9 e 1.21.10: as texturas de itens ficam no atlas "blocks"; a partir da 1.21.11, no atlas "items"
        String v = Bukkit.getMinecraftVersion();
        int[] p = parse(v);
        if (p[0] == 1 && (p[1] < 21 || (p[1] == 21 && p[2] < 9))) return false;
        atlas = (p[0] == 1 && p[1] == 21 && p[2] < 11) ? Key.key("minecraft", "blocks") : Key.key("minecraft", "items");
        return true;
    }

    static int[] parse(String v) {
        int[] out = new int[3];
        String[] parts = v.split("[^0-9]+");
        for (int i = 0, j = 0; i < parts.length && j < 3; i++) {
            if (parts[i].isEmpty()) continue;
            try {
                out[j++] = Integer.parseInt(parts[i]);
            } catch (NumberFormatException e) {
                break;
            }
        }
        return out;
    }

    static boolean supported() {
        return SUPPORTED;
    }

    /** Sprite do item (null quando não suportado). */
    static Component sprite(Material m) {
        if (!SUPPORTED) return null;
        return DyeSprites.make(atlas, Key.key("minecraft", "item/" + m.getKey().getKey().toLowerCase(Locale.ROOT)));
    }
}

/** Isolada: só é carregada (e verificada) quando o componente "object" existe. */
final class DyeSprites {
    private DyeSprites() {}

    static Component make(Key atlas, Key sprite) {
        return Component.object(net.kyori.adventure.text.object.ObjectContents.sprite(atlas, sprite));
    }
}
