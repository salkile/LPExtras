package dev.lpextras.menu;

import dev.lpextras.gui.Panel;
import dev.lpextras.gui.PanelValues;
import dev.lpextras.util.Msg;
import dev.lpextras.util.Text;
import dev.lpextras.visual.GradientMode;
import dev.lpextras.visual.TagRenderer;
import dev.lpextras.visual.TagStyle;
import dev.lpextras.visual.VisualProfile;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Gradient Studio — monta o gradiente de um grupo escolhendo corantes (Dialog nativo do Paper).
 *
 * <p>Cada botão de cor é um corante: o sprite do corante é o visual principal do botão (1.21.9+). As cores
 * entram na ordem em que são clicadas — a ordem nunca é alterada automaticamente — e podem ser
 * reordenadas, removidas, limpas ou restauradas. HEX é opcional e pode ser misturado com os corantes.
 * Ao confirmar, a sequência vira a lista de cores da tag do grupo e passa pelo MESMO motor de
 * gradientes (tag acima da cabeça, chat, TAB, placeholders e efeitos sincronizados).</p>
 */
public final class GradientStudio {

    /** Os 16 corantes, na ordem do inventário criativo, com a cor de texto oficial de cada um. */
    public enum Dye {
        WHITE(Material.WHITE_DYE, "Branco", 0xFFFFFF),
        LIGHT_GRAY(Material.LIGHT_GRAY_DYE, "Cinza-claro", 0xD3D3D3),
        GRAY(Material.GRAY_DYE, "Cinza", 0x808080),
        BLACK(Material.BLACK_DYE, "Preto", 0x000000),
        BROWN(Material.BROWN_DYE, "Marrom", 0x8B4513),
        RED(Material.RED_DYE, "Vermelho", 0xFF0000),
        ORANGE(Material.ORANGE_DYE, "Laranja", 0xFF681F),
        YELLOW(Material.YELLOW_DYE, "Amarelo", 0xFFFF00),
        LIME(Material.LIME_DYE, "Verde-limão", 0xBFFF00),
        GREEN(Material.GREEN_DYE, "Verde", 0x00FF00),
        CYAN(Material.CYAN_DYE, "Ciano", 0x00FFFF),
        LIGHT_BLUE(Material.LIGHT_BLUE_DYE, "Azul-claro", 0x9AC0CD),
        BLUE(Material.BLUE_DYE, "Azul", 0x0000FF),
        PURPLE(Material.PURPLE_DYE, "Roxo", 0xA020F0),
        MAGENTA(Material.MAGENTA_DYE, "Magenta", 0xFF00FF),
        PINK(Material.PINK_DYE, "Rosa", 0xFF69B4);

        public final Material material;
        public final String label;
        public final TextColor color;

        Dye(Material material, String label, int rgb) {
            this.material = material;
            this.label = label;
            this.color = TextColor.color(rgb);
        }

        static Dye of(TextColor c) {
            for (Dye d : values()) if (d.color.equals(c)) return d;
            return null;
        }
    }

    public static final int MAX_COLORS = 16;

    /** Rascunho de um administrador (nada é salvo até confirmar). */
    public static final class Draft {
        final String group;
        final List<TextColor> colors = new ArrayList<>();
        final List<TextColor> original;
        String preview;

        Draft(String group, List<TextColor> original, String preview) {
            this.group = group;
            this.original = List.copyOf(original);
            this.colors.addAll(original);
            this.preview = preview;
        }

        public List<TextColor> colors() {
            return Collections.unmodifiableList(colors);
        }
    }

    private final Menus m;
    private final VisualMenus visual;
    private final Map<UUID, Draft> drafts = new ConcurrentHashMap<>();

    GradientStudio(Menus m, VisualMenus visual) {
        this.m = m;
        this.visual = visual;
    }

    public Draft draft(Player p) {
        return drafts.get(p.getUniqueId());
    }

    /** Novo rascunho com as cores salvas do grupo (não registrado para nenhum jogador). */
    public Draft newDraft(String group) {
        VisualProfile vp = m.plugin.profiles().getOrCreate(group);
        String text = visual.tagTextFor(group, vp);
        return new Draft(group, vp.tag.colors, TagRenderer.flat(text).isBlank() ? "EgoCraft" : TagRenderer.flat(text));
    }

    /** Abre o estúdio para o grupo (começa com as cores atuais da tag). */
    public void open(Player p, String group) {
        if (!m.require(p, "lpextras.visual")) return;
        VisualProfile vp = m.plugin.profiles().getOrCreate(group);
        Draft d = drafts.get(p.getUniqueId());
        if (d == null || !d.group.equalsIgnoreCase(group)) {
            String text = visual.tagTextFor(group, vp);
            d = new Draft(group, vp.tag.colors, TagRenderer.flat(text).isBlank() ? "EgoCraft" : TagRenderer.flat(text));
            drafts.put(p.getUniqueId(), d);
        }
        show(p, d);
    }

    // ============================================================ operações (também usadas pelo autoteste)

    public static boolean add(Draft d, TextColor c) {
        if (d.colors.size() >= MAX_COLORS) return false;
        d.colors.add(c);
        return true;
    }

