package dev.lpextras.menu;

import dev.lpextras.gui.Panel;
import dev.lpextras.gui.PanelValues;
import dev.lpextras.util.Msg;
import dev.lpextras.util.Text;
import dev.lpextras.visual.EffectSpec;
import dev.lpextras.visual.EffectType;
import dev.lpextras.visual.MobCatalog;
import dev.lpextras.visual.MobSpec;
import dev.lpextras.visual.GradientMode;
import dev.lpextras.visual.Movements;
import dev.lpextras.visual.TagRenderer;
import dev.lpextras.visual.TagStyle;
import dev.lpextras.visual.VisualProfile;
import net.kyori.adventure.text.format.NamedTextColor;
import net.luckperms.api.model.group.Group;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Tag Studio + editor visual de animações. */
public final class VisualMenus {

    private final Menus m;
    public final GradientStudio studio;

    VisualMenus(Menus m) {
        this.m = m;
        this.studio = new GradientStudio(m, this);
    }

    private void changed() {
        m.plugin.saveVisuals();
    }

    // ============================================================ lista

    public void openGroupList(Player p, int page) {
        if (!m.require(p, "lpextras.visual")) return;
        Panel panel = Panel.of("<light_purple><b>Visual</b> <dark_gray>•</dark_gray> <white>Tag Studio");
        panel.line("<gray>Escolha um grupo para editar a tag animada, gradientes e efeitos.");
        panel.line("<dark_gray>As animações aparecem acima da cabeça, no chat e na TAB (configurável).");
        List<Group> groups = m.lp().groups();
        m.paginate(panel, groups, page, g -> {
            VisualProfile vp = m.plugin.profiles().get(g.getName());
            boolean on = vp != null && vp.enabled;
            return new Panel.Button(Text.mm((on ? "<green>✔ " : "<dark_gray>✖ ") + m.tagPreview(g) + " <gray>" + Text.esc(g.getName())),
                    Text.mm(on ? "<gray>" + vp.tag.mode.label + " · " + vp.effects.size() + " efeito(s)" : "<gray>Sem visual personalizado"),
                    on ? Material.NETHERITE_SWORD : Material.WOODEN_SWORD, (pl, v) -> openEditor(pl, g.getName()), 150);
        }, pg -> openGroupList(p, pg));
        panel.back((pl, v) -> m.openMain(pl));
        m.show(p, panel);
    }

    String tagTextFor(String group, VisualProfile vp) {
        if (vp.tag.text != null && !vp.tag.text.isBlank()) return vp.tag.text;
        Group g = m.lp().group(group);
        return g == null ? group.toUpperCase(Locale.ROOT) : m.fallbackTagText(g);
    }

    public void preview(Player p, String group) {
        if (!m.require(p, "lpextras.preview")) return;
        VisualProfile vp = m.plugin.profiles().get(group);
        if (vp == null) {
            Msg.err(p, "O grupo " + group + " não tem visual configurado.");
            return;
        }
        m.plugin.engine().preview(p, vp, tagTextFor(group, vp));
    }

    // ============================================================ editor

