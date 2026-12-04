package dev.lpextras.command;

import dev.lpextras.LPExtrasPlugin;
import dev.lpextras.menu.GradientStudio;
import dev.lpextras.visual.VisualProfile;
import net.kyori.adventure.text.format.TextColor;

import java.util.List;

/** Autoteste do Gradient Studio (as mesmas operações que os botões do Dialog executam). */
final class StudioTest {

    private StudioTest() {}

    static String run(LPExtrasPlugin plugin) {
        String group = "lpx_selftest_studio";
        VisualProfile vp = plugin.profiles().getOrCreate(group);
        vp.tag.colors = new java.util.ArrayList<>(List.of(TextColor.color(0x123456)));
        GradientStudio studio = plugin.menus().visual.studio;
        GradientStudio.Draft d = studio.newDraft(group);
        try {
            check(d.colors().equals(List.of(TextColor.color(0x123456))), "rascunho não começou com as cores salvas");
            GradientStudio.clear(d);
            // ordem dos cliques: azul, vermelho, amarelo, azul (repetição permitida) — nunca ordenada
            GradientStudio.Dye[] clicks = {GradientStudio.Dye.BLUE, GradientStudio.Dye.RED, GradientStudio.Dye.YELLOW, GradientStudio.Dye.BLUE};
            for (GradientStudio.Dye c : clicks) GradientStudio.add(d, c.color);
            check(d.colors().equals(List.of(GradientStudio.Dye.BLUE.color, GradientStudio.Dye.RED.color, GradientStudio.Dye.YELLOW.color, GradientStudio.Dye.BLUE.color)), "ordem alterada: " + d.colors());
            GradientStudio.move(d, 2, -1); // amarelo sobe
            check(d.colors().get(1).equals(GradientStudio.Dye.YELLOW.color) && d.colors().get(2).equals(GradientStudio.Dye.RED.color), "reordenar falhou");
            GradientStudio.move(d, 0, -1); // inválido: nada muda
            GradientStudio.remove(d, 3);
            check(d.colors().size() == 3, "remover falhou");
            int hex = GradientStudio.addHex(d, "#FF8800, inválido, #00CCFF");
            check(hex == 2 && d.colors().get(3).equals(TextColor.color(0xFF8800)) && d.colors().get(4).equals(TextColor.color(0x00CCFF)), "HEX misturado falhou");
            GradientStudio.reset(d);
            check(d.colors().equals(List.of(TextColor.color(0x123456))), "restaurar falhou");
            GradientStudio.clear(d);
            check(d.colors().isEmpty() && !studio.apply(d), "limpar/aplicar vazio falhou");
            for (GradientStudio.Dye c : GradientStudio.Dye.values()) GradientStudio.add(d, c.color);
            check(d.colors().size() == 16 && !GradientStudio.add(d, TextColor.color(1)), "limite de 16 cores falhou");
            GradientStudio.clear(d);
            GradientStudio.add(d, GradientStudio.Dye.MAGENTA.color);
            GradientStudio.add(d, GradientStudio.Dye.CYAN.color);
            GradientStudio.add(d, GradientStudio.Dye.LIME.color);
            check(studio.apply(d), "aplicar falhou");
            // persistência: relê o visuals.yml do disco
            plugin.profiles().load();
            VisualProfile again = plugin.profiles().get(group);
            check(again != null && again.tag.colors.equals(List.of(GradientStudio.Dye.MAGENTA.color, GradientStudio.Dye.CYAN.color, GradientStudio.Dye.LIME.color)),
                    "não persistiu: " + (again == null ? null : again.tag.colors));
            return "ordem preservada, reordenar/remover/limpar/restaurar/HEX/limite/aplicar OK, persistido em visuals.yml";
        } finally {
            plugin.profiles().remove(group);
            plugin.saveVisuals();
        }
    }

    private static void check(boolean c, String msg) {
        if (!c) throw new IllegalStateException(msg);
    }
}
