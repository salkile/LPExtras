package dev.lpextras.lp;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.cacheddata.CachedPermissionData;
import net.luckperms.api.cacheddata.Result;
import net.luckperms.api.context.ImmutableContextSet;
import net.luckperms.api.model.PermissionHolder;
import net.luckperms.api.model.data.DataMutateResult;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.Node;
import net.luckperms.api.node.NodeBuilder;
import net.luckperms.api.node.NodeType;
import net.luckperms.api.node.matcher.NodeMatcher;
import net.luckperms.api.node.metadata.types.InheritanceOriginMetadata;
import net.luckperms.api.node.types.DisplayNameNode;
import net.luckperms.api.node.types.InheritanceNode;
import net.luckperms.api.node.types.PermissionNode;
import net.luckperms.api.node.types.PrefixNode;
import net.luckperms.api.node.types.SuffixNode;
import net.luckperms.api.node.types.WeightNode;
import net.luckperms.api.query.QueryOptions;
import net.luckperms.api.util.Tristate;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.permissions.Permission;
import org.bukkit.plugin.Plugin;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * Camada fina sobre a API oficial do LuckPerms. O LPExtras NUNCA mantém um sistema de permissões
 * próprio: tudo é lido e gravado pelo LuckPerms (com save, sync e log de ações do próprio LP).
 */
public final class LPService {

    private final LuckPerms lp;

    public LPService(LuckPerms lp) {
        this.lp = lp;
    }

    public LuckPerms api() {
        return lp;
    }

    // ================================================================ grupos

    public List<Group> groups() {
        List<Group> list = new ArrayList<>(lp.getGroupManager().getLoadedGroups());
        list.sort(Comparator.comparingInt((Group g) -> g.getWeight().orElse(0)).reversed()
                .thenComparing(Group::getName));
        return list;
    }

    public Group group(String name) {
        return name == null ? null : lp.getGroupManager().getGroup(name.toLowerCase(Locale.ROOT));
    }

    public static boolean validGroupName(String name) {
        return name != null && name.matches("[a-z0-9_\\-]{1,36}");
    }

    public CompletableFuture<Group> createGroup(String name, int weight, String prefix) {
        String n = name.toLowerCase(Locale.ROOT);
        return lp.getGroupManager().createAndLoadGroup(n).thenCompose(g -> {
            if (weight != 0) setSingle(g, NodeType.WEIGHT, WeightNode.builder(weight).build());
            if (prefix != null && !prefix.isBlank()) {
                g.data().clear(NodeType.PREFIX::matches);
                g.data().add(PrefixNode.builder(prefix, Math.max(weight, 0)).build());
            }
            return lp.getGroupManager().saveGroup(g).thenApply(v -> g);
        });
    }

    public CompletableFuture<Void> deleteGroup(Group g) {
        return lp.getGroupManager().deleteGroup(g);
    }

    public CompletableFuture<Void> modifyGroup(Group g, java.util.function.Consumer<Group> action) {
        return lp.getGroupManager().modifyGroup(g.getName(), action);
    }

    private static <T extends Node> void setSingle(PermissionHolder h, NodeType<T> type, Node node) {
        h.data().clear(ImmutableContextSet.empty(), type::matches);
        h.data().add(node);
    }

    /** Prefixo atual (maior prioridade, sem contexto) — ou null. */
    public String prefixOf(Group g) {
        return g.getCachedData().getMetaData(QueryOptions.nonContextual()).getPrefix();
    }

    public String suffixOf(Group g) {
        return g.getCachedData().getMetaData(QueryOptions.nonContextual()).getSuffix();
    }

    public int prefixPriority(Group g) {
        return g.getNodes(NodeType.PREFIX).stream().mapToInt(PrefixNode::getPriority).max().orElse(g.getWeight().orElse(0));
    }

    /** Define meta básica do grupo (prefixo/sufixo/peso/nome de exibição). Strings vazias removem. */
    public CompletableFuture<Void> setMeta(Group g, String prefix, String suffix, int weight, int priority, String displayName) {
        return modifyGroup(g, grp -> {
            grp.data().clear(ImmutableContextSet.empty(), NodeType.PREFIX::matches);
            if (prefix != null && !prefix.isEmpty()) grp.data().add(PrefixNode.builder(prefix, priority).build());
            grp.data().clear(ImmutableContextSet.empty(), NodeType.SUFFIX::matches);
            if (suffix != null && !suffix.isEmpty()) grp.data().add(SuffixNode.builder(suffix, priority).build());
            grp.data().clear(ImmutableContextSet.empty(), NodeType.WEIGHT::matches);
            if (weight != 0) grp.data().add(WeightNode.builder(weight).build());
            grp.data().clear(ImmutableContextSet.empty(), NodeType.DISPLAY_NAME::matches);
            if (displayName != null && !displayName.isBlank() && !displayName.equalsIgnoreCase(grp.getName())) {
                grp.data().add(DisplayNameNode.builder(displayName).build());
            }
        });
    }

