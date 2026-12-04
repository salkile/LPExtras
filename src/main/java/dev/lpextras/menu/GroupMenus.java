package dev.lpextras.menu;

import dev.lpextras.gui.Panel;
import dev.lpextras.lp.LPService;
import dev.lpextras.util.Durations;
import dev.lpextras.util.Msg;
import dev.lpextras.util.Text;
import dev.lpextras.visual.VisualProfile;
import net.luckperms.api.context.ImmutableContextSet;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.node.NodeType;
import net.luckperms.api.node.types.InheritanceNode;
import net.luckperms.api.node.types.PermissionNode;
import net.luckperms.api.node.types.PrefixNode;
import net.luckperms.api.node.types.SuffixNode;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Painéis de grupos: lista, criação, meta, permissões, heranças e membros. */
public final class GroupMenus {

    private final Menus m;

    GroupMenus(Menus m) {
        this.m = m;
    }

    // ================================================================ lista

    public void openList(Player p, int page) {
        if (!m.require(p, "lpextras.groups")) return;
        Panel panel = Panel.of("<gold><b>Grupos</b> <dark_gray>•</dark_gray> <white>LuckPerms");
        List<Group> groups = m.lp().groups();
        panel.line("<gray>" + groups.size() + " grupos, ordenados por peso. Clique para gerenciar.");
        m.paginate(panel, groups, page, g -> new Panel.Button(
                Text.mm(m.tagPreview(g) + " <white>" + Text.esc(g.getName()) + " <dark_gray>(" + g.getWeight().orElse(0) + ")"),
                Text.mm("<gray>Peso: <white>" + g.getWeight().orElse(0) + "\n<gray>Permissões: <white>" + g.getNodes(NodeType.PERMISSION).size()
                        + "\n<gray>Herda: <white>" + Text.esc(parentsCsv(g))),
                Material.NAME_TAG, (pl, v) -> openGroup(pl, g.getName()), 150), pg -> openList(p, pg));
        panel.button("<green><b>✚ Criar grupo</b>", "<gray>Cria um novo grupo no LuckPerms", Material.EMERALD, (pl, v) -> openCreate(pl));
        panel.back((pl, v) -> m.openMain(pl));
        m.show(p, panel);
    }

    String parentsCsv(Group g) {
        String s = m.lp().parents(g).stream().map(InheritanceNode::getGroupName).distinct().collect(Collectors.joining(", "));
        return s.isEmpty() ? "-" : s;
    }

    void openCreate(Player p) {
        Panel panel = Panel.of("<green>Criar grupo");
        panel.line("<gray>Nome: letras minúsculas, números, _ ou - (ex.: <white>ego_supremo</white>).");
        panel.line("<gray>Prefixo aceita <white>&</white> (ex.: <white>&c&l[DONO] </white>), <white>&#FF0000</white> ou MiniMessage.");
        panel.text("name", "Nome do grupo", "", 36);
        panel.text("weight", "Peso (weight)", "0", 6);
        panel.text("prefix", "Prefixo (opcional)", "", 128);
        panel.option("parent", "Herdar de", m.groupOptions(true), "default");
        List<Panel.Option> presets = new ArrayList<>();
        presets.add(Panel.opt("", "<gray>(sem visual)"));
        for (VisualProfile pr : m.plugin.presets().all()) presets.add(Panel.opt(pr.id, pr.id));
        panel.option("preset", "Preset visual inicial", presets, "");
        panel.button("<green><b>✔ Criar</b>", null, Material.LIME_DYE, (pl, v) -> {
            String name = v.text("name").toLowerCase(Locale.ROOT);
            if (!LPService.validGroupName(name)) {
                Msg.err(pl, "Nome inválido.");
                openCreate(pl);
                return;
            }
            if (m.lp().group(name) != null) {
                Msg.err(pl, "O grupo " + name + " já existe.");
                return;
            }
            int weight;
            try {
                weight = Integer.parseInt(v.text("weight").isEmpty() ? "0" : v.text("weight"));
            } catch (NumberFormatException e) {
                Msg.err(pl, "Peso inválido.");
                return;
            }
            String parent = v.option("parent");
            String preset = v.option("preset");
            m.await(pl, m.lp().createGroup(name, weight, v.text("prefix")), g -> {
                if (!parent.isEmpty()) {
                    m.await(pl, m.lp().modifyGroup(g, grp -> grp.data().add(InheritanceNode.builder(parent).build())), x -> { });
                }
                if (!preset.isEmpty() && m.plugin.presets().get(preset) != null) {
                    VisualProfile vp = m.plugin.profiles().getOrCreate(name);
                    vp.tag.text = "";
                    vp.applyPreset(m.plugin.presets().get(preset));
                    m.plugin.saveVisuals();
                }
                Msg.ok(pl, "Grupo <white>" + name + "</white> criado.");
                openGroup(pl, name);
            });
        });
        panel.back((pl, v) -> openList(pl, 0));
        m.show(p, panel);
    }

