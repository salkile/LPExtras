package dev.lpextras.gui;

import dev.lpextras.util.Sched;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.SingleOptionDialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Renderiza um {@link Panel} usando a Dialog API nativa do Paper (Minecraft 1.21.6+ / Paper 1.21.7+).
 * Esta classe só é carregada quando a API existe no servidor.
 */
final class DialogRenderer {

    private static final ClickCallback.Options OPTIONS = ClickCallback.Options.builder()
            .uses(1)
            .lifetime(Duration.ofMinutes(15))
            .build();

    private DialogRenderer() {}

    static void open(Player player, Panel panel, Consumer<Runnable> onAction) {
        player.showDialog(build(panel, onAction));
    }

    /** Constrói o Dialog nativo a partir do painel (sem exibir). */
    static Dialog build(Panel panel, Consumer<Runnable> onAction) {
        List<DialogBody> body = new ArrayList<>();
        for (Component c : panel.body) body.add(DialogBody.plainMessage(c, 340));

        List<DialogInput> inputs = new ArrayList<>();
        for (Panel.Input in : panel.inputs) {
            switch (in) {
                case Panel.TextInput t -> {
                    var b = DialogInput.text(t.key(), t.label()).initial(t.initial()).maxLength(Math.max(t.maxLength(), t.initial().length())).width(300);
                    inputs.add(b.build());
                }
                case Panel.BoolInput b -> inputs.add(DialogInput.bool(b.key(), b.label()).initial(b.initial()).build());
                case Panel.NumberInput n -> inputs.add(DialogInput.numberRange(n.key(), n.label(), n.min(), n.max())
                        .step(n.step() > 0 ? n.step() : null).initial(n.initial()).width(300).build());
                case Panel.OptionInput o -> {
                    List<SingleOptionDialogInput.OptionEntry> entries = new ArrayList<>();
                    for (Panel.Option op : o.options()) {
                        entries.add(SingleOptionDialogInput.OptionEntry.create(op.id(), op.display(), op.id().equals(o.initial())));
                    }
                    inputs.add(DialogInput.singleOption(o.key(), o.label(), entries).width(300).build());
                }
            }
        }

        List<ActionButton> buttons = new ArrayList<>();
        for (Panel.Button b : panel.buttons) buttons.add(button(panel, b, onAction));
        ActionButton exit = panel.exit == null ? null : button(panel, panel.exit, onAction);
        if (buttons.isEmpty()) {
            if (exit != null) {
                buttons.add(exit);
                exit = null;
            } else {
                buttons.add(ActionButton.builder(Component.text("OK")).width(100).build());
            }
        }

        final List<ActionButton> finalButtons = buttons;
        final ActionButton finalExit = exit;
        Dialog dialog = Dialog.create(f -> f.empty()
                .base(DialogBase.builder(panel.title)
                        .canCloseWithEscape(true)
                        .pause(false)
                        .afterAction(DialogBase.DialogAfterAction.CLOSE)
                        .body(body)
                        .inputs(inputs)
                        .build())
                .type(finalExit == null
                        ? DialogType.multiAction(finalButtons).columns(Math.max(1, panel.columns)).build()
                        : DialogType.multiAction(finalButtons).exitAction(finalExit).columns(Math.max(1, panel.columns)).build()));
        return dialog;
    }

    private static ActionButton button(Panel panel, Panel.Button b, Consumer<Runnable> onAction) {
        var builder = ActionButton.builder(b.label()).width(Math.max(40, Math.min(1024, b.width())));
        if (b.tooltip() != null) builder.tooltip(b.tooltip());
        if (b.action() != null) {
            builder.action(DialogAction.customClick((DialogResponseView view, net.kyori.adventure.audience.Audience audience) -> {
                if (!(audience instanceof Player p)) return;
                PanelValues values = read(panel, view);
                Sched.sync(() -> onAction.accept(() -> b.action().run(p, values)));
            }, OPTIONS));
        }
        return builder.build();
    }

    private static PanelValues read(Panel panel, DialogResponseView view) {
        PanelValues v = PanelValues.defaults(panel);
        for (Panel.Input in : panel.inputs) {
            try {
                switch (in) {
                    case Panel.TextInput t -> {
                        String s = view.getText(t.key());
                        if (s != null) v.put(t.key(), s);
                    }
                    case Panel.BoolInput b -> {
                        Boolean s = view.getBoolean(b.key());
                        if (s != null) v.put(b.key(), s);
                    }
                    case Panel.NumberInput n -> {
                        Float s = view.getFloat(n.key());
                        if (s != null) v.put(n.key(), s);
                    }
                    case Panel.OptionInput o -> {
                        String s = view.getText(o.key());
                        if (s != null) v.put(o.key(), s);
                    }
                }
            } catch (Exception ignored) {
                // mantém o padrão
            }
        }
        return v;
    }

    static void close(Player p) {
        try {
            p.closeDialog();
        } catch (Throwable ignored) {
            // versões sem closeDialog
        }
    }
}