    public static void remove(Draft d, int i) {
        if (i >= 0 && i < d.colors.size()) d.colors.remove(i);
    }

    public static void move(Draft d, int i, int delta) {
        int j = i + delta;
        if (i < 0 || i >= d.colors.size() || j < 0 || j >= d.colors.size()) return;
        Collections.swap(d.colors, i, j);
    }

    public static void clear(Draft d) {
        d.colors.clear();
    }

    public static void reset(Draft d) {
        d.colors.clear();
        d.colors.addAll(d.original);
    }

    /** Adiciona cores HEX (separadas por vírgula/espaço) no fim da sequência, na ordem digitada. */
    public static int addHex(Draft d, String csv) {
        int n = 0;
        if (csv == null) return 0;
        for (String part : csv.split("[,;\\s]+")) {
            if (part.isBlank()) continue;
            TextColor c = Text.color(part.trim(), null);
            if (c == null) continue;
            if (!add(d, c)) break;
            n++;
        }
        return n;
    }

    /** Estilo de prévia: o estilo atual do grupo com as cores do rascunho. */
    static TagStyle previewStyle(TagStyle base, List<TextColor> colors) {
        TagStyle s = base.copy();
        s.colors = colors.isEmpty() ? List.of(TextColor.color(0xFFFFFF)) : new ArrayList<>(colors);
        if (colors.size() == 1 && s.mode != GradientMode.STATIC) s.mode = GradientMode.STATIC;
        return s;
    }

    /** Grava a sequência na tag do grupo (a mesma lista de cores usada por todo o motor). */
    public boolean apply(Draft d) {
        if (d.colors.isEmpty()) return false;
        VisualProfile vp = m.plugin.profiles().getOrCreate(d.group);
        vp.tag.colors = new ArrayList<>(d.colors);
        vp.enabled = true;
        m.plugin.saveVisuals();
        return true;
    }

    // ============================================================ tela