    // ============================================================ detalhes

    public void openGroup(Player p, String name) {
        Group g = m.lp().group(name);
        if (g == null) {
            Msg.err(p, "Grupo não encontrado: " + name);
            return;
        }
        boolean canGroups = Menus.has(p, "lpextras.groups");
        if (!canGroups && Menus.has(p, "lpextras.visual")) {
            m.visual.openEditor(p, name);
            return;
        }
        if (!m.require(p, "lpextras.groups")) return;
        VisualProfile vp = m.plugin.profiles().get(g.getName());
        String prefix = m.lp().prefixOf(g);
        String suffix = m.lp().suffixOf(g);
        Panel panel = Panel.of("<gold>Grupo: <white><b>" + Text.esc(g.getName().toUpperCase(Locale.ROOT)) + "</b>");
        panel.line(Text.mm("<gray>Tag: ").append(Text.mm(m.tagPreview(g))));
        panel.line(Text.mm("<gray>Prefixo LP: ").append(prefix == null ? Text.mm("<dark_gray>nenhum") : Text.lp(prefix))
                .append(Text.mm("  <gray>Sufixo: ")).append(suffix == null ? Text.mm("<dark_gray>nenhum") : Text.lp(suffix)));
        panel.line("<gray>Exibição: <white>" + Text.esc(LPService.displayName(g)) + "</white>  ·  Peso: <white>" + g.getWeight().orElse(0));
        panel.line("<gray>Herda de: <white>" + Text.esc(parentsCsv(g)));
        panel.line("<gray>Permissões: <white>" + g.getNodes(NodeType.PERMISSION).size()
                + "</white>  ·  Visual: " + (vp != null && vp.enabled ? "<light_purple>personalizado" : "<dark_gray>nenhum")
                + (vp != null && vp.enabled ? " <gray>(" + vp.tag.mode.label + ", " + vp.effects.size() + " efeito(s))" : ""));

        panel.button("<yellow>✎ Prefixo, sufixo e peso", "<gray>Meta do grupo no LuckPerms", Material.OAK_SIGN, (pl, v) -> openMeta(pl, name));
        if (Menus.has(p, "lpextras.permissions"))
            panel.button("<aqua>⚷ Permissões", "<gray>Adicionar, remover, true/false/unset", Material.TRIPWIRE_HOOK, (pl, v) -> openPermissions(pl, name, 0, ""));
        if (Menus.has(p, "lpextras.inheritance"))
            panel.button("<yellow>⇪ Heranças", "<gray>Grupos herdados por " + Text.esc(name), Material.LEAD, (pl, v) -> openParents(pl, name));
        panel.button("<green>☺ Membros", "<gray>Ver, adicionar e remover membros", Material.PLAYER_HEAD, (pl, v) -> openMembers(pl, name, 0));
        if (Menus.has(p, "lpextras.visual"))
            panel.button("<light_purple>✦ Visual", "<gray>Tag animada, gradiente e efeitos", Material.NETHERITE_SWORD, (pl, v) -> m.visual.openEditor(pl, name));
        if (Menus.has(p, "lpextras.preview"))
            panel.button("<aqua>◉ Pré-visualizar", "<gray>Mostra a tag na sua frente", Material.ENDER_EYE, (pl, v) -> {
                m.visual.preview(pl, name);
                openGroup(pl, name);
            });
        panel.button("<red>✖ Excluir grupo", "<gray>Remove o grupo do LuckPerms", Material.LAVA_BUCKET, (pl, v) -> {
            if (name.equals("default")) {
                Msg.err(pl, "O grupo default não pode ser excluído.");
                return;
            }
            m.confirm(pl, "Excluir grupo", "<gray>Excluir o grupo <white>" + Text.esc(name) + "</white> do LuckPerms? Membros perderão o grupo.",
                    (a, b) -> m.await(a, m.lp().deleteGroup(g), x -> {
                        m.plugin.profiles().remove(name);
                        m.plugin.saveVisuals();
                        Msg.ok(a, "Grupo excluído.");
                        openList(a, 0);
                    }), (a, b) -> openGroup(a, name));
        });
        panel.back((pl, v) -> openList(pl, 0));
        m.show(p, panel);
    }

