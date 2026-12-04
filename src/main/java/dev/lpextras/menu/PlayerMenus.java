package dev.lpextras.menu;

import dev.lpextras.gui.Panel;
import dev.lpextras.lp.LPService;
import dev.lpextras.util.Durations;
import dev.lpextras.util.Msg;
import dev.lpextras.util.Text;
import net.luckperms.api.actionlog.Action;
import net.luckperms.api.cacheddata.CachedMetaData;
import net.luckperms.api.context.ImmutableContextSet;
import net.luckperms.api.model.data.DataMutateResult;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.NodeType;
import net.luckperms.api.node.types.InheritanceNode;
import net.luckperms.api.node.types.PermissionNode;
import net.luckperms.api.util.Tristate;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Gerenciamento de jogadores (usuários do LuckPerms). */
public final class PlayerMenus {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM HH:mm").withZone(ZoneId.systemDefault());
    private final Menus m;

    PlayerMenus(Menus m) {
        this.m = m;
    }

    public void openSearch(Player p, int page) {
        if (!m.require(p, "lpextras.players")) return;
        Panel panel = Panel.of("<green><b>Jogadores</b> <dark_gray>•</dark_gray> <white>Usuários do LuckPerms");
        panel.line("<gray>Pesquise por nome ou UUID (funciona com jogadores offline) ou escolha um jogador online.");
        panel.text("query", "Nome ou UUID", "", 36);
        panel.button("<yellow><b>⌕ Pesquisar</b>", "<gray>Usa o campo acima", Material.SPYGLASS, (pl, v) -> {
            String q = v.text("query");
            if (q.isEmpty()) {
                Msg.err(pl, "Digite um nome ou UUID.");
                openSearch(pl, page);
                return;
            }
            search(pl, q);
        });
        List<Player> online = new ArrayList<>(Bukkit.getOnlinePlayers());
        online.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        m.paginate(panel, online, page, op -> {
            String group = "";
            User u = m.lp().api().getUserManager().getUser(op.getUniqueId());
            if (u != null) group = u.getPrimaryGroup();
            return new Panel.Button(Text.mm("<green>● <white>" + Text.esc(op.getName()) + " <dark_gray>" + Text.esc(group)), null, Material.PLAYER_HEAD,
                    (pl, v) -> openUser(pl, op.getUniqueId(), () -> openSearch(pl, page)), 150);
        }, pg -> openSearch(p, pg));
        panel.back((pl, v) -> m.openMain(pl));
        m.show(p, panel);
    }

    public void search(Player p, String query) {
        m.await(p, m.lp().loadUser(query), user -> {
            if (user == null) {
                Msg.err(p, "Jogador não encontrado no LuckPerms: " + query);
                return;
            }
            openUser(p, user.getUniqueId(), () -> openSearch(p, 0));
        });
    }

    /** Abre o painel do jogador (carrega do LP, online ou offline). */
    public void openUser(Player p, UUID id, Runnable back) {
        if (!m.require(p, "lpextras.players")) return;
        m.await(p, m.lp().loadUser(id), user -> {
            if (user == null) {
                Msg.err(p, "Jogador não encontrado.");
                return;
            }
            render(p, user, back);
        });
    }

    private void reopen(Player p, User user, Runnable back) {
        openUser(p, user.getUniqueId(), back);
    }

