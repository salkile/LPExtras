package dev.lpextras;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.Locale;

/** Configurações carregadas do config.yml. */
public final class Settings {

    public enum InterfaceMode { AUTO, DIALOG, CHEST }
    public enum NametagMode { ABOVE, REPLACE, OFF }
    public enum GroupSelection { HIGHEST_WEIGHT, PRIMARY }

    public String prefix;
    public InterfaceMode interfaceMode;
    public int pageSize;
    public String clickSound;

    public boolean visualEnabled;
    public GroupSelection groupSelection;
    public NametagMode nametagMode;
    public double aboveOffset;
    public double replaceOffset;
    public boolean showOwn;
    public boolean hideWhenSneaking;
    public String nametagFormat;
    public int backgroundArgb;
    public boolean shadow;
    public boolean seeThrough;
    public double viewDistance;
    public int transformInterval;
    public int textInterval;
    public boolean clientMount;
    public int followSmoothing;
    public int maxEntities;
    public boolean mobsEnabled;
    public boolean mobsPackets;
    public int maxMobEntities;
    public boolean fullbright;
    public int previewSeconds;

    public boolean chatEnabled;
    public String chatFormat;
    public boolean chatReadable;
    public boolean tablistEnabled;
    public int tablistInterval;
    public String tablistFormat;
    public int tablistFramesPerCycle;
    public int tablistMaxPackets;
    public boolean tablistReadable;

    public boolean compatTablistWithTab;
    public boolean compatForceAboveWithTab;
    public boolean compatPapi;
    public boolean debug;

    public void load(FileConfiguration c) {
        prefix = c.getString("prefix", "<gray>[LPExtras]</gray> ");
        interfaceMode = parse(InterfaceMode.class, c.getString("interface.mode"), InterfaceMode.AUTO);
        pageSize = clamp(c.getInt("interface.page-size", 24), 6, 60);
        clickSound = c.getString("interface.click-sound", "ui.button.click");

        visualEnabled = c.getBoolean("visual.enabled", true);
        groupSelection = parse(GroupSelection.class, c.getString("visual.group-selection"), GroupSelection.HIGHEST_WEIGHT);
        nametagMode = parse(NametagMode.class, c.getString("visual.nametag.mode"), NametagMode.ABOVE);
        aboveOffset = c.getDouble("visual.nametag.above-offset", 0.55);
        replaceOffset = c.getDouble("visual.nametag.replace-offset", 0.28);
        showOwn = c.getBoolean("visual.nametag.show-own", false);
        hideWhenSneaking = c.getBoolean("visual.nametag.hide-when-sneaking", true);
        nametagFormat = c.getString("visual.nametag.format", "<tag> <name>");
        backgroundArgb = parseArgb(c.getString("visual.nametag.background", "00000000"));
        shadow = c.getBoolean("visual.nametag.shadow", true);
        seeThrough = c.getBoolean("visual.nametag.see-through", false);
        viewDistance = Math.max(8, Math.min(128, c.getDouble("visual.view-distance", 48)));
        transformInterval = clamp(c.getInt("visual.transform-interval", 2), 1, 20);
        textInterval = clamp(c.getInt("visual.text-interval", 2), 1, 40);
        clientMount = c.getBoolean("visual.client-mount", true);
        followSmoothing = clamp(c.getInt("visual.follow-smoothing", 2), 0, 59);
        maxEntities = clamp(c.getInt("visual.max-entities-per-player", 12), 1, 64);
        mobsEnabled = c.getBoolean("visual.mobs.enabled", true);
        mobsPackets = c.getBoolean("visual.mobs.packets", true);
        maxMobEntities = clamp(c.getInt("visual.mobs.max-per-player", 4), 0, 16);
        fullbright = c.getBoolean("visual.fullbright", true);
        previewSeconds = clamp(c.getInt("visual.preview-seconds", 15), 3, 120);

        chatEnabled = c.getBoolean("chat.enabled", true);
        chatFormat = c.getString("chat.format", "<tag> <name><dark_gray> » </dark_gray><white><message>");
        chatReadable = c.getBoolean("chat.readable-colors", true);
        tablistEnabled = c.getBoolean("tablist.enabled", true);
        tablistInterval = clamp(c.getInt("tablist.interval", 2), 1, 100);
        tablistFormat = c.getString("tablist.format", "<tag> <name>");
        tablistFramesPerCycle = clamp(c.getInt("tablist.frames-per-cycle", 20), 2, 60);
        tablistMaxPackets = clamp(c.getInt("tablist.max-packets-per-second", 2000), 50, 100000);
        tablistReadable = c.getBoolean("tablist.readable-colors", true);

        compatTablistWithTab = c.getBoolean("compatibility.disable-tablist-with-tab-plugin", true);
        compatForceAboveWithTab = c.getBoolean("compatibility.force-above-with-tab-plugin", true);
        compatPapi = c.getBoolean("compatibility.placeholderapi", true);
        debug = c.getBoolean("debug", false);
    }

    /** Grava os valores editáveis pelo painel de configurações. */
    public void write(FileConfiguration c) {
        c.set("interface.mode", interfaceMode.name());
        c.set("visual.enabled", visualEnabled);
        c.set("visual.group-selection", groupSelection.name());
        c.set("visual.nametag.mode", nametagMode.name());
        c.set("visual.nametag.show-own", showOwn);
        c.set("visual.nametag.hide-when-sneaking", hideWhenSneaking);
        c.set("visual.view-distance", viewDistance);
        c.set("visual.transform-interval", transformInterval);
        c.set("visual.text-interval", textInterval);
        c.set("visual.particle-interval", null);
        c.set("visual.force-particles", null);
        c.set("visual.own-particles", null);
        c.set("visual.max-entities-per-player", maxEntities);
        c.set("visual.mobs.enabled", mobsEnabled);
        c.set("visual.mobs.packets", mobsPackets);
        c.set("visual.mobs.max-per-player", maxMobEntities);
        c.set("chat.enabled", chatEnabled);
        c.set("tablist.enabled", tablistEnabled);
        c.set("tablist.interval", tablistInterval);
        c.set("tablist.frames-per-cycle", tablistFramesPerCycle);
        c.set("debug", debug);
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    private static int parseArgb(String s) {
        try {
            s = s.replace("#", "").trim();
            if (s.length() == 6) s = "FF" + s;
            return (int) Long.parseLong(s, 16);
        } catch (Exception e) {
            return 0;
        }
    }

    static <E extends Enum<E>> E parse(Class<E> type, String s, E def) {
        if (s == null) return def;
        String v = s.trim().toUpperCase(Locale.ROOT);
        // YAML 1.1 (Bukkit) lê OFF/NO sem aspas como booleano false (e ON/YES como true)
        if (v.equals("FALSE")) v = "OFF";
        else if (v.equals("TRUE")) v = "ON";
        try {
            return Enum.valueOf(type, v);
        } catch (IllegalArgumentException e) {
            return def;
        }
    }
}