    void openMeta(Player p, String name) {
        Group g = m.lp().group(name);
        if (g == null || !m.require(p, "lpextras.groups")) return;
        String prefix = g.getNodes(NodeType.PREFIX).stream().filter(n -> n.getContexts().isEmpty()).max(java.util.Comparator.comparingInt(PrefixNode::getPriority)).map(PrefixNode::getMetaValue).orElse("");
        String suffix = g.getNodes(NodeType.SUFFIX).stream().filter(n -> n.getContexts().isEmpty()).max(java.util.Comparator.comparingInt(SuffixNode::getPriority)).map(SuffixNode::getMetaValue).orElse("");
        Panel panel = Panel.of("<yellow>Meta de <white>" + Text.esc(name));
        panel.line("<gray>Use <white>&</white> para cores (&c, &l, &#FF5555) ou MiniMessage. Deixe vazio para remover.");
        panel.line("<gray>A prioridade do prefixo decide qual prefixo vence quando o jogador tem vários grupos.");
        panel.text("prefix", "Prefixo", prefix, 256);
        panel.text("suffix", "Sufixo", suffix, 256);
        panel.text("weight", "Peso (weight)", String.valueOf(g.getWeight().orElse(0)), 8);
        panel.text("priority", "Prioridade do prefixo/sufixo", String.valueOf(m.lp().prefixPriority(g)), 8);
        panel.text("display", "Nome de exibição", LPService.displayName(g), 64);
        panel.button("<green><b>✔ Salvar</b>", null, Material.LIME_DYE, (pl, v) -> {
            int weight, priority;
            try {
                weight = Integer.parseInt(v.text("weight").isEmpty() ? "0" : v.text("weight"));
                priority = Integer.parseInt(v.text("priority").isEmpty() ? "0" : v.text("priority"));
            } catch (NumberFormatException e) {
                Msg.err(pl, "Peso/prioridade devem ser números inteiros.");
                return;
            }
            m.await(pl, m.lp().setMeta(g, v.text("prefix"), v.text("suffix"), weight, priority, v.text("display")), x -> {
                Msg.ok(pl, "Meta do grupo atualizada.");
                openGroup(pl, name);
            });
        });
        panel.back((pl, v) -> openGroup(pl, name));
        m.show(p, panel);
    }

    // ========================================================== permissões

