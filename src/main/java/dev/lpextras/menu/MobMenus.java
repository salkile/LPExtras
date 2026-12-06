package dev.lpextras.menu;

import dev.lpextras.gui.Panel;
import dev.lpextras.gui.PanelValues;
import dev.lpextras.util.Msg;
import dev.lpextras.util.Text;
import dev.lpextras.visual.EffectSpec;
import dev.lpextras.visual.EffectType;
import dev.lpextras.visual.MobCatalog;
import dev.lpextras.visual.MobSpec;
import dev.lpextras.visual.MobVariants;
import dev.lpextras.visual.VisualProfile;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Catálogo e editor da categoria <b>Mobs do Minecraft</b>.
 *
 * <p>Percorre o catálogo dinâmico de mobs por categoria, seleciona um mob e edita sua aparência,
 * variações e comportamento — tudo em Dialogs nativos (ou menus de baú como fallback), integrado ao
 * fluxo de efeitos do Tag Studio.</p>
 */
public final class MobMenus {

    private final Menus m;

    MobMenus(Menus m) {
        this.m = m;
    }

    private void changed() {
        m.plugin.saveVisuals();
    }

    /** Catálogo de categorias + busca. Estado (categoria, busca, página) é mantido nos parâmetros e
        o painel é reconstruído e reexibido a cada alteração. */
    void openPick(Player p, String group, int idx) {
        openPick(p, group, idx, null, "", 0);
    }

    void openPick(Player p, String group, int idx, MobCatalog.Category category, String query, int page) {
        VisualProfile vp = m.plugin.profiles().getOrCreate(group);
        if (idx < 0 || idx >= vp.effects.size()) {
            m.visual.openEffects(p, group);
            return;
        }
        EffectSpec e = vp.effects.get(idx);
        MobSpec mob = e.mob;
        MobCatalog.Category cat = category != null ? category : currentCategory(mob.entityType);

        Panel panel = Panel.of("<light_purple>Mobs <dark_gray>•</dark_gray> <white>" + Text.esc(group));
        panel.line("<gray>Escolha o mob. O catálogo é dinâmico — mostra apenas as criaturas disponíveis na versão do servidor.");
        panel.line("<dark_gray>São visuais: sem IA, colisão, dano ou drops.");

        // busca (o valor atual é o inicial, para o jogador editar)
        panel.text("q", "Pesquisar (nome ou ID)", query, 40);
        // categorias
        List<Panel.Option> cats = new ArrayList<>();
        for (MobCatalog.Category c : MobCatalog.Category.values()) {
            cats.add(Panel.opt(c.name(), "<white>" + c.label + " <dark_gray>- " + c.description));
        }
        panel.option("cat", "Categoria", cats, cat.name());

        // lista paginada da categoria/busca atuais
        renderMobs(panel, group, idx, mob.entityType, cat, query, page);

        // aplica a busca/filtros atuais (lê os valores do painel e reconstrói)
        panel.button("<aqua>🔍 Pesquisar / Filtrar</aqua>", "<gray>Aplica a busca e a categoria selecionadas",
                Material.COMPASS, (pl, v) -> openPick(pl, group, idx, parseCategory(v.option("cat")), v.text("q"), 0));
        panel.button("<green><b>✔ Configurar este mob</b>", null, Material.LIME_DYE, (pl, v) -> openEditor(pl, group, idx));
        panel.back((pl, v) -> m.visual.openEffects(pl, group));
        m.show(p, panel);
    }

    /** Renderiza a lista paginada de mobs da categoria/busca atual. */
    private void renderMobs(Panel panel, String group, int idx, String currentMob, MobCatalog.Category cat, String query, int page) {
        List<MobCatalog.Entry> list = MobCatalog.search(cat, query);
        int size = m.plugin.settings().pageSize;
        int pages = Math.max(1, (list.size() + size - 1) / size);
        int cur = Math.max(0, Math.min(page, pages - 1));
        for (int i = cur * size; i < Math.min(list.size(), (cur + 1) * size); i++) {
            MobCatalog.Entry en = list.get(i);
            boolean sel = en.id().equalsIgnoreCase(currentMob);
            panel.button((sel ? "<green>✔ " : "") + "<white>" + Text.esc(en.label()),
                    "<gray>" + Text.esc(en.id()) + " <dark_gray>· " + Text.esc(en.category().label),
                    en.icon(), (pl, v) -> select(pl, group, idx, en.id()));
        }
        if (cur > 0) panel.button("<yellow>◀ Página anterior", null, Material.SPECTRAL_ARROW,
                (pl, v) -> openPick(pl, group, idx, parseCategory(v.option("cat")), v.text("q"), cur - 1));
        if (cur < pages - 1) panel.button("<yellow>Próxima página ▶", null, Material.SPECTRAL_ARROW,
                (pl, v) -> openPick(pl, group, idx, parseCategory(v.option("cat")), v.text("q"), cur + 1));
        if (pages > 1) panel.line("<dark_gray>Página " + (cur + 1) + " de " + pages + " · " + list.size() + " mobs");
        else panel.line("<dark_gray>" + list.size() + " mob(s) nesta categoria");
    }