    private void render(Player p, User user, Runnable back) {
        String name = LPService.userName(user);
        boolean online = Bukkit.getPlayer(user.getUniqueId()) != null;
        CachedMetaData meta = user.getCachedData().getMetaData(m.lp().queryOptions(user));
        List<InheritanceNode> groups = m.lp().parents(user);
        List<PermissionNode> perms = m.lp().permissions(user);
        long temp = user.getNodes().stream().filter(n -> n.hasExpiry()).count();

        Panel panel = Panel.of("<green>Jogador: <white><b>" + Text.esc(name) + "</b>");
        panel.line("<gray>UUID: <white>" + user.getUniqueId() + "</white>  " + (online ? "<green>● online" : "<gray>○ offline"));
        panel.line("<gray>Grupo principal: <white>" + Text.esc(user.getPrimaryGroup()));
        panel.line(Text.mm("<gray>Prefixo: ").append(meta.getPrefix() == null ? Text.mm("<dark_gray>nenhum") : Text.lp(meta.getPrefix()))
                .append(Text.mm("  <gray>Sufixo: ")).append(meta.getSuffix() == null ? Text.mm("<dark_gray>nenhum") : Text.lp(meta.getSuffix())));
        StringBuilder gs = new StringBuilder();
        for (InheritanceNode n : groups) {
            if (gs.length() > 0) gs.append("<gray>, ");
            gs.append("<white>").append(Text.esc(n.getGroupName()));
            if (n.hasExpiry()) gs.append(" <gold>⌚").append(Durations.until(n.getExpiry()));
            if (!n.getContexts().isEmpty()) gs.append(" <dark_aqua>[").append(Text.esc(LPService.formatContext(n.getContexts()))).append("]");
        }
        panel.line("<gray>Grupos: " + (gs.length() == 0 ? "<dark_gray>nenhum" : gs));
        panel.line("<gray>Permissões individuais: <white>" + perms.size() + "</white>  ·  Nós temporários: <white>" + temp);

        panel.button("<green>✚ Adicionar grupo", null, Material.EMERALD, (pl, v) -> openAddGroup(pl, user, back));
        panel.button("<red>✖ Remover grupo", null, Material.REDSTONE, (pl, v) -> openRemoveGroup(pl, user, back));
        panel.button("<gold>★ Definir grupo principal", null, Material.GOLD_INGOT, (pl, v) -> openPrimary(pl, user, back));
        panel.button("<aqua>⚷ Permissões individuais (" + perms.size() + ")", null, Material.TRIPWIRE_HOOK, (pl, v) -> openPerms(pl, user, back, 0));
        panel.button("<green>✚ Adicionar permissão", "<gray>Permanente ou temporária, com contexto opcional", Material.WRITABLE_BOOK, (pl, v) -> openAddPerm(pl, user, back));
        panel.button("<yellow>⌕ Verificar permissão", "<gray>Mostra o valor e de onde ela vem", Material.SPYGLASS, (pl, v) -> openCheck(pl, user, back));
        panel.button("<white>☰ Histórico", "<gray>Log de ações do LuckPerms para este jogador", Material.BOOK, (pl, v) -> openHistory(pl, user, back));
        panel.button("<red>⚠ Limpar permissões individuais", null, Material.LAVA_BUCKET, (pl, v) ->
                m.confirm(pl, "Limpar permissões", "<gray>Remover TODAS as " + perms.size() + " permissões individuais de <white>" + Text.esc(name) + "</white>? (grupos são mantidos)",
                        (a, b) -> m.await(a, m.lp().modifyUser(user.getUniqueId(), u -> u.data().clear(NodeType.PERMISSION::matches)), x -> {
                            Msg.ok(a, "Permissões individuais removidas.");
                            reopen(a, user, back);
                        }), (a, b) -> reopen(a, user, back)));
        panel.back((pl, v) -> back.run());
        m.show(p, panel);
    }

    private void openAddGroup(Player p, User user, Runnable back) {
        Panel panel = Panel.of("<green>Adicionar grupo a <white>" + Text.esc(LPService.userName(user)));
        panel.line("<gray>Duração vazia = permanente. Ex.: <white>30d</white> para um VIP de 30 dias.");
        panel.option("group", "Grupo", m.groupOptions(false), "");
        panel.text("duration", "Duração (opcional)", "", 32);
        panel.text("context", "Contexto (opcional)", "", 128);
        panel.button("<green><b>✔ Adicionar</b>", null, Material.LIME_DYE, (pl, v) -> {
            String g = v.option("group");
            try {
                Duration d = Durations.parse(v.text("duration"));
                ImmutableContextSet ctx = LPService.parseContext(v.text("context"));
                m.await(pl, m.lp().modifyUser(user.getUniqueId(), u -> u.data().add(LPService.inheritanceNode(g, ctx, d))), x -> {
                    Msg.ok(pl, "Grupo <white>" + Text.esc(g) + "</white> adicionado" + (d == null ? "" : " por " + Durations.format(d)) + ".");
                    reopen(pl, user, back);
                });
            } catch (IllegalArgumentException e) {
                Msg.err(pl, e.getMessage());
            }
        });
        panel.back((pl, v) -> reopen(pl, user, back));
        m.show(p, panel);
    }