    public void openPermissions(Player p, String name, int page, String filter) {
        Group g = m.lp().group(name);
        if (g == null || !m.require(p, "lpextras.permissions")) return;
        List<PermissionNode> nodes = m.lp().permissions(g);
        if (!filter.isEmpty()) nodes.removeIf(n -> !n.getPermission().toLowerCase(Locale.ROOT).contains(filter.toLowerCase(Locale.ROOT)));
        Panel panel = Panel.of("<aqua>Permissões de <white>" + Text.esc(name));
        panel.line("<gray>" + nodes.size() + " permissões" + (filter.isEmpty() ? "" : " (filtro: <white>" + Text.esc(filter) + "</white>)")
                + ". <green>✔</green> = true, <red>✖</red> = false.");
        m.paginate(panel, nodes, page, n -> nodeButton(n, (pl, v) -> openGroupNode(pl, name, n)), pg -> openPermissions(p, name, pg, filter));
        panel.button("<green><b>✚ Adicionar permissão</b>", null, Material.EMERALD, (pl, v) -> openAddPermission(pl, name));
        panel.text("filter", "Filtrar por texto", filter, 128);
        panel.button("<yellow>⌕ Aplicar filtro", "<gray>Usa o campo \"Filtrar por texto\"", Material.SPYGLASS, (pl, v) -> openPermissions(pl, name, 0, v.text("filter")));
        panel.back((pl, v) -> openGroup(pl, name));
        m.show(p, panel);
    }

    static Panel.Button nodeButton(PermissionNode n, Panel.Action action) {
        String icon = n.getValue() ? "<green>✔</green>" : "<red>✖</red>";
        String extra = "";
        if (!n.getContexts().isEmpty()) extra += " <dark_aqua>[" + Text.esc(LPService.formatContext(n.getContexts())) + "]";
        if (n.hasExpiry()) extra += " <gold>⌚" + Durations.until(n.getExpiry());
        return new Panel.Button(Text.mm(icon + " <white>" + Text.esc(Text.truncate(n.getPermission(), 40)) + extra),
                Text.mm("<gray>Valor: <white>" + n.getValue() + "\n<gray>Contexto: <white>" + Text.esc(LPService.formatContext(n.getContexts()))
                        + "\n<gray>Expira: <white>" + (n.hasExpiry() ? Durations.until(n.getExpiry()) : "nunca")),
                n.getValue() ? Material.LIME_DYE : Material.RED_DYE, action, 200);
    }

    void openGroupNode(Player p, String name, PermissionNode n) {
        Group g = m.lp().group(name);
        if (g == null) return;
        Panel panel = Panel.of("<aqua>" + Text.esc(n.getPermission()));
        panel.line("<gray>Grupo: <white>" + Text.esc(name));
        panel.line("<gray>Valor: " + (n.getValue() ? "<green>true" : "<red>false"));
        panel.line("<gray>Contexto: <white>" + Text.esc(LPService.formatContext(n.getContexts())));
        panel.line("<gray>Expira: <white>" + (n.hasExpiry() ? Durations.until(n.getExpiry()) : "nunca"));
        panel.button("<green>Definir true", null, Material.LIME_DYE, (pl, v) -> m.await(pl, m.lp().modifyGroup(g, grp -> {
            grp.data().remove(n);
            grp.data().add(n.toBuilder().value(true).build());
        }), x -> openPermissions(pl, name, 0, "")));
        panel.button("<red>Definir false", null, Material.RED_DYE, (pl, v) -> m.await(pl, m.lp().modifyGroup(g, grp -> {
            grp.data().remove(n);
            grp.data().add(n.toBuilder().value(false).build());
        }), x -> openPermissions(pl, name, 0, "")));
        panel.button("<gray>Unset (remover)", null, Material.GRAY_DYE, (pl, v) -> m.await(pl, m.lp().modifyGroup(g, grp -> grp.data().remove(n)),
                x -> {
                    Msg.ok(pl, "Permissão removida.");
                    openPermissions(pl, name, 0, "");
                }));
        panel.back((pl, v) -> openPermissions(pl, name, 0, ""));
        m.show(p, panel);
    }

