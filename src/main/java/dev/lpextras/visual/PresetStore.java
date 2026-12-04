package dev.lpextras.visual;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.logging.Level;

/** Presets de tags/animações (presets.yml) + exportação/importação. */
public final class PresetStore {

    private final JavaPlugin plugin;
    private final File file;
    private final File exportDir;
    private final File importDir;
    private final Map<String, VisualProfile> presets = new TreeMap<>();

    public PresetStore(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "presets.yml");
        this.exportDir = new File(plugin.getDataFolder(), "presets/export");
        this.importDir = new File(plugin.getDataFolder(), "presets/import");
    }

    public synchronized void load() {
        if (!file.exists()) plugin.saveResource("presets.yml", false);
        exportDir.mkdirs();
        importDir.mkdirs();
        presets.clear();
        int migrated = 0;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection sec = y.getConfigurationSection("presets");
        if (sec != null) for (String k : sec.getKeys(false)) {
            String id = k.toLowerCase(Locale.ROOT);
            presets.put(id, VisualProfile.load(id, sec.getConfigurationSection(k)));
        }
        // presets embutidos novos (de versões mais novas do plugin) que ainda não estão no presets.yml do servidor
        try (java.io.InputStream in = plugin.getResource("presets.yml")) {
            if (in != null) {
                YamlConfiguration def = YamlConfiguration.loadConfiguration(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
                ConfigurationSection ds = def.getConfigurationSection("presets");
                if (ds != null) for (String k : ds.getKeys(false)) {
                    String id = k.toLowerCase(Locale.ROOT);
                    VisualProfile cur = presets.get(id);
                    // preset embutido novo, ou preset embutido antigo que usava partículas (removidas na 1.1.0):
                    // usa a versão atual, feita só com entidades de exibição
                    if (cur == null || cur.legacyDropped > 0 || cur.legacyConverted > 0) {
                        presets.put(id, VisualProfile.load(id, ds.getConfigurationSection(k)));
                        if (cur != null) migrated++;
                    }
                }
            }
        } catch (IOException ex) {
            plugin.getLogger().log(Level.WARNING, "Não foi possível ler os presets embutidos", ex);
        }
        int dropped = 0;
        for (VisualProfile vp : presets.values()) dropped += vp.legacyDropped + vp.legacyConverted;
        if (migrated > 0 || dropped > 0) {
            plugin.getLogger().info("Presets: " + migrated + " preset(s) embutido(s) atualizado(s) e " + dropped
                    + " efeito(s) de partícula antigo(s) removido(s)/convertido(s) (partículas foram removidas na 1.1.0).");
            try {
                java.io.File bak = new java.io.File(file.getParentFile(), "presets-backup-1.0.yml");
                if (!bak.exists()) java.nio.file.Files.copy(file.toPath(), bak.toPath());
            } catch (Exception ignored) {
                // sem backup: segue a migração
            }
            save();
        }
    }

    public synchronized void save() {
        YamlConfiguration y = new YamlConfiguration();
        ConfigurationSection sec = y.createSection("presets");
        for (Map.Entry<String, VisualProfile> e : presets.entrySet()) e.getValue().save(sec.createSection(e.getKey()));
        try {
            y.save(file);
        } catch (IOException ex) {
            plugin.getLogger().log(Level.SEVERE, "Não foi possível salvar presets.yml", ex);
        }
    }

    public synchronized VisualProfile get(String id) {
        return presets.get(id.toLowerCase(Locale.ROOT));
    }

    public synchronized List<VisualProfile> all() {
        return new ArrayList<>(presets.values());
    }

    public synchronized void put(VisualProfile p) {
        presets.put(p.id.toLowerCase(Locale.ROOT), p);
        save();
    }

    public synchronized boolean remove(String id) {
        boolean r = presets.remove(id.toLowerCase(Locale.ROOT)) != null;
        if (r) save();
        return r;
    }

    /** Exporta um preset para presets/export/&lt;id&gt;.yml. */
    public synchronized File export(String id) throws IOException {
        VisualProfile p = get(id);
        if (p == null) throw new IOException("Preset não encontrado: " + id);
        YamlConfiguration y = new YamlConfiguration();
        y.options().setHeader(List.of("Preset exportado pelo LPExtras. Coloque em plugins/LPExtras/presets/import/ para importar."));
        p.save(y.createSection("presets").createSection(p.id));
        exportDir.mkdirs();
        File out = new File(exportDir, p.id + ".yml");
        y.save(out);
        return out;
    }

    /** Lista os arquivos .yml disponíveis em presets/import/. */
    public List<File> importable() {
        importDir.mkdirs();
        List<File> out = new ArrayList<>();
        File[] files = importDir.listFiles((d, n) -> n.toLowerCase(Locale.ROOT).endsWith(".yml"));
        if (files != null) for (File f : files) out.add(f);
        out.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        return out;
    }

    /** Importa um arquivo (formato "presets: {id: {...}}" ou um preset solto na raiz). */
    public synchronized List<String> importFile(File f) {
        List<String> ids = new ArrayList<>();
        YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
        ConfigurationSection sec = y.getConfigurationSection("presets");
        if (sec != null) {
            for (String k : sec.getKeys(false)) {
                String id = k.toLowerCase(Locale.ROOT);
                presets.put(id, VisualProfile.load(id, sec.getConfigurationSection(k)));
                ids.add(id);
            }
        } else if (y.isConfigurationSection("tag")) {
            String id = f.getName().replaceAll("(?i)\\.yml$", "").toLowerCase(Locale.ROOT);
            presets.put(id, VisualProfile.load(id, y));
            ids.add(id);
        }
        if (!ids.isEmpty()) save();
        return ids;
    }

    public File exportDir() {
        return exportDir;
    }

    public File importDir() {
        return importDir;
    }
}
