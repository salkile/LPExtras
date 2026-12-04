package dev.lpextras.visual;

import dev.lpextras.util.Text;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.List;

/** Configuração do texto/gradiente da tag de um grupo. */
public final class TagStyle {

    /** Texto da tag. Vazio = usa o prefixo do LuckPerms sem formatação. "\n" separa linhas. */
    public String text = "";
    public List<TextColor> colors = new ArrayList<>(List.of(NamedTextColor.WHITE));
    public GradientMode mode = GradientMode.HORIZONTAL;
    /** Segundos para completar um ciclo de cores. */
    public double cycle = 3.0;
    /** Quanto do ciclo de cores cabe na largura do texto (1.0 = ciclo completo). */
    public double spread = 1.0;
    /** +1 = para a direita, -1 = para a esquerda. */
    public int direction = 1;
    public boolean bold = false;
    public boolean italic = false;
    /** Sublinhado. */
    public boolean underline = false;
    /** Tachado. */
    public boolean strikethrough = false;
    public boolean nameGradient = false;
    public TextColor nameColor = NamedTextColor.WHITE;
    public TextColor shineColor = NamedTextColor.WHITE;
    /** Fração de cada etapa usada na transição (modo STEPS). */
    public double stepTransition = 0.25;
    /** Escala da tag acima da cabeça. */
    public double scale = 1.0;
    /** Fecha o ciclo (última cor volta para a primeira) — garante continuidade. */
    public boolean loop = true;

    public static TagStyle load(ConfigurationSection s) {
        TagStyle t = new TagStyle();
        if (s == null) return t;
        t.text = s.getString("text", "");
        t.colors = Text.colors(s.getStringList("colors"));
        t.mode = GradientMode.parse(s.getString("mode"), GradientMode.HORIZONTAL);
        t.cycle = clamp(s.getDouble("cycle", 3.0), 0.2, 120);
        t.spread = clamp(s.getDouble("spread", 1.0), 0.05, 10);
        String dir = s.getString("direction", "RIGHT");
        t.direction = dir.equalsIgnoreCase("LEFT") ? -1 : 1;
        t.bold = s.getBoolean("bold", false);
        t.italic = s.getBoolean("italic", false);
        t.underline = s.getBoolean("underline", false);
        t.strikethrough = s.getBoolean("strikethrough", false);
        t.nameGradient = s.getBoolean("name-gradient", false);
        t.nameColor = Text.color(s.getString("name-color"), NamedTextColor.WHITE);
        t.shineColor = Text.color(s.getString("shine-color"), NamedTextColor.WHITE);
        t.stepTransition = clamp(s.getDouble("step-transition", 0.25), 0, 1);
        t.scale = clamp(s.getDouble("scale", 1.0), 0.2, 4);
        t.loop = s.getBoolean("loop", true);
        return t;
    }

    public void save(ConfigurationSection s) {
        s.set("text", text);
        List<String> hex = new ArrayList<>();
        for (TextColor c : colors) hex.add(Text.hex(c));
        s.set("colors", hex);
        s.set("mode", mode.name());
        s.set("cycle", cycle);
        s.set("spread", spread);
        s.set("direction", direction < 0 ? "LEFT" : "RIGHT");
        s.set("bold", bold);
        s.set("italic", italic);
        if (underline) s.set("underline", true);
        else s.set("underline", null);
        if (strikethrough) s.set("strikethrough", true);
        else s.set("strikethrough", null);
        s.set("name-gradient", nameGradient);
        s.set("name-color", Text.hex(nameColor));
        s.set("shine-color", Text.hex(shineColor));
        s.set("step-transition", stepTransition);
        s.set("scale", scale);
        s.set("loop", loop);
    }

    public TagStyle copy() {
        org.bukkit.configuration.MemoryConfiguration mc = new org.bukkit.configuration.MemoryConfiguration();
        save(mc);
        return load(mc);
    }

    /** Posição contínua no ciclo de cores (0..1), baseada no relógio global — nunca reinicia. */
    public double phase(long nowMillis) {
        double period = cycle * 1000.0;
        double p = (nowMillis % (long) (period * 1000)) / period;
        return p - Math.floor(p);
    }

    static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }
}
