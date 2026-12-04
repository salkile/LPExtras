package dev.lpextras.visual;

import dev.lpextras.util.Text;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.MemoryConfiguration;

import java.util.Locale;

/** Um efeito visual (item, bloco ou símbolo) ligado à tag. */
public final class EffectSpec {

    public EffectType type = EffectType.ITEM;
    /** Material do item/bloco (ITEM/BLOCK). */
    public Material material = Material.NETHERITE_SWORD;
    /** Símbolo/texto do efeito TEXT. */
    public String text = "★";
    /** Dono da cabeça quando material = PLAYER_HEAD. "%owner%" = o próprio jogador. */
    public String headOwner = "%owner%";
    /** Id do movimento (ver Movements) — também aceita movimentos registrados pela API. */
    public String movement = "HORIZONTAL";
    /** Segundos por ciclo de movimento. */
    public double cycle = 3.0;
    /** Multiplicador de velocidade (período real = cycle / speed). */
    public double speed = 1.0;
    /** Deslocamento vertical a partir do centro da tag (blocos). */
    public double height = 0.0;
    /** Amplitude/raio do movimento (blocos). 0 = automático (baseado na largura da tag). */
    public double distance = 0.0;
    /** Escala da entidade. */
    public double scale = 0.4;
    /** Inclinação fixa em graus (ex.: -45 deixa a espada na horizontal). */
    public double tilt = 0.0;
    /** Rotação contínua em graus/segundo. */
    public double spin = 0.0;
    /** Eixo da rotação contínua: X, Y ou Z. */
    public String spinAxis = "Z";
    /** Quantidade de cópias (distribuídas ao longo do ciclo). */
    public int count = 1;
    /** Contorno brilhante (glow) na entidade. */
    public boolean glow = false;
    /** Usa a cor atual do gradiente da tag (texto e glow compartilham o ciclo da tag). */
    public boolean syncColor = true;
    /** Cor fixa quando sync-color = false. */
    public TextColor color = NamedTextColor.WHITE;
    public boolean enabled = true;
    /** Renderização de ITEM/BLOCK: {@code 2D} = sprite plano frontal (o ícone do inventário, sem perspectiva,
     * sem espessura; só gira no plano da tela) · {@code 3D} = modelo com volume, de frente, com todas as
     * rotações. Ignorado em TEXT e MOB.
     */
    public Render render = Render.D3;
    /** Configurações exclusivas quando {@code type == EffectType.MOB}. */
    public MobSpec mob = new MobSpec();

    public enum Render {
        D2("2D", "Sprite plano (ícone do inventário)"),
        D3("3D", "Modelo com volume");

        public final String id;
        public final String label;

        Render(String id, String label) {
            this.id = id;
            this.label = label;
        }

        public static Render parse(String s, Render def) {
            if (s == null) return def;
            String v = s.trim().toUpperCase(Locale.ROOT);
            if (v.equals("2D") || v.equals("D2") || v.equals("FLAT") || v.equals("SPRITE")) return D2;
            if (v.equals("3D") || v.equals("D3") || v.equals("MODEL")) return D3;
            return def;
        }
    }

    /** Eixo efetivo da rotação contínua (em 2D só existe giro no plano da tela). */
    public String effectiveAxis() {
        return type != EffectType.TEXT && type != EffectType.MOB && render == Render.D2 ? "Z" : spinAxis;
    }