    public void openEditor(Player p, String group) {
        if (!m.require(p, "lpextras.visual")) return;
        if (m.lp().group(group) == null) {
            Msg.err(p, "Grupo não encontrado.");
            return;
        }
        VisualProfile vp = m.plugin.profiles().getOrCreate(group);
        String text = tagTextFor(group, vp);
        Panel panel = Panel.of("<light_purple>Visual de <white><b>" + Text.esc(group.toUpperCase(Locale.ROOT)) + "</b>");
        panel.line(Text.mm("<gray>Prévia: ").append(TagRenderer.renderTagAndName(vp.tag, text, p.getName(), System.currentTimeMillis())[0])
                .append(Text.mm(" ")).append(TagRenderer.renderTagAndName(vp.tag, text, p.getName(), System.currentTimeMillis())[1]));
        panel.line("<gray>Status: " + (vp.enabled ? "<green>ativo" : "<red>desativado") + "  <gray>Texto: <white>"
                + Text.esc(vp.tag.text == null || vp.tag.text.isBlank() ? "(prefixo do LP)" : vp.tag.text));
        panel.line("<gray>Gradiente: <white>" + vp.tag.mode.label + "</white> " + Text.swatches(vp.tag.colors)
                + " <gray>ciclo <white>" + vp.tag.cycle + "s</white> · espalhamento <white>" + vp.tag.spread);
        panel.line("<gray>Efeitos: <white>" + vp.effects.size());
        for (EffectSpec e : vp.effects) panel.line("<dark_gray> • <gray>" + Text.esc(e.summary()));

        panel.button("<yellow>✎ Texto e gradiente", "<gray>Texto, cores, tipo e velocidade do gradiente", Material.NAME_TAG, (pl, v) -> openTag(pl, group));
        panel.button("<gradient:#FF5555:#FFFF55:#55FFFF:#FF55FF>🎨 Gradient Studio</gradient>", "<gray>Monte as cores do gradiente com corantes", Material.MAGENTA_DYE, (pl, v) -> studio.open(pl, group));
        panel.button("<light_purple>✦ Efeitos (" + vp.effects.size() + ")", "<gray>Itens, blocos (2D/3D) e símbolos", Material.BLAZE_POWDER, (pl, v) -> openEffects(pl, group));
        if (Menus.has(p, "lpextras.preview"))
            panel.button("<aqua>◉ Pré-visualizar", "<gray>Mostra a animação na sua frente por alguns segundos", Material.ENDER_EYE, (pl, v) -> {
                preview(pl, group);
                openEditor(pl, group);
            });
        panel.button(vp.enabled ? "<red>⏸ Desativar visual" : "<green>▶ Ativar visual", null, vp.enabled ? Material.GRAY_DYE : Material.LIME_DYE, (pl, v) -> {
            vp.enabled = !vp.enabled;
            changed();
            openEditor(pl, group);
        });
        panel.button("<#FFB000>★ Aplicar preset", "<gray>Usa um modelo pronto (mantém o texto)", Material.NETHER_STAR, (pl, v) -> openApplyPreset(pl, group));
        panel.button("<white>⎘ Copiar de outro grupo", "<gray>Duplica o visual de outro grupo", Material.PAPER, (pl, v) -> openCopyFrom(pl, group));
        if (Menus.has(p, "lpextras.presets"))
            panel.button("<green>✔ Salvar como preset", "<gray>Cria um preset a partir deste visual", Material.WRITABLE_BOOK, (pl, v) -> openSaveAsPreset(pl, group));
        panel.button("<red>↺ Resetar visual", "<gray>Remove o visual deste grupo", Material.LAVA_BUCKET, (pl, v) ->
                m.confirm(pl, "Resetar visual", "<gray>Apagar todo o visual de <white>" + Text.esc(group) + "</white>?",
                        (a, b) -> {
                            m.plugin.profiles().remove(group);
                            changed();
                            Msg.ok(a, "Visual resetado.");
                            openGroupList(a, 0);
                        }, (a, b) -> openEditor(a, group)));
        panel.back((pl, v) -> {
            if (Menus.has(pl, "lpextras.groups")) m.groups.openGroup(pl, group);
            else openGroupList(pl, 0);
        });
        m.show(p, panel);
    }