    private MobCatalog.Category currentCategory(String entityType) {
        MobCatalog.Entry en = MobCatalog.get(entityType);
        return en != null ? en.category() : MobCatalog.Category.ANIMALS;
    }

    /** Converte o id da opção de categoria de volta para o enum (com fallback seguro). */
    private MobCatalog.Category parseCategory(String id) {
        if (id == null || id.isBlank()) return MobCatalog.Category.ANIMALS;
        try {
            return MobCatalog.Category.valueOf(id);
        } catch (IllegalArgumentException ex) {
            return MobCatalog.Category.ANIMALS;
        }
    }

    private void select(Player p, String group, int idx, String mobId) {
        VisualProfile vp = m.plugin.profiles().getOrCreate(group);
        EffectSpec e = vp.effects.get(idx);
        MobCatalog.Entry en = MobCatalog.get(mobId);
        if (en == null) {
            Msg.err(p, "Mobs não disponível nesta versão do servidor.");
            return;
        }
        e.mob.entityType = en.id();
        e.mob.resetVariants();
        e.scale = en.defaultScale();
        changed();
        Msg.ok(p, "Mobs selecionado: <white>" + Text.esc(en.label()) + "</white>.");
        openEditor(p, group, idx);
    }

    /** Editor de customização do mob selecionado. */
    void openEditor(Player p, String group, int idx) {
        VisualProfile vp = m.plugin.profiles().getOrCreate(group);
        if (idx < 0 || idx >= vp.effects.size()) {
            m.visual.openEffects(p, group);
            return;
        }
        EffectSpec e = vp.effects.get(idx);
        MobSpec mob = e.mob;
        MobCatalog.Entry en = MobCatalog.get(mob.entityType);
        if (en == null) {
            Msg.err(p, "Mobs não disponível nesta versão do servidor.");
            m.visual.openEffects(p, group);
            return;
        }

        Panel panel = Panel.of("<light_purple>Mobs <dark_gray>•</dark_gray> <white>" + Text.esc(en.label()));
        panel.line("<gray>" + Text.esc(en.id()) + " <dark_gray>· " + Text.esc(en.category().label) + " <dark_gray>· escala " + en.defaultScale());
        panel.line("<dark_gray>Alte o comportamento, posicionamento, orientação e variações suportadas por este mob.");

        // comportamento
        List<Panel.Option> beh = new ArrayList<>();
        for (MobSpec.Behavior b : MobSpec.Behavior.values()) beh.add(Panel.opt(b.name(), "<white>" + b.label + " <dark_gray>- " + b.description));
        panel.option("behavior", "Comportamento", beh, mob.behavior.name());

        // orientação
        List<Panel.Option> ori = new ArrayList<>();
        for (MobSpec.Orientation o : MobSpec.Orientation.values()) ori.add(Panel.opt(o.name(), "<white>" + o.label + " <dark_gray>- " + o.description));
        panel.option("orientation", "Orientação", ori, mob.orientation.name());

        // visibilidade
        List<Panel.Option> vis = new ArrayList<>();
        for (MobSpec.Visibility v : MobSpec.Visibility.values()) vis.add(Panel.opt(v.name(), "<white>" + v.label + " <dark_gray>- " + v.description));
        panel.option("visibility", "Visibilidade", vis, mob.visibility.name());

        // posicionamento
        panel.number("ox", "Deslocamento horizontal (blocos)", -3, 3, 0.1, mob.offsetX);
        panel.number("oz", "Distância frontal (blocos)", -3, 3, 0.1, mob.offsetZ);
        panel.number("height", "Altura relativa à tag", -2, 2, 0.1, e.height);
        panel.number("scale", "Escala", 0.0625, 2, 0.05, e.scale);

        // animação
        panel.bool("anim", "Animação ativada", mob.animationEnabled);
        // animação própria (se o mob suporta opções)
        MobVariants.Choice animDef = new MobVariants.Choice("DEFAULT", "Padrão");
        List<MobVariants.Choice> anims = MobVariants.nativeAnimations(en.type());
        if (anims.isEmpty()) {
            panel.line("<dark_gray>Animação: este mob usa apenas a animação natural (controlada pelo interruptor acima).");
        } else {
            List<Panel.Option> ao = new ArrayList<>();
            for (MobVariants.Choice c : anims) ao.add(Panel.opt(c.id(), "<white>" + c.label()));
            panel.option("animsel", "Animação própria", ao, sanitizeAnim(mob.nativeAnimation, anims));
        }

        // bebê
        if (MobVariants.supportsBaby(en.type())) {
            panel.bool("baby", "Bebê", mob.baby);
        }

        // variante principal
        MobVariants.Axis pv = MobVariants.primaryVariant(en.type());
        if (pv != null) panel.option("variant", pv.label(), opts(pv), sanitizeOpt(mob.variant, pv));
        // variante secundária
        MobVariants.Axis sv = MobVariants.secondaryVariant(en.type());
        if (sv != null) panel.option("subvariant", sv.label(), opts(sv), sanitizeOpt(mob.subVariant, sv));
        // cor primária
        MobVariants.Axis pc = MobVariants.primaryColor(en.type());
        if (pc != null) panel.option("color", pc.label(), opts(pc), sanitizeOpt(mob.dyeColor, pc));
        // cor secundária
        MobVariants.Axis sc = MobVariants.secondaryColor(en.type());
        if (sc != null) panel.option("secondcolor", sc.label(), opts(sc), sanitizeOpt(mob.secondColor, sc));

        panel.bool("glow", "Contorno brilhante (glow)", e.glow);
        panel.bool("enabled", "Ativo", e.enabled);

        panel.button("<green><b>✔ Salvar</b>", null, Material.LIME_DYE, (pl, v) -> {
            if (applyMob(pl, e, v, anims)) {
                changed();
                Msg.ok(pl, "Mobs configurado.");
                openEditor(pl, group, idx);
            }
        });
        if (Menus.has(p, "lpextras.preview"))
            panel.button("<aqua>✔ Salvar e pré-visualizar", null, Material.ENDER_EYE, (pl, v) -> {
                if (applyMob(pl, e, v, anims)) {
                    changed();
                    m.plugin.engine().preview(pl, vp, vp.tag.text);
                    openEditor(pl, group, idx);
                }
            });
        panel.button("<yellow>↻ Selecionar outro mob", null, Material.PAPER, (pl, v) -> openPick(pl, group, idx));
        panel.button("<red>✖ Remover efeito", null, Material.LAVA_BUCKET, (pl, v) -> m.confirm(pl, "Remover mob",
                "<gray>Remover este efeito de mob?</gray>",
                (a, b) -> {
                    if (idx < vp.effects.size()) vp.effects.remove(idx);
                    changed();
                    m.visual.openEffects(a, group);
                }, (a, b) -> openEditor(a, group, idx)));
        panel.back((pl, v) -> m.visual.openEffects(pl, group));
        m.show(p, panel);
    }

