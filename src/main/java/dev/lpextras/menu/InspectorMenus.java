package dev.lpextras.menu;

import dev.lpextras.gui.Panel;
import dev.lpextras.lp.LPService;
import dev.lpextras.util.Msg;
import dev.lpextras.util.Text;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.node.Node;
import net.luckperms.api.node.types.PermissionNode;
import net.luckperms.api.util.Tristate;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Rastreador de permissões: de onde vem, quem tem, conflitos, duplicadas, negadas e não registradas. */
public final class InspectorMenus {

    private final Menus m;

    InspectorMenus(Menus m) {
        this.m = m;
    }

    public void open(Player p) {
        if (!m.require(p, "lpextras.permissions")) return;
        Panel panel = Panel.of("<aqua><b>Rastreador de permissões</b>");
        panel.line("<gray>Pesquise uma permissão para ver quais grupos e jogadores a possuem e de onde ela vem.");
        panel.line("<dark_gray>Modos: exata (essentials.fly), prefixo (essentials.) ou nome de plugin (Essentials).");
        panel.text("query", "Permissão / prefixo / plugin", "", 256);
        panel.option("mode", "Modo de pesquisa", List.of(
                Panel.opt("exact", "Permissão exata"), Panel.opt("prefix", "Prefixo de permissão"), Panel.opt("plugin", "Nome do plugin")), "exact");
        panel.button("<yellow><b>⌕ Pesquisar</b>", "<gray>Usa os campos acima", Material.SPYGLASS, (pl, v) -> {
            String q = v.text("query");
            if (q.isEmpty()) {
                Msg.err(pl, "Digite algo para pesquisar.");
                open(pl);
                return;
            }
            switch (v.option("mode")) {
                case "prefix" -> searchPrefix(pl, q);
                case "plugin" -> searchPlugin(pl, q);
                default -> trace(pl, q);
            }
        });
        panel.button("<red>⚠ Permissões conflitantes", "<gray>true/false no mesmo grupo e sobrescritas de herança", Material.TNT, (pl, v) ->
                findings(pl, "<red>Conflitos", m.lp().conflicts()));
        panel.button("<yellow>⎘ Permissões duplicadas", "<gray>Definidas no grupo e já herdadas com o mesmo valor", Material.PAPER, (pl, v) ->
                findings(pl, "<yellow>Duplicadas / redundantes", m.lp().duplicates()));
        panel.button("<dark_red>✖ Permissões negadas", "<gray>Todos os nós false dos grupos", Material.BARRIER, (pl, v) ->
                findings(pl, "<dark_red>Negadas", m.lp().denied()));
        panel.button("<gray>? Possivelmente sem uso", "<gray>Permissões que nenhum plugin registra", Material.COBWEB, (pl, v) ->
                findings(pl, "<gray>Não registradas", m.lp().unregistered()));
        panel.back((pl, v) -> m.openMain(pl));
        m.show(p, panel);
    }

    public void trace(Player p, String perm) {
        if (!m.require(p, "lpextras.permissions")) return;
        List<LPService.Trace> traces = m.lp().traceGroups(perm);
        m.await(p, m.lp().usersWithNode(perm), users -> {
            Panel panel = Panel.of("<aqua>Permissão: <white>" + Text.esc(perm));
            panel.line("<gray><b>Grupos</b> <dark_gray>(valor efetivo, considerando heranças)");
            int defined = 0;
            for (LPService.Trace t : traces) {
                if (t.value() == Tristate.UNDEFINED) continue;
                defined++;
                String icon = t.value() == Tristate.TRUE ? "<green>✔" : "<red>✖";
                String from = t.inherited() ? "<gray>herdada de <yellow>" + Text.esc(t.origin()) : "<gray>direta" + (t.origin().contains("via") ? " " + Text.esc(t.origin()) : "");
                panel.line(icon + " <white>" + Text.esc(t.holder()) + " " + PlayerMenus.tristate(t.value()) + " <dark_gray>· " + from
                        + (t.context().equals("global") ? "" : " <dark_aqua>[" + Text.esc(t.context()) + "]")
                        + (t.expiry() == null ? "" : " <gold>⌚" + t.expiry()));
            }
            if (defined == 0) panel.line("<dark_gray>Nenhum grupo define essa permissão.");
            panel.line("<gray><b>Jogadores com nó individual</b>: <white>" + users.size());
            int shown = 0;
            for (Map.Entry<UUID, Collection<Node>> e : users.entrySet()) {
                if (shown++ >= 20) {
                    panel.line("<gray>… e mais " + (users.size() - 20));
                    break;
                }
                for (Node n : e.getValue()) {
                    panel.line((n.getValue() ? "<green>✔ " : "<red>✖ ") + "<white>" + Text.esc(GroupMenus.nameOf(e.getKey())) + " <dark_gray>"
                            + Text.esc(LPService.formatContext(n.getContexts())) + (n.hasExpiry() ? " <gold>⌚" + dev.lpextras.util.Durations.until(n.getExpiry()) : ""));
                }
            }
            org.bukkit.permissions.Permission reg = Bukkit.getPluginManager().getPermission(perm);
            panel.line("<dark_gray>Registrada por plugin: " + (reg != null ? "<green>sim <dark_gray>(padrão: " + reg.getDefault().name().toLowerCase() + ")" : "<gray>não"));
            for (LPService.Trace t : traces) {
                if (t.value() == Tristate.UNDEFINED) continue;
                panel.button("<white>" + Text.esc(t.holder()), "<gray>Abrir permissões do grupo", Material.NAME_TAG, (pl, v) -> m.groups.openPermissions(pl, t.holder(), 0, perm));
            }
            for (Map.Entry<UUID, Collection<Node>> e : users.entrySet()) {
                if (panelButtons(panel) > 40) break;
                panel.button("<green>" + Text.esc(GroupMenus.nameOf(e.getKey())), "<gray>Abrir jogador", Material.PLAYER_HEAD,
                        (pl, v) -> m.players.openUser(pl, e.getKey(), () -> trace(pl, perm)));
            }
            panel.back((pl, v) -> open(pl));
            m.show(p, panel);
        });
    }