    private void openRemoveGroup(Player p, User user, Runnable back) {
        Panel panel = Panel.of("<red>Remover grupo de <white>" + Text.esc(LPService.userName(user)));
        List<InheritanceNode> groups = m.lp().parents(user);
        if (groups.isEmpty()) panel.line("<gray>O jogador não tem grupos definidos diretamente.");
        for (InheritanceNode n : groups) {
            String extra = (n.hasExpiry() ? " <gold>⌚" + Durations.until(n.getExpiry()) : "")
                    + (n.getContexts().isEmpty() ? "" : " <dark_aqua>[" + Text.esc(LPService.formatContext(n.getContexts())) + "]");
            panel.button("<white>" + Text.esc(n.getGroupName()) + extra, "<red>Clique para remover", Material.REDSTONE, (pl, v) ->
                    m.await(pl, m.lp().modifyUser(user.getUniqueId(), u -> u.data().remove(n)), x -> {
                        Msg.ok(pl, "Grupo removido.");
                        reopen(pl, user, back);
                    }));
        }
        panel.back((pl, v) -> reopen(pl, user, back));
        m.show(p, panel);
    }

    private void openPrimary(Player p, User user, Runnable back) {
        Panel panel = Panel.of("<gold>Grupo principal de <white>" + Text.esc(LPService.userName(user)));
        panel.line("<gray>O grupo precisa estar entre os grupos do jogador. Atual: <white>" + Text.esc(user.getPrimaryGroup()));
        List<Panel.Option> opts = new ArrayList<>();
        for (InheritanceNode n : m.lp().parents(user)) opts.add(Panel.opt(n.getGroupName(), n.getGroupName()));
        if (opts.isEmpty()) opts.add(Panel.opt("default", "default"));
        panel.option("group", "Grupo", opts, user.getPrimaryGroup());
        panel.button("<green><b>✔ Definir</b>", null, Material.LIME_DYE, (pl, v) -> {
            String g = v.option("group");
            final DataMutateResult[] res = new DataMutateResult[1];
            m.await(pl, m.lp().modifyUser(user.getUniqueId(), u -> res[0] = u.setPrimaryGroup(g)), x -> {
                if (res[0] != null && res[0].wasSuccessful()) Msg.ok(pl, "Grupo principal: <white>" + Text.esc(g));
                else Msg.err(pl, "Não foi possível definir (" + (res[0] == null ? "?" : res[0].name()) + "). Observação: o LuckPerms pode calcular o primário automaticamente (primary-group-calculation).");
                reopen(pl, user, back);
            });
        });
        panel.back((pl, v) -> reopen(pl, user, back));
        m.show(p, panel);
    }

    private void openPerms(Player p, User user, Runnable back, int page) {
        Panel panel = Panel.of("<aqua>Permissões de <white>" + Text.esc(LPService.userName(user)));
        List<PermissionNode> perms = m.lp().permissions(user);
        panel.line("<gray>" + perms.size() + " permissões individuais. Clique para alternar/remover.");
        m.paginate(panel, perms, page, n -> GroupMenus.nodeButton(n, (pl, v) -> openPermNode(pl, user, back, n)), pg -> openPerms(p, user, back, pg));
        panel.back((pl, v) -> reopen(pl, user, back));
        m.show(p, panel);
    }

    private void openPermNode(Player p, User user, Runnable back, PermissionNode n) {
        Panel panel = Panel.of("<aqua>" + Text.esc(n.getPermission()));
        panel.line("<gray>Valor: " + (n.getValue() ? "<green>true" : "<red>false") + "  <gray>Contexto: <white>" + Text.esc(LPService.formatContext(n.getContexts()))
                + "  <gray>Expira: <white>" + (n.hasExpiry() ? Durations.until(n.getExpiry()) : "nunca"));
        panel.button("<green>Definir true", null, Material.LIME_DYE, (pl, v) -> m.await(pl, m.lp().modifyUser(user.getUniqueId(), u -> {
            u.data().remove(n);
            u.data().add(n.toBuilder().value(true).build());
        }), x -> openUserPerms(pl, user, back)));
        panel.button("<red>Definir false (negar)", null, Material.RED_DYE, (pl, v) -> m.await(pl, m.lp().modifyUser(user.getUniqueId(), u -> {
            u.data().remove(n);
            u.data().add(n.toBuilder().value(false).build());
        }), x -> openUserPerms(pl, user, back)));
        panel.button("<gray>Unset (remover)", null, Material.GRAY_DYE, (pl, v) -> m.await(pl, m.lp().modifyUser(user.getUniqueId(), u -> u.data().remove(n)),
                x -> openUserPerms(pl, user, back)));
        panel.back((pl, v) -> openUserPerms(pl, user, back));
        m.show(p, panel);
    }

