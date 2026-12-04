package dev.lpextras.visual;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.MemoryConfiguration;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Perfil visual de um grupo (ou preset): tag animada + efeitos. */
public final class VisualProfile {

    public String id;
    public boolean enabled = true;
    public TagStyle tag = new TagStyle();
    public final List<EffectSpec> effects = new ArrayList<>();
    /** Apenas para presets. */
    public String description = "";
    /** Apenas para presets: ao aplicar, mantém o texto da tag do grupo. */
    public boolean keepText = true;
    /** Quantos efeitos de partícula (removidos na 1.1.0) foram descartados ao carregar. */
    public transient int legacyDropped;
    /** Quantos efeitos SNOWFALL antigos foram convertidos em símbolos ❄ (FALL). */
    public transient int legacyConverted;

    public VisualProfile(String id) {
        this.id = id;
    }

    @SuppressWarnings("unchecked")
    public static VisualProfile load(String id, ConfigurationSection s) {
        VisualProfile p = new VisualProfile(id);
        if (s == null) return p;
        p.enabled = s.getBoolean("enabled", true);
        p.description = s.getString("description", "");
        p.keepText = s.getBoolean("keep-text", true);
        p.tag = TagStyle.load(s.getConfigurationSection("tag"));
        for (Map<?, ?> raw : s.getMapList("effects")) {
            MemoryConfiguration mc = new MemoryConfiguration();
            for (Map.Entry<?, ?> e : raw.entrySet()) mc.set(String.valueOf(e.getKey()), e.getValue());
            String t = String.valueOf(raw.get("type")).toUpperCase(java.util.Locale.ROOT);
            EffectSpec spec = EffectSpec.load(mc);
            if (spec == null) {
                p.legacyDropped++;
                continue;
            }
            if (t.equals("SNOWFALL")) p.legacyConverted++;
            p.effects.add(spec);
        }
        return p;
    }

    public void save(ConfigurationSection s) {
        s.set("enabled", enabled);
        if (description != null && !description.isEmpty()) s.set("description", description);
        if (!keepText) s.set("keep-text", false);
        tag.save(s.createSection("tag"));
        List<Map<String, Object>> list = new ArrayList<>();
        for (EffectSpec e : effects) {
            MemoryConfiguration mc = new MemoryConfiguration();
            e.save(mc);
            list.add(mc.getValues(false));
        }
        s.set("effects", list);
    }

    public VisualProfile copy(String newId) {
        MemoryConfiguration mc = new MemoryConfiguration();
        save(mc);
        return load(newId, mc);
    }

    /** Aplica um preset neste perfil (mantendo o texto quando o preset pedir). */
    public void applyPreset(VisualProfile preset) {
        String oldText = tag.text;
        TagStyle t = preset.tag.copy();
        if (preset.keepText || t.text == null || t.text.isEmpty()) t.text = oldText;
        this.tag = t;
        effects.clear();
        for (EffectSpec e : preset.effects) effects.add(e.copy());
        enabled = true;
    }
}