    void openAddPermission(Player p, String name) {
        Group g = m.lp().group(name);
        if (g == null) return;
        Panel panel = Panel.of("<green>Adicionar permissão a <white>" + Text.esc(name));
        panel.line("<gray>Contexto opcional: <white>world=world_nether, server=survival</white>. Duração opcional: <white>30m, 12h, 7d</white>.");
        panel.text("perm", "Permissão", "", 256);
        panel.bool("value", "Valor (true)", true);
        panel.text("context", "Contexto (opcional)", "", 256);
        panel.text("duration", "Duração (vazio = permanente)", "", 32);
        panel.button("<green><b>✔ Adicionar</b>", null, Material.LIME_DYE, (pl, v) -> {
            String perm = v.text("perm");
            if (perm.isEmpty() || perm.contains(" ")) {
                Msg.err(pl, "Permissão inválida.");
                return;
            }
            ImmutableContextSet ctx;
            Duration dur;
            try {
                ctx = LPService.parseContext(v.text("context"));
                dur = Durations.parse(v.text("duration"));
            } catch (IllegalArgumentException e) {
                Msg.err(pl, e.getMessage());
                return;
            }
            m.await(pl, m.lp().modifyGroup(g, grp -> LPService.setPermission(grp, perm, v.bool("value"), ctx, dur)), x -> {
                Msg.ok(pl, "<white>" + Text.esc(perm) + "</white> = " + v.bool("value") + " em <white>" + Text.esc(name));
                openPermissions(pl, name, 0, "");
            });
        });
        panel.back((pl, v) -> openPermissions(pl, name, 0, ""));
        m.show(p, panel);
    }

    // ============================================================ heranças

    public void openInheritanceOverview(Player p) {
        if (!m.require(p, "lpextras.inheritance")) return;
        Panel panel = Panel.of("<yellow><b>Heranças</b> <dark_gray>•</dark_gray> <white>Hierarquia");
        panel.line("<gray>Cada grupo herda as permissões dos grupos listados após a seta.");
        for (Group g : m.lp().groups()) {
            panel.line("<white>" + Text.esc(g.getName()) + " <dark_gray>(" + g.getWeight().orElse(0) + ")</dark_gray> <gray>⇐ <yellow>" + Text.esc(parentsCsv(g)));
        }
        for (Group g : m.lp().groups()) {
            panel.button("<white>" + Text.esc(g.getName()), "<gray>Herda: " + Text.esc(parentsCsv(g)), Material.LEAD, (pl, v) -> openParents(pl, g.getName()));
        }
        panel.back((pl, v) -> m.openMain(pl));
        m.show(p, panel);
    }

    public void openParents(Player p, String name) {
        Group g = m.lp().group(name);
        if (g == null || !m.require(p, "lpextras.inheritance")) return;
        Panel panel = Panel.of("<yellow>Heranças de <white>" + Text.esc(name));
        List<InheritanceNode> parents = m.lp().parents(g);
        panel.line("<gray>" + Text.esc(name) + " herda de " + parents.size() + " grupo(s). Clique para remover.");
        for (InheritanceNode n : parents) {
            String extra = (n.getContexts().isEmpty() ? "" : " <dark_aqua>[" + Text.esc(LPService.formatContext(n.getContexts())) + "]")
                    + (n.hasExpiry() ? " <gold>⌚" + Durations.until(n.getExpiry()) : "");
            panel.button("<yellow>" + Text.esc(n.getGroupName()) + extra, "<red>Clique para remover esta herança", Material.LEAD, (pl, v) ->
                    m.confirm(pl, "Remover herança", "<gray>" + Text.esc(name) + " deixará de herdar <white>" + Text.esc(n.getGroupName()) + "</white>.",
                            (a, b) -> m.await(a, m.lp().modifyGroup(g, grp -> grp.data().remove(n)), x -> openParents(a, name)),
                            (a, b) -> openParents(a, name)));
        }
        panel.option("parent", "Novo grupo herdado", m.groupOptions(false, name), "");
        panel.text("context", "Contexto (opcional)", "", 128);
        panel.text("duration", "Duração (vazio = permanente)", "", 32);
        panel.button("<green><b>✚ Adicionar herança</b>", "<gray>Usa os campos acima", Material.EMERALD, (pl, v) -> {
            String parent = v.option("parent");
            if (m.lp().group(parent) == null || parent.equals(name)) {
                Msg.err(pl, "Grupo inválido.");
                return;
            }
            Group pg = m.lp().group(parent);
            boolean cycle = pg.getInheritedGroups(net.luckperms.api.query.QueryOptions.nonContextual()).stream().anyMatch(x -> x.getName().equals(name));
            if (cycle) {
                Msg.err(pl, "Isso criaria uma herança circular (" + parent + " já herda " + name + ").");
                return;
            }
            try {
                ImmutableContextSet ctx = LPService.parseContext(v.text("context"));
                Duration dur = Durations.parse(v.text("duration"));
                m.await(pl, m.lp().modifyGroup(g, grp -> grp.data().add(LPService.inheritanceNode(parent, ctx, dur))), x -> {
                    Msg.ok(pl, Text.esc(name) + " agora herda <white>" + Text.esc(parent));
                    openParents(pl, name);
                });
            } catch (IllegalArgumentException e) {
                Msg.err(pl, e.getMessage());
            }
        });
        panel.back((pl, v) -> openGroup(pl, name));
        m.show(p, panel);
    }