    private boolean applyMob(Player p, EffectSpec e, PanelValues v, List<MobVariants.Choice> anims) {
        MobSpec mob = e.mob;
        mob.behavior = MobSpec.Behavior.parse(v.option("behavior"), mob.behavior);
        mob.orientation = MobSpec.Orientation.parse(v.option("orientation"), mob.orientation);
        mob.visibility = MobSpec.Visibility.parse(v.option("visibility"), mob.visibility);
        mob.offsetX = v.number("ox");
        mob.offsetZ = v.number("oz");
        e.height = v.number("height");
        e.scale = Math.max(0.0625, v.number("scale"));
        mob.animationEnabled = v.bool("anim");
        if (anims.isEmpty()) {
            mob.nativeAnimation = "DEFAULT";
        } else if (v.raw("animsel") != null) {
            mob.nativeAnimation = v.option("animsel");
        }
        if (v.raw("baby") != null) mob.baby = v.bool("baby");
        if (v.raw("variant") != null) mob.variant = v.option("variant");
        if (v.raw("subvariant") != null) mob.subVariant = v.option("subvariant");
        if (v.raw("color") != null) mob.dyeColor = v.option("color");
        if (v.raw("secondcolor") != null) mob.secondColor = v.option("secondcolor");
        e.glow = v.bool("glow");
        e.enabled = v.bool("enabled");
        e.count = 1;
        return true;
    }

    private List<Panel.Option> opts(MobVariants.Axis axis) {
        List<Panel.Option> out = new ArrayList<>();
        for (MobVariants.Choice c : axis.choices()) out.add(Panel.opt(c.id(), "<white>" + c.label()));
        return out;
    }

    private String sanitizeOpt(String val, MobVariants.Axis axis) {
        if (val == null || val.isBlank()) return axis.choices().get(0).id();
        for (MobVariants.Choice c : axis.choices()) if (c.id().equalsIgnoreCase(val)) return c.id();
        return axis.choices().get(0).id();
    }

    private String sanitizeAnim(String val, List<MobVariants.Choice> anims) {
        if (val == null || val.isBlank()) return anims.get(0).id();
        for (MobVariants.Choice c : anims) if (c.id().equalsIgnoreCase(val)) return c.id();
        return anims.get(0).id();
    }
}