    void openTag(Player p, String group) {
        VisualProfile vp = m.plugin.profiles().getOrCreate(group);
        TagStyle t = vp.tag;
        Panel panel = Panel.of("<yellow>Tag de <white>" + Text.esc(group));
        panel.line("<gray>Texto vazio = usa o prefixo do LuckPerms. Use <white>\\n</white> para várias linhas (tag acima da cabeça).");
        panel.line("<gray>Cores em hex separadas por vírgula, ex.: <white>#FF0000, #000000</white>. Quantas quiser — ou use o <white>🎨 Gradient Studio</white> (corantes).");
        panel.line("<dark_gray>Símbolos úteis: ✦ ★ ✪ ❖ ◆ ⚔ ☠ ❄ ♛ ⚡ ☯ ✿ ❤ ➤ «»");
        panel.text("text", "Texto da tag", t.text, 64);
        panel.text("colors", "Cores", Text.hexCsv(t.colors), 512);
        List<Panel.Option> modes = new ArrayList<>();
        for (GradientMode gm : GradientMode.values()) modes.add(Panel.opt(gm.name(), gm.label + " <dark_gray>- " + gm.description));
        panel.option("mode", "Tipo de gradiente", modes, t.mode.name());
        panel.number("cycle", "Ciclo (segundos)", 0.5, 20, 0.5, t.cycle);
        panel.number("spread", "Espalhamento do gradiente", 0.1, 3, 0.1, t.spread);
        panel.option("dir", "Direção", List.of(Panel.opt("RIGHT", "→ Direita"), Panel.opt("LEFT", "← Esquerda")), t.direction < 0 ? "LEFT" : "RIGHT");
        panel.bool("bold", "Negrito", t.bold);
        panel.bool("italic", "Itálico", t.italic);
        panel.bool("underline", "Sublinhado", t.underline);
        panel.bool("strike", "Tachado", t.strikethrough);
        panel.bool("namegrad", "Gradiente também no nome", t.nameGradient);
        panel.text("namecolor", "Cor do nome", Text.hex(t.nameColor), 16);
        panel.text("shine", "Cor do brilho (modo Brilho)", Text.hex(t.shineColor), 16);
        panel.number("steps", "Transição entre etapas (modo Por etapas)", 0, 1, 0.05, t.stepTransition);
        panel.number("scale", "Escala da tag acima da cabeça", 0.5, 2, 0.1, t.scale);
        panel.button("<green><b>✔ Salvar</b>", null, Material.LIME_DYE, (pl, v) -> {
            applyTag(vp, v);
            changed();
            Msg.ok(pl, "Tag atualizada.");
            openEditor(pl, group);
        });
        if (Menus.has(p, "lpextras.preview"))
            panel.button("<aqua>✔ Salvar e pré-visualizar", null, Material.ENDER_EYE, (pl, v) -> {
                applyTag(vp, v);
                changed();
                preview(pl, group);
                openTag(pl, group);
            });
        panel.button("<gradient:#FF5555:#FFFF55:#55FFFF:#FF55FF>🎨 Gradient Studio</gradient>", "<gray>Escolher as cores com corantes (ordem preservada)", Material.MAGENTA_DYE, (pl, v) -> studio.open(pl, group));
        panel.back((pl, v) -> openEditor(pl, group));
        m.show(p, panel);
    }

    private void applyTag(VisualProfile vp, PanelValues v) {
        TagStyle t = vp.tag;
        t.text = v.text("text");
        t.colors = Text.colorsCsv(v.text("colors"));
        t.mode = GradientMode.parse(v.option("mode"), GradientMode.HORIZONTAL);
        t.cycle = Math.max(0.2, v.number("cycle"));
        t.spread = Math.max(0.05, v.number("spread"));
        t.direction = "LEFT".equals(v.option("dir")) ? -1 : 1;
        t.bold = v.bool("bold");
        t.italic = v.bool("italic");
        if (v.raw("underline") != null) t.underline = v.bool("underline");
        if (v.raw("strike") != null) t.strikethrough = v.bool("strike");
        t.nameGradient = v.bool("namegrad");
        t.nameColor = Text.color(v.text("namecolor"), NamedTextColor.WHITE);
        t.shineColor = Text.color(v.text("shine"), NamedTextColor.WHITE);
        t.stepTransition = v.number("steps");
        t.scale = Math.max(0.2, v.number("scale"));
        vp.enabled = true;
    }

    // =========================================================== efeitos

    void openEffects(Player p, String group) {
        VisualProfile vp = m.plugin.profiles().getOrCreate(group);
        Panel panel = Panel.of("<light_purple>Efeitos de <white>" + Text.esc(group));
        panel.line("<gray>Cada efeito acompanha a tag, preso ao jogador como ela. Itens, blocos e símbolos");
        panel.line("<gray>usam entidades de exibição nativas (sem resource pack).");
        for (int i = 0; i < vp.effects.size(); i++) {
            EffectSpec e = vp.effects.get(i);
            final int idx = i;
            Material icon = switch (e.type) {
                case ITEM, BLOCK -> e.material.isItem() ? e.material : Material.BARRIER;
                case TEXT -> Material.OAK_SIGN;
                case MOB -> MobCatalog.get(e.mob.entityType) != null
                        ? MobCatalog.get(e.mob.entityType).icon()
                        : Material.SPAWNER;
            };
            panel.button((e.enabled ? "<white>" : "<dark_gray>") + "#" + (i + 1) + " " + Text.esc(e.summary()), "<gray>Clique para editar", icon, (pl, v) -> openEffect(pl, group, idx));
        }
        panel.button("<green><b>✚ Novo efeito</b>", null, Material.EMERALD, (pl, v) -> openNewEffect(pl, group));
        panel.back((pl, v) -> openEditor(pl, group));
        m.show(p, panel);
    }