    private static int panelButtons(Panel p) {
        return p.buttons.size();
    }

    private void searchPrefix(Player p, String prefix) {
        Map<Group, List<PermissionNode>> groups = m.lp().groupsWithPrefix(prefix);
        m.await(p, m.lp().usersWithPrefix(prefix), users -> {
            List<String> lines = new ArrayList<>();
            lines.add("<gray>Prefixo: <white>" + Text.esc(prefix));
            for (Map.Entry<Group, List<PermissionNode>> e : groups.entrySet()) {
                lines.add("<gold>" + Text.esc(e.getKey().getName()) + " <gray>(" + e.getValue().size() + ")");
                for (PermissionNode n : e.getValue()) lines.add("  " + (n.getValue() ? "<green>✔ " : "<red>✖ ") + "<white>" + Text.esc(n.getPermission()));
            }
            if (groups.isEmpty()) lines.add("<dark_gray>Nenhum grupo com permissões nesse prefixo.");
            lines.add("<gray>Jogadores com nós individuais nesse prefixo: <white>" + users.size());
            for (UUID id : users.keySet()) {
                if (lines.size() > 75) break;
                lines.add("  <white>" + Text.esc(GroupMenus.nameOf(id)) + " <gray>(" + users.get(id).size() + ")");
            }
            m.notice(p, "<aqua>Prefixo " + Text.esc(prefix), lines, (a, b) -> open(a));
        });
    }

    private void searchPlugin(Player p, String name) {
        Plugin plugin = null;
        for (Plugin pl : Bukkit.getPluginManager().getPlugins()) if (pl.getName().equalsIgnoreCase(name)) plugin = pl;
        if (plugin == null) {
            Msg.err(p, "Plugin não encontrado: " + name);
            open(p);
            return;
        }
        Map<Group, List<PermissionNode>> groups = m.lp().groupsWithPlugin(plugin);
        List<String> lines = new ArrayList<>();
        lines.add("<gray>Plugin: <white>" + Text.esc(plugin.getName()) + " <gray>· permissões declaradas: <white>" + m.lp().pluginPermissions(plugin).size());
        for (Map.Entry<Group, List<PermissionNode>> e : groups.entrySet()) {
            lines.add("<gold>" + Text.esc(e.getKey().getName()) + " <gray>(" + e.getValue().size() + ")");
            for (PermissionNode n : e.getValue()) lines.add("  " + (n.getValue() ? "<green>✔ " : "<red>✖ ") + "<white>" + Text.esc(n.getPermission()));
        }
        if (groups.isEmpty()) lines.add("<dark_gray>Nenhum grupo tem permissões desse plugin.");
        m.notice(p, "<aqua>Plugin " + Text.esc(plugin.getName()), lines, (a, b) -> open(a));
    }

    private void findings(Player p, String title, List<LPService.Finding> list) {
        List<String> lines = new ArrayList<>();
        lines.add("<gray>" + list.size() + " resultado(s).");
        for (LPService.Finding f : list) {
            lines.add("<gold>" + Text.esc(f.group()) + " <white>" + Text.esc(f.permission()) + " <dark_gray>· <gray>" + Text.esc(f.detail()));
        }
        m.notice(p, title, lines, (a, b) -> open(a));
    }
}