    private void show(Player p, Draft d) {
        VisualProfile vp = m.plugin.profiles().getOrCreate(d.group);
        TagStyle style = previewStyle(vp.tag, d.colors);
        long now = System.currentTimeMillis();
        Panel panel = Panel.of("<gradient:#FF5555:#FFAA00:#55FF55:#55FFFF:#5555FF:#FF55FF><b>Gradient Studio</b></gradient> <dark_gray>•</dark_gray> <white>" + Text.esc(d.group));
        panel.columns = 4;
        panel.line("<gray>Clique nos corantes na ordem desejada. A ordem é exatamente a dos cliques.");
        // prévia: 3 quadros do ciclo (a animação real aparece em \"Prévia no mundo\")
        Component prev = Text.mm("<gray>Prévia: ");
        if (d.colors.isEmpty()) prev = prev.append(Text.mm("<dark_gray>(escolha ao menos uma cor)"));
        else {
            prev = prev.append(TagRenderer.renderInline(style, d.preview, 0, false));
            if (style.mode != GradientMode.STATIC) {
                long period = (long) (style.cycle * 1000);
                prev = prev.append(Text.mm("  <dark_gray>→</dark_gray>  ")).append(TagRenderer.renderInline(style, d.preview, period / 3, false))
                        .append(Text.mm("  <dark_gray>→</dark_gray>  ")).append(TagRenderer.renderInline(style, d.preview, 2 * period / 3, false));
            }
        }
        panel.line(prev);
        panel.line(Text.mm("<gray>Sequência (" + d.colors.size() + "/" + MAX_COLORS + "): ").append(sequence(d.colors)));
        panel.line("<dark_gray>Tipo de gradiente atual: " + vp.tag.mode.label + " (altere em Texto e gradiente).");
        panel.text("preview", "Texto da prévia", d.preview, 48);
        panel.text("hex", "HEX opcional (ex.: #FF8800, #00CCFF) — adicionado ao fim ao clicar em \"+ HEX\"", "", 256);

        // corantes (visual principal: o sprite do corante)
        panel.buttonWidth = 90;
        for (Dye dye : Dye.values()) {
            panel.buttons.add(new Panel.Button(dyeLabel(dye), Text.mm("<gray>Adicionar <white>" + dye.label + "</white> <dark_gray>(" + Text.hex(dye.color) + ")</dark_gray> ao fim da sequência"),
                    dye.material, (pl, v) -> {
                        readPreview(d, v);
                        if (!add(d, dye.color)) Msg.err(pl, "Máximo de " + MAX_COLORS + " cores.");
                        show(pl, d);
                    }, 90));
        }

        // sequência editável: cada posição com ▲ ▼ ✖
        for (int i = 0; i < d.colors.size(); i++) {
            final int idx = i;
            TextColor c = d.colors.get(i);
            Dye dye = Dye.of(c);
            Component label = Text.mm("<white>" + (i + 1) + ". ").append(dye != null ? dyeLabel(dye) : Component.text("■ " + Text.hex(c), c));
            panel.buttons.add(new Panel.Button(label, Text.mm("<gray>Posição " + (i + 1) + " da sequência"), dye != null ? dye.material : Material.PAPER, (pl, v) -> {
                readPreview(d, v);
                show(pl, d);
            }, 120));
            panel.buttons.add(new Panel.Button(Text.mm(idx > 0 ? "<white>▲" : "<dark_gray>▲"), Text.mm("<gray>Mover para cima"), Material.SPECTRAL_ARROW, (pl, v) -> {
                readPreview(d, v);
                move(d, idx, -1);
                show(pl, d);
            }, 40));
            panel.buttons.add(new Panel.Button(Text.mm(idx < d.colors.size() - 1 ? "<white>▼" : "<dark_gray>▼"), Text.mm("<gray>Mover para baixo"), Material.ARROW, (pl, v) -> {
                readPreview(d, v);
                move(d, idx, 1);
                show(pl, d);
            }, 40));
            panel.buttons.add(new Panel.Button(Text.mm("<red>✖"), Text.mm("<gray>Remover esta cor"), Material.BARRIER, (pl, v) -> {
                readPreview(d, v);
                remove(d, idx);
                show(pl, d);
            }, 40));
        }

        panel.buttonWidth = 90;
        panel.button("<aqua>+ HEX", "<gray>Adiciona as cores HEX digitadas acima", Material.NAME_TAG, (pl, v) -> {
            readPreview(d, v);
            int n = addHex(d, v.text("hex"));
            if (n == 0) Msg.err(pl, "Nenhuma cor HEX válida. Use #RRGGBB.");
            show(pl, d);
        });
        panel.button("<yellow>⟲ Limpar", "<gray>Remove todas as cores", Material.BUCKET, (pl, v) -> {
            readPreview(d, v);
            clear(d);
            show(pl, d);
        });
        panel.button("<gold>↺ Restaurar", "<gray>Volta para as cores salvas do grupo", Material.CLOCK, (pl, v) -> {
            readPreview(d, v);
            reset(d);
            show(pl, d);
        });
        if (Menus.has(p, "lpextras.preview"))
            panel.button("<aqua>◉ Prévia no mundo", "<gray>Mostra a tag animada com estas cores na sua frente (não salva)", Material.ENDER_EYE, (pl, v) -> {
                readPreview(d, v);
                if (d.colors.isEmpty()) {
                    Msg.err(pl, "Escolha ao menos uma cor.");
                } else {
                    VisualProfile tmp = vp.copy(d.group);
                    tmp.tag = previewStyle(vp.tag, d.colors);
                    m.plugin.engine().preview(pl, tmp, visual.tagTextFor(d.group, vp));
                }
                show(pl, d);
            });
        panel.button("<green><b>✔ Aplicar</b>", "<gray>Salva a sequência como as cores da tag do grupo", Material.LIME_DYE, (pl, v) -> {
            readPreview(d, v);
            if (d.colors.isEmpty()) {
                Msg.err(pl, "Escolha ao menos uma cor antes de aplicar.");
                show(pl, d);
                return;
            }
            m.confirm(pl, "Aplicar gradiente", "<gray>Aplicar ao grupo <white>" + Text.esc(d.group) + "</white>: " + Text.MM.serialize(sequence(d.colors)) + " ?",
                    (a, b) -> {
                        apply(d);
                        drafts.remove(a.getUniqueId());
                        Msg.ok(a, "Gradiente aplicado a " + d.group + " (" + d.colors.size() + " cores).");
                        visual.openTag(a, d.group);
                    }, (a, b) -> show(a, d));
        });
        panel.button("<red>✖ Cancelar", "<gray>Descarta as alterações", Material.RED_DYE, (pl, v) -> {
            drafts.remove(pl.getUniqueId());
            Msg.send(pl, "<gray>Gradient Studio cancelado — nada foi alterado.");
            visual.openTag(pl, d.group);
        });
        panel.back((pl, v) -> {
            readPreview(d, v);
            visual.openTag(pl, d.group);
        });
        m.show(p, panel);
    }

    private static void readPreview(Draft d, PanelValues v) {
        if (v == null || v.raw("preview") == null) return;
        String t = v.text("preview");
        if (t != null && !t.isBlank()) d.preview = t.length() > 48 ? t.substring(0, 48) : t;
    }

    /** Rótulo de um corante: sprite do corante (1.21.9+) + nome na cor. */
    static Component dyeLabel(Dye dye) {
        Component icon = DyeIcons.supported() ? DyeIcons.sprite(dye.material) : null;
        Component name = Component.text((icon == null ? "■ " : " ") + dye.label, readableOn(dye.color));
        return icon == null ? name : Component.text().append(icon).append(name).build();
    }

    /** Preto/cinza escuro ilegíveis no fundo do botão: o nome usa uma versão mais clara (a cor em si não muda). */
    private static TextColor readableOn(TextColor c) {
        return Text.readable(c);
    }

    static Component sequence(List<TextColor> colors) {
        if (colors.isEmpty()) return Text.mm("<dark_gray>vazia");
        var b = Component.text();
        for (int i = 0; i < colors.size(); i++) {
            if (i > 0) b.append(Text.mm("<dark_gray>→"));
            b.append(Component.text("■", colors.get(i)));
        }
        return b.build();
    }
}