    void openNewEffect(Player p, String group) {
        Panel panel = Panel.of("<green>Novo efeito");
        panel.line("<gray>Escolha o tipo de efeito:");
        for (EffectType t : EffectType.values()) {
            Material icon = switch (t) {
                case ITEM -> Material.NETHERITE_SWORD;
                case BLOCK -> Material.DIAMOND_BLOCK;
                case TEXT -> Material.OAK_SIGN;
                case MOB -> Material.SPAWNER;
            };
            panel.button("<white>" + t.label, "<gray>" + t.description, icon, (pl, v) -> {
                if (t == EffectType.MOB && !Menus.has(pl, "lpextras.mobs")) {
                    Msg.err(pl, "Você não tem permissão para usar mobs visuais (lpextras.mobs).");
                    return;
                }
                VisualProfile vp = m.plugin.profiles().getOrCreate(group);
                EffectSpec e = defaults(t);
                vp.effects.add(e);
                vp.enabled = true;
                changed();
                openEffect(pl, group, vp.effects.size() - 1);
            });
        }
        panel.back((pl, v) -> openEffects(pl, group));
        m.show(p, panel);
    }

    static EffectSpec defaults(EffectType t) {
        EffectSpec e = new EffectSpec();
        e.type = t;
        switch (t) {
            case ITEM -> {
                e.material = Material.DIAMOND_SWORD;
                e.movement = "SWEEP";
                e.tilt = -45;
                e.scale = 0.45;
            }
            case BLOCK -> {
                e.material = Material.DIAMOND_BLOCK;
                e.movement = "ORBITAL";
                e.scale = 0.18;
                e.spin = 90;
                e.spinAxis = "Y";
            }
            case TEXT -> {
                e.text = "★";
                e.movement = "CIRCULAR";
                e.scale = 0.9;
                e.count = 2;
            }
            case MOB -> {
                e.mob.entityType = "ALLAY";
                e.mob.behavior = MobSpec.Behavior.FLOAT;
                e.scale = 0.35;
                e.count = 1;
            }
        }
        return e;
    }

