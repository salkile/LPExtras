package dev.lpextras.menu;

import dev.lpextras.LPExtrasPlugin;
import dev.lpextras.Settings;
import dev.lpextras.gui.Panel;
import dev.lpextras.gui.PanelService;
import dev.lpextras.lp.LPService;
import dev.lpextras.util.Msg;
import dev.lpextras.util.Sched;
import dev.lpextras.util.Text;
import dev.lpextras.visual.EffectSpec;
import dev.lpextras.visual.TagRenderer;
import dev.lpextras.visual.VisualProfile;
import net.luckperms.api.model.group.Group;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;

/** Navegação dos painéis do /elp. */
public final class Menus {

    final LPExtrasPlugin plugin;
    public final GroupMenus groups;
    public final VisualMenus visual;
    public final PlayerMenus players;
    public final InspectorMenus inspector;
    public final MobMenus mobs;

    public Menus(LPExtrasPlugin plugin) {
        this.plugin = plugin;
        this.groups = new GroupMenus(this);
        this.visual = new VisualMenus(this);
        this.players = new PlayerMenus(this);
        this.inspector = new InspectorMenus(this);
        this.mobs = new MobMenus(this);
    }

    // ============================================================ helpers

    LPService lp() {
        return plugin.lp();
    }

    PanelService panels() {
        return plugin.panels();
    }

    void show(Player p, Panel panel) {
        panels().open(p, panel);
    }

    static boolean has(Player p, String perm) {
        return p.hasPermission("lpextras.admin") || p.hasPermission(perm);
    }

    boolean require(Player p, String perm) {
        if (has(p, perm)) return true;
        Msg.err(p, "Você não tem permissão para isso (" + perm + ").");
        return false;
    }

    <T> void await(Player p, CompletableFuture<T> future, Consumer<T> ok) {
        Sched.then(future, ok, ex -> Msg.err(p, "Erro: " + rootMessage(ex)));
    }

    static String rootMessage(Throwable t) {
        while (t.getCause() != null) t = t.getCause();
        return t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
    }

    <T> void paginate(Panel panel, List<T> items, int page, Function<T, Panel.Button> fn, IntConsumer go) {
        int size = plugin.settings().pageSize;
        int pages = Math.max(1, (items.size() + size - 1) / size);
        int pg = Math.max(0, Math.min(page, pages - 1));
        for (int i = pg * size; i < Math.min(items.size(), (pg + 1) * size); i++) panel.buttons.add(fn.apply(items.get(i)));
        if (pg > 0) panel.button("<yellow>◀ Página anterior", null, Material.SPECTRAL_ARROW, (pl, v) -> go.accept(pg - 1));
        if (pg < pages - 1) panel.button("<yellow>Próxima página ▶", null, Material.SPECTRAL_ARROW, (pl, v) -> go.accept(pg + 1));
        if (pages > 1) panel.line("<dark_gray>Página " + (pg + 1) + " de " + pages + " · " + items.size() + " itens");
    }

    void confirm(Player p, String title, String message, Panel.Action yes, Panel.Action no) {
        Panel panel = Panel.of("<red>" + title);
        panel.line(message);
        panel.button("<red><b>✔ Confirmar</b>", "<gray>Esta ação não pode ser desfeita", Material.RED_CONCRETE, yes);
        panel.button("<gray>✖ Cancelar", null, Material.LIME_CONCRETE, no);
        show(p, panel);
    }

    void notice(Player p, String title, List<String> lines, Panel.Action back) {
        Panel panel = Panel.of(title);
        int max = 80;
        for (int i = 0; i < Math.min(lines.size(), max); i++) panel.line(lines.get(i));
        if (lines.size() > max) panel.line("<gray>… e mais " + (lines.size() - max) + " linhas");
        if (lines.isEmpty()) panel.line("<gray>Nada encontrado.");
        panel.back(back);
        show(p, panel);
    }

    /** Linha de pré-visualização (MiniMessage-safe) da tag de um grupo. */
    String tagPreview(Group g) {
        VisualProfile vp = plugin.profiles().get(g.getName());
        if (vp != null && vp.enabled) {
            String text = vp.tag.text == null || vp.tag.text.isBlank() ? fallbackTagText(g) : vp.tag.text;
            return Text.MM.serialize(TagRenderer.renderInline(vp.tag, text, System.currentTimeMillis()));
        }
        String prefix = lp().prefixOf(g);
        if (prefix != null && !prefix.isBlank()) return Text.MM.serialize(Text.lp(prefix));
        return "<gray>" + Text.esc(LPService.displayName(g));
    }

