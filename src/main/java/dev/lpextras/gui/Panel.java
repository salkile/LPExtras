package dev.lpextras.gui;

import dev.lpextras.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Modelo de painel independente de renderização. O mesmo painel é exibido como Dialog nativo
 * do Paper (1.21.7+) ou como menu de baú (fallback para 1.21–1.21.5 / clientes antigos).
 */
public final class Panel {

    @FunctionalInterface
    public interface Action {
        void run(Player player, PanelValues values);
    }

    public record Button(Component label, Component tooltip, Material icon, Action action, int width) {}

    public sealed interface Input permits TextInput, BoolInput, NumberInput, OptionInput {
        String key();
        Component label();
    }

    public record TextInput(String key, Component label, String initial, int maxLength, boolean multiline) implements Input {}

    public record BoolInput(String key, Component label, boolean initial) implements Input {}

    public record NumberInput(String key, Component label, float min, float max, float step, float initial) implements Input {}

    public record Option(String id, Component display) {}

    public record OptionInput(String key, Component label, List<Option> options, String initial) implements Input {}

    public final Component title;
    public final List<Component> body = new ArrayList<>();
    public final List<Input> inputs = new ArrayList<>();
    public final List<Button> buttons = new ArrayList<>();
    public Button exit;
    public int columns = 2;
    public int buttonWidth = 150;
    public Material bodyIcon = Material.BOOK;

    public Panel(Component title) {
        this.title = title;
    }

    public static Panel of(String titleMiniMessage) {
        return new Panel(Text.mm(titleMiniMessage));
    }

    // ------------------------------------------------------------ helpers

    public Panel line(String mm) {
        body.add(Text.mm(mm));
        return this;
    }

    public Panel line(Component c) {
        body.add(c);
        return this;
    }

    public Panel button(String labelMm, String tooltipMm, Material icon, Action action) {
        buttons.add(new Button(Text.mm(labelMm), tooltipMm == null ? null : Text.mm(tooltipMm), icon, action, buttonWidth));
        return this;
    }

    public Panel button(Component label, Component tooltip, Material icon, Action action) {
        buttons.add(new Button(label, tooltip, icon, action, buttonWidth));
        return this;
    }

    public Panel back(Action action) {
        exit = new Button(Text.mm("<gray>← Voltar"), Text.mm("<gray>Voltar ao menu anterior"), Material.ARROW, action, 100);
        return this;
    }

    public Panel close() {
        exit = new Button(Text.mm("<gray>Fechar"), null, Material.BARRIER, (p, v) -> p.closeInventory(), 100);
        return this;
    }

    public Panel text(String key, String labelMm, String initial, int maxLength) {
        inputs.add(new TextInput(key, Text.mm(labelMm), initial == null ? "" : initial, Math.max(1, maxLength), false));
        return this;
    }

    public Panel bool(String key, String labelMm, boolean initial) {
        inputs.add(new BoolInput(key, Text.mm(labelMm), initial));
        return this;
    }

    public Panel number(String key, String labelMm, double min, double max, double step, double initial) {
        float init = (float) Math.max(min, Math.min(max, initial));
        // alinha o valor inicial ao passo para o slider nativo aceitar
        if (step > 0) init = (float) (min + Math.round((init - min) / step) * step);
        init = (float) Math.max(min, Math.min(max, init));
        inputs.add(new NumberInput(key, Text.mm(labelMm), (float) min, (float) max, (float) step, init));
        return this;
    }

    public Panel option(String key, String labelMm, List<Option> options, String initial) {
        if (options.isEmpty()) return this;
        String init = initial;
        boolean found = false;
        for (Option o : options) if (o.id().equals(initial)) found = true;
        if (!found) init = options.get(0).id();
        inputs.add(new OptionInput(key, Text.mm(labelMm), options, init));
        return this;
    }

    public static Option opt(String id, String displayMm) {
        return new Option(id, Text.mm(displayMm));
    }
}