    public static String displayName(Group g) {
        String d = g.getDisplayName();
        return d == null || d.isBlank() ? g.getName() : d;
    }

    public List<InheritanceNode> parents(PermissionHolder h) {
        return new ArrayList<>(h.getNodes(NodeType.INHERITANCE));
    }

    public List<PermissionNode> permissions(PermissionHolder h) {
        List<PermissionNode> l = new ArrayList<>(h.getNodes(NodeType.PERMISSION));
        l.sort(Comparator.comparing(PermissionNode::getPermission));
        return l;
    }

    // ======================================================= nós genéricos

    public static ImmutableContextSet parseContext(String raw) {
        ImmutableContextSet.Builder b = ImmutableContextSet.builder();
        if (raw == null) return b.build();
        for (String part : raw.split("[,;\\s]+")) {
            if (part.isBlank()) continue;
            int i = part.indexOf('=');
            if (i <= 0 || i == part.length() - 1) throw new IllegalArgumentException("Contexto inválido: " + part + " (use chave=valor, ex.: world=world_nether)");
            b.add(part.substring(0, i).trim().toLowerCase(Locale.ROOT), part.substring(i + 1).trim());
        }
        return b.build();
    }

    public static String formatContext(ImmutableContextSet set) {
        if (set == null || set.isEmpty()) return "global";
        return set.toSet().stream().map(c -> c.getKey() + "=" + c.getValue()).collect(Collectors.joining(", "));
    }

    public static PermissionNode permissionNode(String perm, boolean value, ImmutableContextSet ctx, Duration expiry) {
        var b = PermissionNode.builder(perm).value(value).context(ctx);
        if (expiry != null) b.expiry(expiry);
        return b.build();
    }

    public static InheritanceNode inheritanceNode(String group, ImmutableContextSet ctx, Duration expiry) {
        var b = InheritanceNode.builder(group.toLowerCase(Locale.ROOT)).context(ctx);
        if (expiry != null) b.expiry(expiry);
        return b.build();
    }

    /** Adiciona/atualiza uma permissão (substitui o mesmo nó com valor oposto no mesmo contexto). */
    public static DataMutateResult setPermission(PermissionHolder h, String perm, boolean value, ImmutableContextSet ctx, Duration expiry) {
        h.data().clear(ctx, n -> n instanceof PermissionNode pn && pn.getPermission().equalsIgnoreCase(perm));
        return h.data().add(permissionNode(perm, value, ctx, expiry));
    }

    /** Remove todos os nós da permissão (qualquer valor/expiração) no contexto informado. */
    public static void unsetPermission(PermissionHolder h, String perm, ImmutableContextSet ctx) {
        h.data().clear(ctx, n -> n instanceof PermissionNode pn && pn.getPermission().equalsIgnoreCase(perm));
    }

    public static void removeNode(PermissionHolder h, Node node) {
        h.data().remove(node);
    }

    /** Inverte true/false de um nó, preservando contexto e expiração. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void toggleNode(PermissionHolder h, Node node) {
        h.data().remove(node);
        NodeBuilder b = node.toBuilder();
        b.value(!node.getValue());
        h.data().add(b.build());
    }

    // ============================================================ usuários

    /** Carrega um usuário por nome ou UUID (online ou offline). Completa com null se não existir. */
    public CompletableFuture<User> loadUser(String nameOrUuid) {
        String q = nameOrUuid.trim();
        UUID uuid = null;
        try {
            uuid = UUID.fromString(q);
        } catch (IllegalArgumentException ignored) {
            // não é UUID
        }
        if (uuid != null) return lp.getUserManager().loadUser(uuid);
        org.bukkit.entity.Player online = Bukkit.getPlayerExact(q);
        if (online != null) return lp.getUserManager().loadUser(online.getUniqueId());
        return lp.getUserManager().lookupUniqueId(q).thenCompose(id -> {
            if (id == null) {
                OfflinePlayer op = Bukkit.getOfflinePlayerIfCached(q);
                if (op == null) return CompletableFuture.completedFuture(null);
                id = op.getUniqueId();
            }
            return lp.getUserManager().loadUser(id);
        });
    }

    public CompletableFuture<User> loadUser(UUID id) {
        return lp.getUserManager().loadUser(id);
    }