    /**
     * Lê um efeito. Retorna {@code null} para efeitos de partícula de versões antigas (o sistema de
     * partículas foi removido): eles são simplesmente ignorados. Efeitos {@code SNOWFALL} antigos são
     * convertidos em símbolos ❄ caindo (movimento FALL), feitos com Text Display.
     */
    public static EffectSpec load(ConfigurationSection s) {
        EffectSpec e = new EffectSpec();
        if (s == null) return e;
        String rawType = s.getString("type", "ITEM").trim().toUpperCase(Locale.ROOT);
        if (rawType.equals("PARTICLE") || rawType.equals("PARTICLES")) return null;
        boolean legacySnow = rawType.equals("SNOWFALL");
        e.type = legacySnow ? EffectType.TEXT : EffectType.parse(rawType, EffectType.ITEM);
        Material m = Material.matchMaterial(s.getString("material", "NETHERITE_SWORD"));
        e.material = m == null ? Material.NETHERITE_SWORD : m;
        e.text = s.getString("text", "★");
        e.headOwner = s.getString("head-owner", "%owner%");
        e.movement = s.getString("movement", "HORIZONTAL").toUpperCase(Locale.ROOT);
        e.cycle = TagStyle.clamp(s.getDouble("cycle", 3.0), 0.1, 120);
        e.speed = TagStyle.clamp(s.getDouble("speed", 1.0), 0.05, 20);
        e.height = TagStyle.clamp(s.getDouble("height", 0.0), -3, 3);
        e.distance = TagStyle.clamp(s.getDouble("distance", 0.0), 0, 5);
        double defScale = e.type == EffectType.TEXT ? 1.0 : (e.type == EffectType.MOB ? 0.35 : 0.4);
        e.scale = TagStyle.clamp(s.getDouble("scale", defScale), 0.0625, 4);
        e.tilt = s.getDouble("tilt", 0.0);
        e.spin = TagStyle.clamp(s.getDouble("spin", 0.0), -1440, 1440);
        e.spinAxis = s.getString("spin-axis", "Z").toUpperCase(Locale.ROOT);
        e.count = (int) TagStyle.clamp(s.getInt("count", 1), 1, 8);
        e.glow = s.getBoolean("glow", false);
        e.syncColor = s.getBoolean("sync-color", true);
        e.color = Text.color(s.getString("color"), NamedTextColor.WHITE);
        e.enabled = s.getBoolean("enabled", true);
        e.render = Render.parse(s.getString("render"), Render.D3);
        if (e.type == EffectType.MOB) {
            e.mob = MobSpec.load(s);
            e.count = 1;
        }
        if (legacySnow) {
            e.text = "❄";
            e.movement = "FALL";
            e.count = (int) TagStyle.clamp(s.getInt("density", 2) * 2, 3, 6);
            e.scale = TagStyle.clamp(s.getDouble("scale", 0.7), 0.3, 1.2);
            e.cycle = TagStyle.clamp(s.getDouble("cycle", 3.0), 2.0, 8.0);
            if (!s.contains("sync-color")) e.syncColor = false;
            if (!s.contains("color")) e.color = NamedTextColor.WHITE;
        }
        return e;
    }

    public void save(ConfigurationSection s) {
        s.set("type", type.name());
        s.set("material", material.name());
        s.set("text", text);
        s.set("head-owner", headOwner);
        s.set("movement", movement);
        s.set("cycle", cycle);
        s.set("speed", speed);
        s.set("height", height);
        s.set("distance", distance);
        s.set("scale", scale);
        s.set("tilt", tilt);
        s.set("spin", spin);
        s.set("spin-axis", spinAxis);
        s.set("count", type == EffectType.MOB ? 1 : count);
        s.set("glow", glow);
        s.set("sync-color", syncColor);
        s.set("color", Text.hex(color));
        s.set("enabled", enabled);
        if (type == EffectType.ITEM || type == EffectType.BLOCK) s.set("render", render.id);
        else s.set("render", null);
        if (type == EffectType.MOB) mob.save(s);
        else MobSpec.clearKeys(s);
    }

    public EffectSpec copy() {
        MemoryConfiguration mc = new MemoryConfiguration();
        save(mc);
        return load(mc);
    }

    /** Período efetivo do ciclo em segundos. */
    public double period() {
        return Math.max(0.05, cycle / Math.max(0.05, speed));
    }

    public String summary() {
        if (type == EffectType.MOB) {
            MobCatalog.Entry entry = MobCatalog.get(mob.entityType);
            String mName = entry != null ? entry.label() : MobCatalog.prettify(mob.entityType);
            String age = mob.baby ? " (bebê)" : "";
            return "Mob · " + mName + age + " · " + mob.behavior.label.toLowerCase(Locale.ROOT)
                    + (enabled ? "" : " (desativado)");
        }
        String what = switch (type) {
            case ITEM, BLOCK -> material.name().toLowerCase(Locale.ROOT);
            case TEXT -> text;
            case MOB -> mob.entityType;
        };
        return type.label + (type != EffectType.TEXT ? " " + render.id : "") + " · " + what + " · " + movement.toLowerCase(Locale.ROOT) + (enabled ? "" : " (desativado)");
    }
}