    String fallbackTagText(Group g) {
        String prefix = lp().prefixOf(g);
        String s = prefix == null ? "" : Text.stripLp(prefix);
        return s.isBlank() ? g.getName().toUpperCase(java.util.Locale.ROOT) : s;
    }

    List<Panel.Option> groupOptions(boolean includeNone, String... exclude) {
        List<Panel.Option> list = new ArrayList<>();
        if (includeNone) list.add(Panel.opt("", "<gray>(nenhum)"));
        outer:
        for (Group g : lp().groups()) {
            for (String ex : exclude) if (g.getName().equalsIgnoreCase(ex)) continue outer;
            list.add(Panel.opt(g.getName(), "<white>" + Text.esc(g.getName()) + " <dark_gray>(" + g.getWeight().orElse(0) + ")"));
        }
        return list;
    }

    // ========================================================= menu principal

    public void openMain(Player p) {
        if (!require(p, "lpextras.use")) return;
        Panel panel = Panel.of("<gradient:#7F5AF0:#2CB67D><b>LPExtras</b></gradient> <dark_gray>•</dark_gray> <white>Administração");
        panel.line("<gray>Extensão visual e administrativa do <white>LuckPerms</white>.");
        panel.line("<gray>Grupos: <white>" + lp().groups().size() + "</white>  ·  Online: <white>" + Bukkit.getOnlinePlayers().size()
                + "</white>  ·  Animações ativas: <white>" + plugin.engine().rigCount() + "</white>");
        panel.line("<dark_gray>Interface: " + (panels().usesDialogs(p) ? "Dialog nativo" : "Menu de baú") + " · v" + plugin.getPluginMeta().getVersion());
        if (has(p, "lpextras.groups"))
            panel.button("<gold><b>Grupos</b>", "<gray>Criar, editar e gerenciar grupos", Material.WRITABLE_BOOK, (pl, v) -> groups.openList(pl, 0));
        if (has(p, "lpextras.visual"))
            panel.button("<light_purple><b>Visual</b>", "<gray>Tags, gradientes e animações", Material.NETHERITE_SWORD, (pl, v) -> visual.openGroupList(pl, 0));
        if (has(p, "lpextras.permissions"))
            panel.button("<aqua><b>Permissões</b>", "<gray>Rastreador, conflitos e permissões negadas", Material.TRIPWIRE_HOOK, (pl, v) -> inspector.open(pl));
        if (has(p, "lpextras.players"))
            panel.button("<green><b>Jogadores</b>", "<gray>Grupos, dados e permissões individuais", Material.PLAYER_HEAD, (pl, v) -> players.openSearch(pl, 0));
        if (has(p, "lpextras.inheritance"))
            panel.button("<yellow><b>Heranças</b>", "<gray>Organizar a hierarquia dos grupos", Material.LEAD, (pl, v) -> groups.openInheritanceOverview(pl));
        if (has(p, "lpextras.presets"))
            panel.button("<#FFB000><b>Presets</b>", "<gray>Modelos de tags e animações", Material.NETHER_STAR, (pl, v) -> openPresets(pl, 0));
        if (has(p, "lpextras.settings"))
            panel.button("<gray><b>Configurações</b>", "<gray>Motor visual, desempenho e integração", Material.COMPARATOR, (pl, v) -> openSettings(pl));
        if (panels().dialogsSupported()) {
            boolean dlg = panels().usesDialogs(p);
            panel.button("<dark_gray>Interface: <white>" + (dlg ? "Dialog" : "Baú"), "<gray>Alternar entre Dialog nativo e menu de baú (só para você)",
                    dlg ? Material.CHEST : Material.PAPER, (pl, v) -> {
                        panels().setPreference(pl, dlg ? PanelService.Pref.CHEST : PanelService.Pref.DIALOG);
                        openMain(pl);
                    });
        }
        panel.close();
        show(p, panel);
    }

    // ================================================================ presets