    public CompletableFuture<Void> modifyUser(UUID id, java.util.function.Consumer<User> action) {
        return lp.getUserManager().modifyUser(id, action);
    }

    public static String userName(User u) {
        String n = u.getUsername();
        if (n != null) return n;
        OfflinePlayer op = Bukkit.getOfflinePlayer(u.getUniqueId());
        return op.getName() != null ? op.getName() : u.getUniqueId().toString();
    }

    public CompletableFuture<Map<UUID, Collection<InheritanceNode>>> members(String group) {
        return lp.getUserManager().searchAll(NodeMatcher.key(InheritanceNode.builder(group).build()));
    }

    public CompletableFuture<String> lookupName(UUID id) {
        org.bukkit.entity.Player p = Bukkit.getPlayer(id);
        if (p != null) return CompletableFuture.completedFuture(p.getName());
        return lp.getUserManager().lookupUsername(id).thenApply(n -> n == null ? id.toString().substring(0, 8) : n);
    }

    public QueryOptions queryOptions(User u) {
        return lp.getContextManager().getQueryOptions(u).orElse(lp.getContextManager().getStaticQueryOptions());
    }

    // ========================================================= rastreador

    /** Resultado do rastreamento de uma permissão em um holder. */
    public record Trace(String holder, String holderType, Tristate value, String origin, boolean inherited, String context, String expiry) {}

    /** De onde vem a permissão para este holder (grupo: sem contexto; usuário: contexto atual). */
    public Trace trace(PermissionHolder h, String perm, QueryOptions qo) {
        CachedPermissionData data = h.getCachedData().getPermissionData(qo);
        Result<Tristate, Node> r = data.queryPermission(perm);
        Node node = r.node();
        String origin = h.getFriendlyName();
        boolean inherited = false;
        String ctx = "global";
        String expiry = null;
        if (node != null) {
            InheritanceOriginMetadata meta = node.getMetadata(InheritanceOriginMetadata.KEY).orElse(null);
            if (meta != null) {
                origin = meta.getOrigin().getName();
                inherited = !meta.getOrigin().equals(h.getIdentifier());
            }
            ctx = formatContext(node.getContexts());
            if (node.hasExpiry()) expiry = dev.lpextras.util.Durations.until(node.getExpiry());
            if (!node.getKey().equalsIgnoreCase(perm) && !inherited) origin = origin + " (via " + node.getKey() + ")";
            else if (!node.getKey().equalsIgnoreCase(perm)) origin = origin + " (via " + node.getKey() + ")";
        }
        String type = h instanceof Group ? "grupo" : "jogador";
        String name = h instanceof Group g ? g.getName() : (h instanceof User u ? userName(u) : h.getFriendlyName());
        return new Trace(name, type, r.result(), node == null ? "-" : origin, inherited, ctx, expiry);
    }

    /** Rastreia a permissão em todos os grupos. */
    public List<Trace> traceGroups(String perm) {
        List<Trace> out = new ArrayList<>();
        for (Group g : groups()) out.add(trace(g, perm, QueryOptions.nonContextual()));
        return out;
    }

    /** Usuários com a permissão definida diretamente (nó individual). */
    public CompletableFuture<Map<UUID, Collection<Node>>> usersWithNode(String perm) {
        return lp.getUserManager().searchAll(NodeMatcher.key(perm));
    }

    public CompletableFuture<Map<UUID, Collection<Node>>> usersWithPrefix(String prefix) {
        return lp.getUserManager().searchAll(NodeMatcher.keyStartsWith(prefix));
    }

    /** Grupos com nós cujo nome começa com o prefixo. */
    public Map<Group, List<PermissionNode>> groupsWithPrefix(String prefix) {
        Map<Group, List<PermissionNode>> out = new LinkedHashMap<>();
        String p = prefix.toLowerCase(Locale.ROOT);
        for (Group g : groups()) {
            List<PermissionNode> l = new ArrayList<>();
            for (PermissionNode n : g.getNodes(NodeType.PERMISSION)) if (n.getPermission().toLowerCase(Locale.ROOT).startsWith(p)) l.add(n);
            if (!l.isEmpty()) out.put(g, l);
        }
        return out;
    }

    /** Permissões declaradas por um plugin (plugin.yml) + heurística "nomeplugin.". */
    public Set<String> pluginPermissions(Plugin plugin) {
        Set<String> s = new HashSet<>();
        for (Permission p : plugin.getDescription().getPermissions()) s.add(p.getName().toLowerCase(Locale.ROOT));
        return s;
    }

