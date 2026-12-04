package dev.lpextras.visual;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/** Armazena os perfis visuais por grupo em visuals.yml. */
public final class ProfileStore {

    private final JavaPlugin plugin;
    private final File file;
    private final Map<String, VisualProfile> profiles = new ConcurrentHashMap<>();

    public ProfileStore(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "visuals.yml");
    }

    public void load() {
        if (!file.exists()) plugin.saveResource("visuals.yml", false);
        profiles.clear();
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection groups = y.getConfigurationSection("groups");
        if (groups != null) {
            for (String key : groups.getKeys(false)) {
                String id = key.toLowerCase(Locale.ROOT);
                profiles.put(id, VisualProfile.load(id, groups.getConfigurationSection(key)));
            }
        }
        int dropped = 0, converted = 0;
        for (VisualProfile vp : profiles.values()) {
            dropped += vp.legacyDropped;
            converted += vp.legacyConverted;
        }
        if (dropped > 0 || converted > 0) {
            plugin.getLogger().info("Visuais: " + dropped + " efeito(s) de partícula removido(s) e " + converted
                    + " efeito(s) de queda convertido(s) em símbolos ❄ (partículas foram removidas na 1.1.0). visuals.yml atualizado.");
            try {
                java.io.File bak = new java.io.File(file.getParentFile(), "visuals-backup-1.0.yml");
                if (!bak.exists()) java.nio.file.Files.copy(file.toPath(), bak.toPath());
            } catch (Exception ignored) {
                // sem backup: segue a migração
            }
            save();
        }
    }

    public synchronized void save() {
        YamlConfiguration y = new YamlConfiguration();
        y.options().setHeader(java.util.List.of(
                "LPExtras - perfis visuais por grupo do LuckPerms",
                "Editado pelo /elp -> Visual. A chave é o nome do grupo no LuckPerms."));
        ConfigurationSection groups = y.createSection("groups");
        for (Map.Entry<String, VisualProfile> e : new TreeMap<>(profiles).entrySet()) {
            e.getValue().save(groups.createSection(e.getKey()));
        }
        try {
            y.save(file);
        } catch (IOException ex) {
            plugin.getLogger().log(Level.SEVERE, "Não foi possível salvar visuals.yml", ex);
        }
    }

    public VisualProfile get(String group) {
        return group == null ? null : profiles.get(group.toLowerCase(Locale.ROOT));
    }

    /** Retorna o perfil do grupo, criando um vazio se não existir. */
    public VisualProfile getOrCreate(String group) {
        return profiles.computeIfAbsent(group.toLowerCase(Locale.ROOT), id -> {
            VisualProfile p = new VisualProfile(id);
            p.enabled = false;
            return p;
        });
    }

    public void put(VisualProfile p) {
        profiles.put(p.id.toLowerCase(Locale.ROOT), p);
    }

    public void remove(String group) {
        profiles.remove(group.toLowerCase(Locale.ROOT));
    }

    public Map<String, VisualProfile> all() {
        return profiles;
    }
}