    public void openPresets(Player p, int page) {
        if (!require(p, "lpextras.presets")) return;
        Panel panel = Panel.of("<#FFB000><b>Presets</b> <dark_gray>•</dark_gray> <white>Modelos");
        panel.line("<gray>Modelos de tags e animações. Aplique em grupos, pré-visualize, exporte ou importe.");
        panel.line("<dark_gray>Importar: coloque arquivos .yml em plugins/LPExtras/presets/import/");
        List<VisualProfile> all = plugin.presets().all();
        long now = System.currentTimeMillis();
        paginate(panel, all, page, pr -> new Panel.Button(
                Text.mm("<white>" + Text.esc(pr.id) + " ").append(TagRenderer.renderInline(pr.tag, pr.tag.text.isBlank() ? pr.id.toUpperCase() : pr.tag.text, now)),
                Text.mm("<gray>" + Text.esc(pr.description) + "\n<dark_gray>" + pr.tag.mode.label + " · " + pr.effects.size() + " efeito(s)"),
                Material.NETHER_STAR, (pl, v) -> openPreset(pl, pr.id), 150), pg -> openPresets(p, pg));
        panel.button("<aqua>⇩ Importar presets", "<gray>Lista os arquivos de presets/import/", Material.HOPPER, (pl, v) -> openImport(pl));
        panel.back((pl, v) -> openMain(pl));
        show(p, panel);
    }

    void openPreset(Player p, String id) {
        VisualProfile pr = plugin.presets().get(id);
        if (pr == null) {
            Msg.err(p, "Preset não encontrado.");
            return;
        }
        Panel panel = Panel.of("<#FFB000>Preset <white>" + Text.esc(pr.id));
        panel.line("<gray>" + Text.esc(pr.description));
        panel.line("<gray>Gradiente: <white>" + pr.tag.mode.label + "</white> " + Text.swatches(pr.tag.colors) + " <gray>ciclo " + pr.tag.cycle + "s");
        for (EffectSpec e : pr.effects) panel.line("<dark_gray>• <gray>" + Text.esc(e.summary()));
        panel.line(Text.mm("<gray>Exemplo: ").append(TagRenderer.renderInline(pr.tag, pr.tag.text.isBlank() ? "EXEMPLO" : pr.tag.text, System.currentTimeMillis())));
        panel.option("group", "Grupo de destino", groupOptions(false), "");
        String applyTip = pr.keepText || pr.tag.text.isBlank() ? "<gray>Substitui gradiente e efeitos (mantém o texto da tag)"
                : "<gray>Substitui gradiente, efeitos e o texto da tag (" + Text.esc(pr.tag.text) + ")";
        panel.button("<green>✔ Aplicar ao grupo", applyTip, Material.LIME_DYE, (pl, v) -> {
            String g = v.option("group");
            if (lp().group(g) == null) {
                Msg.err(pl, "Grupo inválido.");
                return;
            }
            VisualProfile vp = plugin.profiles().getOrCreate(g);
            vp.applyPreset(pr);
            plugin.saveVisuals();
            Msg.ok(pl, "Preset <white>" + pr.id + "</white> aplicado ao grupo <white>" + g + "</white>.");
            visual.openEditor(pl, g);
        });
        if (has(p, "lpextras.preview")) panel.button("<aqua>◉ Pré-visualizar", null, Material.ENDER_EYE, (pl, v) -> {
            plugin.engine().preview(pl, pr, pr.tag.text.isBlank() ? "PREVIEW" : pr.tag.text);
            openPreset(pl, id);
        });
        panel.button("<yellow>⇪ Exportar", "<gray>Salva em presets/export/" + pr.id + ".yml", Material.PAPER, (pl, v) -> {
            try {
                File f = plugin.presets().export(pr.id);
                Msg.ok(pl, "Exportado para <white>" + f.getPath());
            } catch (Exception ex) {
                Msg.err(pl, "Falha ao exportar: " + ex.getMessage());
            }
            openPreset(pl, id);
        });
        panel.button("<red>✖ Excluir preset", null, Material.LAVA_BUCKET, (pl, v) -> confirm(pl, "Excluir preset", "<gray>Excluir o preset <white>" + Text.esc(pr.id) + "</white>?",
                (a, b) -> {
                    plugin.presets().remove(pr.id);
                    Msg.ok(a, "Preset excluído.");
                    openPresets(a, 0);
                }, (a, b) -> openPreset(a, id)));
        panel.back((pl, v) -> openPresets(pl, 0));
        show(p, panel);
    }

    void openImport(Player p) {
        Panel panel = Panel.of("<aqua>Importar presets");
        List<File> files = plugin.presets().importable();
        panel.line("<gray>Pasta: <white>" + Text.esc(plugin.presets().importDir().getPath()));
        if (files.isEmpty()) panel.line("<gray>Nenhum arquivo .yml encontrado.");
        for (File f : files) {
            panel.button("<white>" + Text.esc(f.getName()), "<gray>Clique para importar", Material.PAPER, (pl, v) -> {
                List<String> ids = plugin.presets().importFile(f);
                if (ids.isEmpty()) Msg.err(pl, "Nenhum preset válido em " + f.getName());
                else Msg.ok(pl, "Importados: <white>" + String.join(", ", ids));
                openPresets(pl, 0);
            });
        }
        panel.back((pl, v) -> openPresets(pl, 0));
        show(p, panel);
    }