    private void openUserPerms(Player p, User user, Runnable back) {
        m.await(p, m.lp().loadUser(user.getUniqueId()), u -> openPerms(p, u, back, 0));
    }

    private void openAddPerm(Player p, User user, Runnable back) {
        Panel panel = Panel.of("<green>Permissão para <white>" + Text.esc(LPService.userName(user)));
        panel.line("<gray>Valor desmarcado = negar (false). Duração vazia = permanente.");
        panel.text("perm", "Permissão", "", 256);
        panel.bool("value", "Valor (true)", true);
        panel.text("duration", "Duração (ex.: 1h, 7d)", "", 32);
        panel.text("context", "Contexto (opcional)", "", 128);
        panel.button("<green><b>✔ Aplicar</b>", null, Material.LIME_DYE, (pl, v) -> {
            String perm = v.text("perm");
            if (perm.isEmpty() || perm.contains(" ")) {
                Msg.err(pl, "Permissão inválida.");
                return;
            }
            try {
                Duration d = Durations.parse(v.text("duration"));
                ImmutableContextSet ctx = LPService.parseContext(v.text("context"));
                m.await(pl, m.lp().modifyUser(user.getUniqueId(), u -> LPService.setPermission(u, perm, v.bool("value"), ctx, d)), x -> {
                    Msg.ok(pl, "<white>" + Text.esc(perm) + "</white> = " + v.bool("value") + (d == null ? "" : " por " + Durations.format(d)));
                    reopen(pl, user, back);
                });
            } catch (IllegalArgumentException e) {
                Msg.err(pl, e.getMessage());
            }
        });
        panel.back((pl, v) -> reopen(pl, user, back));
        m.show(p, panel);
    }

    private void openCheck(Player p, User user, Runnable back) {
        Panel panel = Panel.of("<yellow>Verificar permissão de <white>" + Text.esc(LPService.userName(user)));
        panel.text("perm", "Permissão", "", 256);
        panel.button("<yellow><b>⌕ Verificar</b>", null, Material.SPYGLASS, (pl, v) -> {
            String perm = v.text("perm");
            if (perm.isEmpty()) return;
            LPService.Trace t = m.lp().trace(user, perm, m.lp().queryOptions(user));
            List<String> lines = new ArrayList<>();
            lines.add("<gray>Permissão: <white>" + Text.esc(perm));
            lines.add("<gray>Resultado: " + tristate(t.value()));
            if (t.value() != Tristate.UNDEFINED) {
                lines.add("<gray>Origem: <white>" + Text.esc(t.origin()) + (t.inherited() ? " <gray>(herdada)" : " <gray>(individual)"));
                lines.add("<gray>Contexto do nó: <white>" + Text.esc(t.context()));
                if (t.expiry() != null) lines.add("<gray>Expira em: <gold>" + t.expiry());
            } else {
                lines.add("<gray>Nenhum nó define essa permissão (o plugin usará o padrão dele).");
            }
            Player online = Bukkit.getPlayer(user.getUniqueId());
            if (online != null) lines.add("<gray>Bukkit hasPermission: " + (online.hasPermission(perm) ? "<green>true" : "<red>false"));
            m.notice(pl, "<yellow>Resultado", lines, (a, b) -> openCheck(a, user, back));
        });
        panel.back((pl, v) -> reopen(pl, user, back));
        m.show(p, panel);
    }

    static String tristate(Tristate t) {
        return switch (t) {
            case TRUE -> "<green>true";
            case FALSE -> "<red>false";
            default -> "<gray>indefinido";
        };
    }

    private void openHistory(Player p, User user, Runnable back) {
        m.await(p, m.lp().api().getActionLogger().getLog(), log -> {
            List<Action> list = new ArrayList<>(log.getUserHistory(user.getUniqueId()));
            java.util.Collections.reverse(list);
            List<String> lines = new ArrayList<>();
            for (Action a : list.subList(0, Math.min(40, list.size()))) {
                lines.add("<dark_gray>" + DATE.format(a.getTimestamp()) + " <gray>" + Text.esc(a.getSource().getName()) + ": <white>" + Text.esc(a.getDescription()));
            }
            m.notice(p, "<white>Histórico de " + Text.esc(LPService.userName(user)), lines, (a, b) -> reopen(a, user, back));
        });
    }
}