    // ============================================================= membros

    public void openMembers(Player p, String name, int page) {
        Group g = m.lp().group(name);
        if (g == null) return;
        if (!Menus.has(p, "lpextras.groups") && !Menus.has(p, "lpextras.players")) {
            m.require(p, "lpextras.groups");
            return;
        }
        m.await(p, m.lp().members(g.getName()), map -> {
            List<Map.Entry<UUID, Collection<InheritanceNode>>> entries = new ArrayList<>(map.entrySet());
            entries.sort((a, b) -> nameOf(a.getKey()).compareToIgnoreCase(nameOf(b.getKey())));
            Panel panel = Panel.of("<green>Membros de <white>" + Text.esc(name));
            panel.line("<gray>" + entries.size() + " membro(s) com o grupo definido diretamente.");
            m.paginate(panel, entries, page, e -> {
                String n = nameOf(e.getKey());
                boolean temp = e.getValue().stream().anyMatch(InheritanceNode::hasExpiry);
                boolean online = Bukkit.getPlayer(e.getKey()) != null;
                return new Panel.Button(Text.mm((online ? "<green>● " : "<gray>○ ") + "<white>" + Text.esc(n) + (temp ? " <gold>⌚" : "")),
                        Text.mm("<gray>" + e.getKey() + "\n<yellow>Clique para abrir o jogador"), Material.PLAYER_HEAD,
                        (pl, v) -> m.players.openUser(pl, e.getKey(), () -> openMembers(pl, name, page)), 150);
            }, pg -> openMembers(p, name, pg));
            panel.text("player", "Adicionar jogador (nome ou UUID)", "", 36);
            panel.text("duration", "Duração (vazio = permanente)", "", 32);
            panel.button("<green><b>✚ Adicionar membro</b>", "<gray>Usa os campos acima", Material.EMERALD, (pl, v) -> {
                String who = v.text("player");
                if (who.isEmpty()) {
                    Msg.err(pl, "Informe um jogador.");
                    return;
                }
                Duration dur;
                try {
                    dur = Durations.parse(v.text("duration"));
                } catch (IllegalArgumentException ex) {
                    Msg.err(pl, ex.getMessage());
                    return;
                }
                m.await(pl, m.lp().loadUser(who), user -> {
                    if (user == null) {
                        Msg.err(pl, "Jogador não encontrado: " + who);
                        return;
                    }
                    m.await(pl, m.lp().modifyUser(user.getUniqueId(), u -> u.data().add(LPService.inheritanceNode(name, ImmutableContextSet.empty(), dur))), x -> {
                        Msg.ok(pl, Text.esc(LPService.userName(user)) + " adicionado a <white>" + Text.esc(name));
                        openMembers(pl, name, page);
                    });
                });
            });
            panel.back((pl, v) -> openGroup(pl, name));
            m.show(p, panel);
        });
    }

    static String nameOf(UUID id) {
        Player online = Bukkit.getPlayer(id);
        if (online != null) return online.getName();
        OfflinePlayer op = Bukkit.getOfflinePlayer(id);
        return op.getName() != null ? op.getName() : id.toString().substring(0, 8);
    }
}