    public Map<Group, List<PermissionNode>> groupsWithPlugin(Plugin plugin) {
        Set<String> declared = pluginPermissions(plugin);
        String pre = plugin.getName().toLowerCase(Locale.ROOT) + ".";
        Map<Group, List<PermissionNode>> out = new LinkedHashMap<>();
        for (Group g : groups()) {
            List<PermissionNode> l = new ArrayList<>();
            for (PermissionNode n : g.getNodes(NodeType.PERMISSION)) {
                String k = n.getPermission().toLowerCase(Locale.ROOT);
                if (declared.contains(k) || k.startsWith(pre)) l.add(n);
            }
            if (!l.isEmpty()) out.put(g, l);
        }
        return out;
    }

    /** Achado da análise (conflito, duplicata...). */
    public record Finding(String group, String permission, String detail) {}

    private List<Group> ancestors(Group g) {
        List<Group> l = new ArrayList<>(g.getInheritedGroups(QueryOptions.nonContextual()));
        l.removeIf(x -> x.getName().equals(g.getName()));
        return l;
    }

    /**
     * Conflitos: (1) mesma permissão true e false no mesmo grupo (contextos diferentes);
     * (2) grupo define o valor oposto ao de um grupo que ele herda (sobrescrita).
     */
    public List<Finding> conflicts() {
        List<Finding> out = new ArrayList<>();
        for (Group g : groups()) {
            Map<String, Set<Boolean>> own = new HashMap<>();
            for (PermissionNode n : g.getNodes(NodeType.PERMISSION)) own.computeIfAbsent(n.getPermission().toLowerCase(Locale.ROOT), k -> new HashSet<>()).add(n.getValue());
            for (Map.Entry<String, Set<Boolean>> e : own.entrySet()) {
                if (e.getValue().size() > 1) out.add(new Finding(g.getName(), e.getKey(), "true e false no mesmo grupo (contextos diferentes)"));
            }
            for (Group a : ancestors(g)) {
                for (PermissionNode n : a.getNodes(NodeType.PERMISSION)) {
                    Set<Boolean> mine = own.get(n.getPermission().toLowerCase(Locale.ROOT));
                    if (mine != null && mine.contains(!n.getValue())) {
                        out.add(new Finding(g.getName(), n.getPermission(), "sobrescreve " + a.getName() + " (" + n.getValue() + " → " + !n.getValue() + ")"));
                    }
                }
            }
        }
        return out;
    }

    /** Duplicadas/redundantes: o grupo define algo que já herda com o mesmo valor e contexto. */
    public List<Finding> duplicates() {
        List<Finding> out = new ArrayList<>();
        for (Group g : groups()) {
            List<PermissionNode> own = new ArrayList<>(g.getNodes(NodeType.PERMISSION));
            for (Group a : ancestors(g)) {
                for (PermissionNode n : a.getNodes(NodeType.PERMISSION)) {
                    for (PermissionNode m : own) {
                        if (m.getPermission().equalsIgnoreCase(n.getPermission()) && m.getValue() == n.getValue()
                                && m.getContexts().equals(n.getContexts()) && !m.hasExpiry()) {
                            out.add(new Finding(g.getName(), m.getPermission(), "redundante: já herdada de " + a.getName()));
                        }
                    }
                }
            }
        }
        return out;
    }

    public List<Finding> denied() {
        List<Finding> out = new ArrayList<>();
        for (Group g : groups()) for (PermissionNode n : g.getNodes(NodeType.PERMISSION)) {
            if (!n.getValue()) out.add(new Finding(g.getName(), n.getPermission(), formatContext(n.getContexts())));
        }
        return out;
    }

    /** Permissões dos grupos que nenhum plugin registra (podem estar sem uso — verificação heurística). */
    public List<Finding> unregistered() {
        List<Finding> out = new ArrayList<>();
        for (Group g : groups()) for (PermissionNode n : g.getNodes(NodeType.PERMISSION)) {
            String k = n.getPermission();
            if (k.contains("*") || k.startsWith("group.") || k.startsWith("luckperms.")) continue;
            if (Bukkit.getPluginManager().getPermission(k) == null) {
                String root = k.contains(".") ? k.substring(0, k.indexOf('.')) : k;
                boolean pluginExists = false;
                for (Plugin p : Bukkit.getPluginManager().getPlugins()) {
                    if (p.getName().equalsIgnoreCase(root)) {
                        pluginExists = true;
                        break;
                    }
                }
                out.add(new Finding(g.getName(), k, pluginExists ? "não registrada (plugin " + root + " existe)" : "nenhum plugin \"" + root + "\" instalado"));
            }
        }
        return out;
    }
}