    // ========================================================== configurações

    public void openSettings(Player p) {
        if (!require(p, "lpextras.settings")) return;
        Settings s = plugin.settings();
        Panel panel = Panel.of("<gray><b>Configurações</b> <dark_gray>•</dark_gray> <white>Motor visual");
        panel.line("<gray>Alterações são salvas no config.yml e aplicadas imediatamente.");
        panel.line("<dark_gray>Dialogs nativos: " + (panels().dialogsSupported() ? "<green>disponíveis" : "<red>indisponíveis (menus de baú)")
                + "<dark_gray> · Plugin TAB: " + (Bukkit.getPluginManager().getPlugin("TAB") != null ? "<yellow>detectado" : "<gray>não"));
        panel.option("interface", "Interface", List.of(
                Panel.opt("AUTO", "Automática"), Panel.opt("DIALOG", "Dialog nativo"), Panel.opt("CHEST", "Menu de baú")), s.interfaceMode.name());
        panel.bool("visual", "Motor visual ativo", s.visualEnabled);
        panel.option("nametag", "Modo da tag", List.of(
                Panel.opt("ABOVE", "Acima do nome (compatível)"), Panel.opt("REPLACE", "Substituir o nome"), Panel.opt("OFF", "Sem tag (só efeitos)")), s.nametagMode.name());
        panel.option("selection", "Seleção do perfil", List.of(
                Panel.opt("HIGHEST_WEIGHT", "Grupo de maior peso"), Panel.opt("PRIMARY", "Grupo primário")), s.groupSelection.name());
        panel.bool("showown", "Jogador vê a própria tag", s.showOwn);
        panel.bool("sneak", "Esconder ao agachar", s.hideWhenSneaking);
        panel.number("distance", "Distância de visualização (blocos)", 8, 128, 4, s.viewDistance);
        panel.number("transform", "Intervalo de animação (ticks)", 1, 10, 1, s.transformInterval);
        panel.number("text", "Intervalo do texto/gradiente (ticks)", 1, 20, 1, s.textInterval);
        panel.number("maxent", "Máx. entidades por jogador", 1, 32, 1, s.maxEntities);
        panel.bool("chat", "Formatar chat com a tag", s.chatEnabled);
        panel.bool("tablist", "Tag animada na lista TAB", s.tablistEnabled);
        panel.number("tabfps", "Quadros por ciclo na lista TAB", 4, 40, 1, s.tablistFramesPerCycle);
        panel.bool("debug", "Modo debug", s.debug);
        panel.button("<green><b>✔ Salvar</b>", null, Material.LIME_DYE, (pl, v) -> {
            s.interfaceMode = Settings.InterfaceMode.valueOf(v.option("interface"));
            s.visualEnabled = v.bool("visual");
            s.nametagMode = Settings.NametagMode.valueOf(v.option("nametag"));
            s.groupSelection = Settings.GroupSelection.valueOf(v.option("selection"));
            s.showOwn = v.bool("showown");
            s.hideWhenSneaking = v.bool("sneak");
            s.viewDistance = v.number("distance");
            s.transformInterval = Math.max(1, v.integer("transform"));
            s.textInterval = Math.max(1, v.integer("text"));
            s.maxEntities = Math.max(1, v.integer("maxent"));
            s.chatEnabled = v.bool("chat");
            s.tablistEnabled = v.bool("tablist");
            s.tablistFramesPerCycle = Math.max(2, v.integer("tabfps"));
            s.debug = v.bool("debug");
            s.write(plugin.getConfig());
            plugin.saveConfig();
            plugin.reloadAll();
            Msg.ok(pl, "Configurações salvas e aplicadas.");
            openSettings(pl);
        });
        if (has(p, "lpextras.reload")) panel.button("<yellow>↻ Recarregar arquivos", "<gray>Relê config.yml, visuals.yml e presets.yml", Material.CLOCK, (pl, v) -> {
            plugin.reloadAll();
            Msg.ok(pl, "LPExtras recarregado.");
            openSettings(pl);
        });
        panel.back((pl, v) -> openMain(pl));
        show(p, panel);
    }
}