    void openEffect(Player p, String group, int idx) {
        VisualProfile vp = m.plugin.profiles().getOrCreate(group);
        if (idx < 0 || idx >= vp.effects.size()) {
            openEffects(p, group);
            return;
        }
        EffectSpec e = vp.effects.get(idx);
        // categoria Mobs: editor dedicado (catálogo + customização)
        if (e.type == EffectType.MOB) {
            if (!Menus.has(p, "lpextras.mobs")) {
                Msg.err(p, "Você não tem permissão para usar mobs visuais (lpextras.mobs).");
                return;
            }
            m.mobs.openEditor(p, group, idx);
            return;
        }
        Panel panel = Panel.of("<light_purple>Efeito #" + (idx + 1) + " <dark_gray>•</dark_gray> <white>" + e.type.label);
        panel.line("<gray>" + e.type.description);
        panel.line("<dark_gray>Distância 0 = automática (baseada na largura da tag). Dica: símbolo ❄ + movimento Fall = neve.");
        if (e.type != EffectType.TEXT) panel.line("<gray>Renderização: <white>" + e.render.id + "</white> <dark_gray>— " + e.render.label + ". Ao trocar, salve para ver só as opções do modo.");
        List<Panel.Option> types = new ArrayList<>();
        for (EffectType t : EffectType.values()) types.add(Panel.opt(t.name(), t.label));
        panel.option("type", "Tipo", types, e.type.name());
        if (e.type == EffectType.ITEM || e.type == EffectType.BLOCK) {
            panel.text("material", "Material (ex.: NETHERITE_SWORD, NETHER_STAR, CREEPER_HEAD)", e.material.name(), 64);
            if (e.material == Material.PLAYER_HEAD) panel.text("head", "Dono da cabeça (%owner% = o próprio jogador)", e.headOwner, 32);
        }
        boolean model = e.type == EffectType.ITEM || e.type == EffectType.BLOCK;
        if (model) panel.option("render", "Renderização", List.of(
                Panel.opt("2D", "2D <dark_gray>- sprite plano frontal (ícone do inventário), gira só no plano da tela"),
                Panel.opt("3D", "3D <dark_gray>- modelo com volume, de frente, todas as rotações")), e.render.id);
        if (e.type == EffectType.TEXT) panel.text("text", "Símbolo / texto", e.text, 16);
        List<Panel.Option> moves = new ArrayList<>();
        for (String id : Movements.ids()) moves.add(Panel.opt(id, id.charAt(0) + id.substring(1).toLowerCase(Locale.ROOT) + " <dark_gray>- " + Movements.describe(id)));
        panel.option("movement", "Movimento", moves, e.movement);
        panel.number("cycle", "Ciclo (segundos)", 0.2, 20, 0.1, e.cycle);
        panel.number("speed", "Velocidade (multiplicador)", 0.1, 5, 0.1, e.speed);
        panel.number("height", "Altura (relativa ao centro da tag)", -1.5, 1.5, 0.05, e.height);
        panel.number("distance", "Distância / raio (0 = automático)", 0, 3, 0.05, e.distance);
        {
            panel.number("scale", "Escala", 0.05, 2, 0.05, e.scale);
            panel.number("tilt", "Inclinação (graus)", -180, 180, 5, e.tilt);
            panel.number("spin", "Rotação contínua (graus/s)", -720, 720, 10, e.spin);
            // 2D: o sprite só gira no plano da tela — o eixo não se aplica
            if (!(model && e.render == EffectSpec.Render.D2))
                panel.option("axis", "Eixo da rotação", List.of(Panel.opt("Z", "Z (plano da tela)"), Panel.opt("Y", "Y (vertical)"), Panel.opt("X", "X")), e.spinAxis);
            panel.bool("glow", "Contorno brilhante (glow)", e.glow);
        }
        panel.number("count", "Quantidade de cópias", 1, 8, 1, e.count);
        panel.bool("sync", "Cor sincronizada com o gradiente", e.syncColor);
        panel.text("color", "Cor fixa (quando não sincronizada)", Text.hex(e.color), 16);
        panel.bool("enabled", "Ativo", e.enabled);

        panel.button("<green><b>✔ Salvar</b>", null, Material.LIME_DYE, (pl, v) -> {
            if (applyEffect(pl, e, v)) {
                changed();
                Msg.ok(pl, "Efeito salvo.");
                openEffect(pl, group, idx);
            }
        });
        if (Menus.has(p, "lpextras.preview"))
            panel.button("<aqua>✔ Salvar e pré-visualizar", null, Material.ENDER_EYE, (pl, v) -> {
                if (applyEffect(pl, e, v)) {
                    changed();
                    preview(pl, group);
                    openEffect(pl, group, idx);
                }
            });
        panel.button("<white>⎘ Duplicar", null, Material.PAPER, (pl, v) -> {
            vp.effects.add(idx + 1, e.copy());
            changed();
            openEffect(pl, group, idx + 1);
        });
        if (idx > 0) panel.button("<gray>▲ Mover para cima", null, Material.SPECTRAL_ARROW, (pl, v) -> {
            vp.effects.add(idx - 1, vp.effects.remove(idx));
            changed();
            openEffect(pl, group, idx - 1);
        });
        panel.button("<red>✖ Remover efeito", null, Material.LAVA_BUCKET, (pl, v) -> m.confirm(pl, "Remover efeito", "<gray>Remover o efeito #" + (idx + 1) + "?",
                (a, b) -> {
                    if (idx < vp.effects.size()) vp.effects.remove(idx);
                    changed();
                    openEffects(a, group);
                }, (a, b) -> openEffect(a, group, idx)));
        panel.back((pl, v) -> openEffects(pl, group));
        m.show(p, panel);
    }

    private boolean applyEffect(Player p, EffectSpec e, PanelValues v) {
        EffectType newType = EffectType.parse(v.option("type"), e.type);
        if (v.raw("material") != null) {
            Material mat = Material.matchMaterial(v.text("material"));
            if (mat == null || !mat.isItem() && newType == EffectType.ITEM) {
                Msg.err(p, "Material inválido: " + v.text("material"));
                return false;
            }
            if (newType == EffectType.BLOCK && !mat.isBlock()) {
                Msg.err(p, "Esse material não é um bloco: " + mat.name());
                return false;
            }
            e.material = mat;
        }
        boolean typeChanged = newType != e.type;
        e.type = newType;
        if (v.raw("head") != null) e.headOwner = v.text("head");
        if (v.raw("text") != null) e.text = v.text("text").isEmpty() ? "★" : v.text("text");
        if (v.raw("movement") != null) e.movement = v.option("movement").toUpperCase(Locale.ROOT);
        e.cycle = Math.max(0.1, v.number("cycle"));
        e.speed = Math.max(0.05, v.number("speed"));
        e.height = v.number("height");
        e.distance = Math.max(0, v.number("distance"));
        if (v.raw("scale") != null) e.scale = Math.max(0.05, v.number("scale"));
        if (v.raw("tilt") != null) e.tilt = v.number("tilt");
        if (v.raw("spin") != null) e.spin = v.number("spin");
        if (v.raw("axis") != null) e.spinAxis = v.option("axis");
        if (v.raw("render") != null) e.render = EffectSpec.Render.parse(v.option("render"), e.render);
        if (v.raw("glow") != null) e.glow = v.bool("glow");
        if (v.raw("count") != null) e.count = Math.max(1, Math.min(8, v.integer("count")));
        e.syncColor = v.bool("sync");
        e.color = Text.color(v.text("color"), NamedTextColor.WHITE);
        e.enabled = v.bool("enabled");
        if (typeChanged) {
            EffectSpec d = defaults(newType);
            if (newType == EffectType.BLOCK && !e.material.isBlock()) e.material = d.material;
            Msg.send(p, "<gray>Tipo alterado — reabrindo com os campos do novo tipo.");
        }
        return true;
    }

