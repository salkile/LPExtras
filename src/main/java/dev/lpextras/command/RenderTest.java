package dev.lpextras.command;

import dev.lpextras.engine.Rig;
import dev.lpextras.visual.EffectSpec;
import dev.lpextras.visual.EffectType;
import dev.lpextras.visual.VisualProfile;
import org.bukkit.Material;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.util.Transformation;

import java.util.List;

/** Autoteste dos modos 2D/3D em entidades reais. */
final class RenderTest {

    private RenderTest() {}

    static VisualProfile profile() {
        VisualProfile vp = new VisualProfile("lpx_selftest_2d3d");
        vp.tag.text = "2D/3D";
        vp.effects.add(effect(EffectType.ITEM, Material.DIAMOND_SWORD, EffectSpec.Render.D2, "Y", 90));   // eixo Y ignorado em 2D
        vp.effects.add(effect(EffectType.ITEM, Material.DIAMOND_BLOCK, EffectSpec.Render.D2, "Z", 45));
        vp.effects.add(effect(EffectType.ITEM, Material.DIAMOND_SWORD, EffectSpec.Render.D3, "Y", 90));
        vp.effects.add(effect(EffectType.BLOCK, Material.GOLD_BLOCK, EffectSpec.Render.D2, "Z", 0));
        vp.effects.add(effect(EffectType.BLOCK, Material.GOLD_BLOCK, EffectSpec.Render.D3, "Y", 60));
        return vp;
    }

    private static EffectSpec effect(EffectType t, Material m, EffectSpec.Render r, String axis, double spin) {
        EffectSpec e = new EffectSpec();
        e.type = t;
        e.material = m;
        e.render = r;
        e.spinAxis = axis;
        e.spin = spin;
        e.movement = "ORBITAL";
        e.scale = 0.4;
        e.tilt = -45;
        return e;
    }

    static String check(Rig rig) {
        List<Display> ents = rig.effectEntities();
        if (ents.size() != 5) throw new IllegalStateException("esperava 5 entidades 2D/3D, há " + ents.size());
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 5; i++) {
            Display d = ents.get(i);
            Transformation t = d.getTransformation();
            float sx = t.getScale().x(), sz = t.getScale().z();
            var q = t.getLeftRotation();
            boolean flat = sz <= sx * 0.02f + 1e-6f;
            boolean onlyZ = Math.abs(q.x()) < 1e-4 && Math.abs(q.y()) < 1e-4;
            switch (i) {
                case 0 -> {
                    need(flat && onlyZ, "item 2D deve ser plano e girar só no plano da tela");
                    need(((ItemDisplay) d).getItemDisplayTransform() == ItemDisplay.ItemDisplayTransform.GUI, "item 2D (espada) deve usar o ícone do inventário (GUI)");
                    need(d.getBillboard() == Display.Billboard.CENTER, "2D deve ficar sempre de frente");
                }
                case 1 -> {
                    need(flat && onlyZ, "bloco-item 2D deve ser plano");
                    need(((ItemDisplay) d).getItemDisplayTransform() == ItemDisplay.ItemDisplayTransform.FIXED, "bloco-item 2D deve mostrar a face frontal (FIXED)");
                }
                case 2 -> need(!flat && Math.abs(sz - sx) < 1e-4 && ((ItemDisplay) d).getItemDisplayTransform() == ItemDisplay.ItemDisplayTransform.GUI, "item 3D deve ter volume");
                case 3 -> need(flat && d instanceof BlockDisplay, "bloco 2D deve ser a face plana");
                case 4 -> need(!flat && !onlyZ && d instanceof BlockDisplay, "bloco 3D deve girar em Y com volume");
                default -> { }
            }
            sb.append(i == 0 ? "" : " · ").append(i < 2 || i == 3 ? "2D" : "3D").append(' ').append(d.getType().name().toLowerCase().replace("_display", ""))
                    .append(String.format(java.util.Locale.ROOT, " z/x=%.3f", sz / Math.max(1e-6f, sx)));
        }
        return sb.toString();
    }

    private static void need(boolean c, String msg) {
        if (!c) throw new IllegalStateException(msg);
    }
}
