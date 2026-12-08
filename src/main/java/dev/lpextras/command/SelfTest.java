package dev.lpextras.command;

import dev.lpextras.LPExtrasPlugin;
import dev.lpextras.engine.Rig;
import dev.lpextras.gui.Panel;
import dev.lpextras.lp.LPService;
import dev.lpextras.util.Msg;
import dev.lpextras.util.Sched;
import dev.lpextras.util.Text;
import dev.lpextras.util.Durations;
import dev.lpextras.visual.EffectSpec;
import dev.lpextras.visual.GradientMode;
import dev.lpextras.visual.MovementFrame;
import dev.lpextras.visual.Movements;
import dev.lpextras.visual.TagRenderer;
import dev.lpextras.visual.TagStyle;
import dev.lpextras.visual.VisualProfile;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Display;

import java.util.ArrayList;
import java.util.List;

/**
 * Autoteste executável pelo console (/elp debug selftest). Exercita, no servidor real:
 * gradientes, movimentos, Dialog API, itens de menu, efeitos/seguimento, LuckPerms e o motor de animação
 * (spawna entidades de exibição reais por alguns segundos e confere se foram animadas).
 */
final class SelfTest {

    private SelfTest() {}

    static void run(LPExtrasPlugin plugin, CommandSender s) {
        int ok = 0, fail = 0;
        Msg.send(s, "<gold>Autoteste do LPExtras iniciado…");

        // 1. Gradientes
        try {
            TagStyle st = new TagStyle();
            st.colors = Text.colorsCsv("#FF0000, #000000, #00FF00");
            int comps = 0;
            for (GradientMode m : GradientMode.values()) {
                st.mode = m;
                Component c = TagRenderer.renderTag(st, "TESTE\\nLPX", System.currentTimeMillis());
                if (Text.plain(c).replace("\n", "").length() != 8) throw new IllegalStateException("texto incorreto em " + m);
                comps += c.children().size();
            }
            // continuidade: duas amostras muito próximas no tempo devem ter cores próximas
            st.mode = GradientMode.HORIZONTAL;
            st.cycle = 3;
            double maxJump = 0;
            for (long t = 0; t < 6000; t += 10) {
                var a = TagRenderer.colorAt(st, 0.5, 0, st.phase(t));
                var b = TagRenderer.colorAt(st, 0.5, 0, st.phase(t + 10));
                maxJump = Math.max(maxJump, Math.abs(a.red() - b.red()) + Math.abs(a.green() - b.green()) + Math.abs(a.blue() - b.blue()));
            }
            if (maxJump > 40) throw new IllegalStateException("descontinuidade no ciclo de cores: " + maxJump);
            ok++;
            Msg.send(s, "<green>✔</green> Gradientes: " + GradientMode.values().length + " modos, " + comps + " componentes, maior salto entre frames = " + (int) maxJump);
        } catch (Throwable t) {
            fail++;
            Msg.send(s, "<red>✖</red> Gradientes: " + t);
        }

        // 2. Movimentos
        try {
            MovementFrame f = new MovementFrame();
            int n = 0;
            for (String id : Movements.ids()) {
                for (double p = 0; p < 1; p += 0.05) {
                    Movements.eval(id, p, 0.8, f);
                    double[] all = {f.sx, f.sy, f.sz, f.wx, f.wy, f.wz, f.scale, f.alpha, f.spin};
                    for (double d : all) if (!Double.isFinite(d)) throw new IllegalStateException(id + " gerou NaN/Inf");
                    n++;
                }
            }
            ok++;
            Msg.send(s, "<green>✔</green> Movimentos: " + Movements.ids().size() + " tipos, " + n + " frames válidos");
        } catch (Throwable t) {
            fail++;
            Msg.send(s, "<red>✖</red> Movimentos: " + t);
        }

        // 2b. Utilitários: Durations (conversão de durações) e Text (MiniMessage/cores)
        try {
            if (Durations.parse("1d12h30m").getSeconds() != 131400) throw new IllegalStateException("1d12h30m");
            if (Durations.parse("2w").getSeconds() != 14 * 86400) throw new IllegalStateException("2w");
            if (Durations.parse("45s").getSeconds() != 45) throw new IllegalStateException("45s");
            if (Durations.parse("perm") != null || Durations.parse("") != null) throw new IllegalStateException("perm/vazio deve ser null");
            boolean threw = false;
            try { Durations.parse("abc"); } catch (IllegalArgumentException ex) { threw = true; }
            if (!threw) throw new IllegalStateException("duração inválida deve lançar");
            if (!"1d 12h 30m".equals(Durations.format(Durations.parse("1d12h30m")))) throw new IllegalStateException("formato incorreto");
            if (Text.plain(Text.mm("<green>ok</green>")).equals("ok") != true) throw new IllegalStateException("Text.mm/plain");
            if (Text.plain(Text.mm("<red>a</red><blue>b</blue>")).equals("ab") != true) throw new IllegalStateException("Text.mm multicolorido");
            ok++;
            Msg.send(s, "<green>✔</green> Utilitários: Durations (conversão/formatação) e Text (MiniMessage/plain) OK");
        } catch (Throwable t) {
            fail++;
            Msg.send(s, "<red>✖</red> Utilitários: " + t);
        }

        // 3. Painéis (Dialog nativo + baú)
        try {
            Panel panel = Panel.of("<gold>Autoteste");
            panel.line("<gray>Linha de corpo");
            panel.text("t", "Texto", "abc", 32);
            panel.bool("b", "Bool", true);
            panel.number("n", "Número", 0, 10, 0.5, 3.3);
            panel.option("o", "Opção", List.of(Panel.opt("a", "A"), Panel.opt("b", "B")), "b");
            panel.button("<green>Botão", "<gray>dica", Material.LIME_DYE, (p, v) -> { });
            panel.back((p, v) -> { });
            String r = plugin.panels().selfTest(panel);
            ok++;
            Msg.send(s, "<green>✔</green> Painéis: " + r);
        } catch (Throwable t) {
            fail++;
            Msg.send(s, "<red>✖</red> Painéis: " + t);
        }

        // 4. Seguimento rígido (montagem no cliente) + efeitos válidos nesta versão
        try {
            List<String> bad = new ArrayList<>();
            int count = 0;
            List<VisualProfile> all = new ArrayList<>(plugin.profiles().all().values());
            all.addAll(plugin.presets().all());
            for (VisualProfile vp : all) for (EffectSpec e : vp.effects) {
                count++;
                if (e.type == dev.lpextras.visual.EffectType.ITEM && !e.material.isItem()) bad.add(vp.id + ":" + e.material);
                if (e.type == dev.lpextras.visual.EffectType.BLOCK && !e.material.isBlock()) bad.add(vp.id + ":" + e.material);
            }
            if (!bad.isEmpty()) throw new IllegalStateException("materiais inválidos: " + bad);
            if (!dev.lpextras.engine.ClientMount.available() && plugin.settings().clientMount) {
                throw new IllegalStateException("montagem no cliente indisponível: " + dev.lpextras.engine.ClientMount.failure());
            }
            ok++;
            Msg.send(s, "<green>✔</green> Efeitos: " + count + " válidos · seguimento da tag: "
                    + (dev.lpextras.engine.ClientMount.available() ? "rígido (montagem no cliente)" : "por teleporte (desativado no config)"));
        } catch (Throwable t) {
            fail++;
            Msg.send(s, "<red>✖</red> Efeitos/seguimento: " + t.getMessage());
        }

        // 5. LuckPerms
        try {
            int groups = plugin.lp().groups().size();
            List<LPService.Trace> tr = plugin.lp().traceGroups("lpextras.selftest.node");
            int conflicts = plugin.lp().conflicts().size();
            ok++;
            Msg.send(s, "<green>✔</green> LuckPerms: " + groups + " grupos, rastreador OK (" + tr.size() + " grupos analisados), " + conflicts + " conflito(s)");
        } catch (Throwable t) {
            fail++;
            Msg.send(s, "<red>✖</red> LuckPerms: " + t);
        }

        // 6. Gradient Studio (ordem, reordenar, remover, limpar, restaurar, HEX, aplicar, persistência)
        try {
            String r = StudioTest.run(plugin);
            ok++;
            Msg.send(s, "<green>✔</green> Gradient Studio: " + r);
        } catch (Throwable t) {
            fail++;
            Msg.send(s, "<red>✖</red> Gradient Studio: " + t);
        }

        // 7. Mobs visuais (catálogo dinâmico + variações + pacotes + fluxo de seleção)
        try {
            int mobFailures = MobTest.run(plugin, s);
            if (mobFailures == 0) ok++;
            else fail += mobFailures;
        } catch (Throwable t) {
            fail++;
            Msg.send(s, "<red>✖</red> Mobs: " + t);
        }

        // 7. Motor de animação (entidades reais)
        World w = Bukkit.getWorlds().get(0);
        Location base = w.getSpawnLocation().clone().add(0.5, 3, 0.5);
        // sem jogadores online não há chunks carregados (1.21.9+ removeu os spawn chunks): prende os chunks do teste
        List<org.bukkit.Chunk> tickets = new ArrayList<>();
        for (int dx = 0; dx <= 24; dx += 16) {
            org.bukkit.Chunk c = w.getChunkAt(base.clone().add(dx, 0, 0));
            if (c.addPluginChunkTicket(plugin)) tickets.add(c);
        }
        List<VisualProfile> profiles = new ArrayList<>();
        VisualProfile dd = RenderTest.profile();
        profiles.add(dd);
        profiles.addAll(plugin.profiles().all().values());
        profiles.addAll(plugin.presets().all());
        List<Rig> rigs = new ArrayList<>();
        int i = 0;
        for (VisualProfile vp : profiles) {
            if (i >= 8) break;
            String text = vp.tag.text == null || vp.tag.text.isBlank() ? vp.id.toUpperCase() : vp.tag.text;
            try {
                rigs.add(plugin.engine().headless(vp, base.clone().add(i * 3, 0, 0), text, 6));
                i++;
            } catch (Throwable t) {
                Msg.send(s, "<red>✖</red> Rig " + vp.id + ": " + t);
            }
        }
        final int fOk = ok, fFail = fail;
        Msg.send(s, "<gray>Animando " + rigs.size() + " rigs por 3 segundos em " + w.getName() + "…");
        Sched.later(60L, () -> {
            int entities = 0, displays = 0;
            long transforms = 0, texts = 0, tps = 0;
            for (Rig r : rigs) {
                entities += r.entityCount();
                transforms += r.transformUpdates();
                texts += r.textUpdates();
                tps += r.teleports();
            }
            for (Display d : w.getEntitiesByClass(Display.class)) if (plugin.engine().isRigEntity(d)) displays++;
            // o mundo também contém as entidades dos jogadores online (e de outros mundos não contamos)
            int others = 0;
            for (World ow : Bukkit.getWorlds()) if (ow != w) for (Display d : ow.getEntitiesByClass(Display.class)) if (plugin.engine().isRigEntity(d)) others++;
            int expected = plugin.engine().entityCount() - others;
            String rr;
            boolean renderOk;
            try {
                rr = RenderTest.check(rigs.get(0));
                renderOk = true;
            } catch (Throwable t) {
                rr = t.getMessage();
                renderOk = false;
            }
            Msg.send(s, (renderOk ? "<green>✔</green>" : "<red>✖</red>") + " 2D/3D: " + rr);
            boolean good = entities > 0 && displays == expected && transforms > 0 && texts > 0 && renderOk;
            Msg.send(s, (good ? "<green>✔</green>" : "<red>✖</red>") + " Motor: " + rigs.size() + " rigs, " + entities + " entidades de teste (" + displays
                    + " do LPExtras no mundo, esperado " + expected + "), " + transforms + " keyframes de transformação, " + texts + " frames de texto, " + tps + " teleportes de acompanhamento");
            int total = fOk + fFail + 1;
            int passed = fOk + (good ? 1 : 0);
            Msg.send(s, (passed == total ? "<green><b>AUTOTESTE OK</b>" : "<red><b>AUTOTESTE COM FALHAS</b>") + " <gray>(" + passed + "/" + total + ")");
            Sched.later(80L, () -> {
                int inWorld = 0;
                for (Display d : w.getEntitiesByClass(Display.class)) if (plugin.engine().isRigEntity(d)) inWorld++;
                int elsewhere = 0;
                for (World ow : Bukkit.getWorlds()) if (ow != w) for (Display d : ow.getEntitiesByClass(Display.class)) if (plugin.engine().isRigEntity(d)) elsewhere++;
                int left = inWorld - Math.max(0, plugin.engine().entityCount() - elsewhere); // descontando as dos jogadores online
                Msg.send(s, "<gray>Limpeza após expirar: " + Math.max(0, left) + " entidade(s) de teste restante(s) " + (left <= 0 ? "<green>✔" : "<red>✖")
                        + (inWorld > 0 && left <= 0 ? " <dark_gray>(" + inWorld + " no mundo pertencem a jogadores online)" : ""));
                for (org.bukkit.Chunk c : tickets) c.removePluginChunkTicket(plugin);
            });
        });
    }
}