    // ============================================================ presets/cópia

    void openApplyPreset(Player p, String group) {
        Panel panel = Panel.of("<#FFB000>Aplicar preset em <white>" + Text.esc(group));
        panel.line("<gray>Gradiente e efeitos são substituídos. O texto da tag é mantido, exceto nos presets com texto próprio (a prévia mostra o resultado).");
        long now = System.currentTimeMillis();
        VisualProfile current = m.plugin.profiles().getOrCreate(group);
        String text = tagTextFor(group, current);
        for (VisualProfile pr : m.plugin.presets().all()) {
            String shown = pr.keepText || pr.tag.text == null || pr.tag.text.isBlank() ? text : pr.tag.text;
            panel.button(Text.mm("<white>" + Text.esc(pr.id) + " ").append(TagRenderer.renderInline(pr.tag, shown, now)),
                    Text.mm("<gray>" + Text.esc(pr.description)), Material.NETHER_STAR, (pl, v) -> {
                        VisualProfile vp = m.plugin.profiles().getOrCreate(group);
                        vp.applyPreset(pr);
                        changed();
                        Msg.ok(pl, "Preset " + pr.id + " aplicado.");
                        openEditor(pl, group);
                    });
        }
        panel.back((pl, v) -> openEditor(pl, group));
        m.show(p, panel);
    }

    void openCopyFrom(Player p, String group) {
        Panel panel = Panel.of("<white>Copiar visual para <white>" + Text.esc(group));
        panel.line("<gray>Escolha o grupo de origem. O texto da tag de " + Text.esc(group) + " é mantido.");
        for (Group g : m.lp().groups()) {
            VisualProfile src = m.plugin.profiles().get(g.getName());
            if (src == null || g.getName().equalsIgnoreCase(group)) continue;
            panel.button(Text.mm(m.tagPreview(g) + " <gray>" + Text.esc(g.getName())), null, Material.PAPER, (pl, v) -> {
                VisualProfile dst = m.plugin.profiles().getOrCreate(group);
                VisualProfile copy = src.copy(group);
                copy.keepText = true;
                dst.applyPreset(copy);
                changed();
                Msg.ok(pl, "Visual copiado de " + g.getName() + ".");
                openEditor(pl, group);
            });
        }
        panel.back((pl, v) -> openEditor(pl, group));
        m.show(p, panel);
    }

    void openSaveAsPreset(Player p, String group) {
        Panel panel = Panel.of("<green>Salvar como preset");
        panel.text("id", "Nome do preset (a-z, 0-9, _)", group + "_preset", 32);
        panel.text("desc", "Descrição", "Visual do grupo " + group, 128);
        panel.bool("keep", "Ao aplicar, manter o texto do grupo de destino", true);
        panel.button("<green><b>✔ Salvar</b>", null, Material.LIME_DYE, (pl, v) -> {
            String id = v.text("id").toLowerCase(Locale.ROOT);
            if (!id.matches("[a-z0-9_\\-]{1,32}")) {
                Msg.err(pl, "Nome inválido.");
                return;
            }
            VisualProfile copy = m.plugin.profiles().getOrCreate(group).copy(id);
            copy.description = v.text("desc");
            copy.keepText = v.bool("keep");
            copy.enabled = true;
            m.plugin.presets().put(copy);
            Msg.ok(pl, "Preset <white>" + id + "</white> salvo.");
            openEditor(pl, group);
        });
        panel.back((pl, v) -> openEditor(pl, group));
        m.show(p, panel);
    }
}
