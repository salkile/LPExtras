package dev.lpextras.engine;

import com.destroystokyo.paper.profile.PlayerProfile;
import dev.lpextras.LPExtrasPlugin;
import dev.lpextras.Settings;
import dev.lpextras.util.Text;
import dev.lpextras.visual.TagRenderer;
import dev.lpextras.visual.VisualProfile;
import net.kyori.adventure.text.Component;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.model.user.User;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Motor visual: um único task por tick que atualiza todos os rigs.
 * - Só anima jogadores com observadores por perto.
 * - Reutiliza as entidades (só recria ao trocar de mundo/perfil).
 * - Texto e transformações têm intervalos próprios e só são enviados quando mudam.
 * - Um único relógio (amostrado 1x por tick) e um cache de frames compartilhado alimentam a tag acima
 *   da cabeça, o TAB, o chat e os placeholders — tudo sincronizado e calculado uma vez por grupo.
 * - O ciclo de cores é baseado no relógio global (nunca reinicia).
 */
public final class AnimationEngine {

    private static final String HIDE_TEAM = "lpx_hide";

    private final LPExtrasPlugin plugin;
    private final NamespacedKey rigKey;
    private final NamespacedKey optOutKey;
    private final Map<UUID, Rig> rigs = new HashMap<>();
    private final Map<UUID, Rig> previews = new HashMap<>();
    /** Perfil ativo de cada jogador online (lido também pelo chat assíncrono e PlaceholderAPI). */
    private final Map<UUID, Active> active = new ConcurrentHashMap<>();
    private final Set<UUID> optOut = ConcurrentHashMap.newKeySet();
    private final Map<String, PlayerProfile> heads = new ConcurrentHashMap<>();
    private final Set<String> headsLoading = ConcurrentHashMap.newKeySet();
    private BukkitTask task;
    private long tick;
    private long lastTickNanos;
    private double avgTickNanos;
    private double avgCpuNanos;
    private static final java.lang.management.ThreadMXBean THREADS = java.lang.management.ManagementFactory.getThreadMXBean();
    private static final boolean CPU_TIME = THREADS.isCurrentThreadCpuTimeSupported();
    private long peakNanos, peakWindow;
    private long shownPeakNanos;
    private boolean tablistBlocked;
    private final FrameCache frames = new FrameCache(this);
    /** Relógio único das animações (ms), atualizado no início de cada tick. */
    private volatile long clock;
    /** Último nome enviado para a lista TAB de cada jogador (só reenvia quando muda). */
    private final Map<UUID, Component> lastList = new HashMap<>();
    private int tabCursor;
    private long tabUpdates;

    /** Perfil ativo de um jogador. */
    public record Active(String group, VisualProfile profile, String tagText) {}

    public AnimationEngine(LPExtrasPlugin plugin) {
        this.plugin = plugin;
        this.rigKey = new NamespacedKey(plugin, "rig");
        this.optOutKey = new NamespacedKey(plugin, "effects_off");
    }

    public Settings settings() {
        return plugin.settings();
    }

    public Plugin plugin() {
        return plugin;
    }

    NamespacedKey rigKey() {
        return rigKey;
    }

    public void start() {
        cleanupOrphans();
        tablistBlocked = settings().compatTablistWithTab && Bukkit.getPluginManager().getPlugin("TAB") != null;
        for (Player p : Bukkit.getOnlinePlayers()) loadOptOut(p);
        refreshAll();
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tickAll, 1L, 1L);
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        for (Rig r : rigs.values()) r.destroy();
        for (Rig r : previews.values()) r.destroy();
        rigs.clear();
        previews.clear();
        for (UUID id : active.keySet()) {
            Player p = Bukkit.getPlayer(id);
            if (p != null && !tablistBlocked && settings().tablistEnabled) p.playerListName(null);
        }
        active.clear();
        lastList.clear();
        Team t = hideTeam(false);
        if (t != null) t.unregister();
    }

    /** Remove entidades deixadas por um crash/reload anterior. */
    public void cleanupOrphans() {
        int removed = 0;
        for (World w : Bukkit.getWorlds()) {
            for (Display d : w.getEntitiesByClass(Display.class)) {
                if (d.getPersistentDataContainer().has(rigKey, PersistentDataType.BYTE)) {
                    d.remove();
                    removed++;
                }
            }
        }
        if (removed > 0) plugin.getLogger().info("Removidas " + removed + " entidades órfãs de exibição.");
    }

    // ------------------------------------------------------------- tick

    private void tickAll() {
        long cpuStart = CPU_TIME ? THREADS.getCurrentThreadCpuTime() : 0;
        long start = System.nanoTime();
        tick++;
        long now = System.currentTimeMillis();
        clock = now;
        frames.advance();
        Iterator<Map.Entry<UUID, Rig>> it = rigs.entrySet().iterator();
        while (it.hasNext()) {
            Rig r = it.next().getValue();
            if (!r.tick(tick, now)) it.remove();
        }
        Iterator<Map.Entry<UUID, Rig>> pit = previews.entrySet().iterator();
        while (pit.hasNext()) {
            Rig r = pit.next().getValue();
            if (!r.tick(tick, now)) pit.remove();
        }
        Settings s = settings();
        if (s.tablistEnabled && !tablistBlocked && tick % s.tablistInterval == 0) updateTablist(now);
        lastTickNanos = System.nanoTime() - start;
        if (CPU_TIME) {
            long cpu = THREADS.getCurrentThreadCpuTime() - cpuStart;
            avgCpuNanos = avgCpuNanos == 0 ? cpu : avgCpuNanos * 0.98 + cpu * 0.02;
        }
        avgTickNanos = avgTickNanos == 0 ? lastTickNanos : avgTickNanos * 0.98 + lastTickNanos * 0.02;
        peakWindow = Math.max(peakWindow, lastTickNanos);
        if (tick % 100 == 0) {
            shownPeakNanos = peakWindow;
            peakWindow = 0;
        }
    }

    /**
     * Lista TAB nativa (sem o plugin TAB). Cada frame é quantizado (tablist.frames-per-cycle) e só é
     * enviado quando muda; há também um teto de pacotes por segundo para servidores grandes (cada troca
     * de nome vai para todos os jogadores online).
     */
    private void updateTablist(long now) {
        Settings s = settings();
        int online = Math.max(1, Bukkit.getOnlinePlayers().size());
        int n = active.size();
        if (n == 0) return;
        // orçamento de trocas neste ciclo = pacotes/s permitidos * (intervalo em s) / receptores
        int budget = Math.max(1, (int) (s.tablistMaxPackets * (s.tablistInterval / 20.0) / online));
        List<UUID> ids = new ArrayList<>(active.keySet());
        int start = tabCursor % ids.size();
        int sent = 0;
        for (int k = 0; k < ids.size() && sent < budget; k++) {
            UUID id = ids.get((start + k) % ids.size());
            Active a = active.get(id);
            Player p = Bukkit.getPlayer(id);
            if (a == null || p == null) continue;
            Component c = frames.line(s.tablistFormat, a.profile().tag, a.tagText(), p.getName(),
                    tabNow(a.profile().tag, now), s.tablistReadable);
            if (c.equals(lastList.get(id))) continue;
            p.playerListName(c);
            lastList.put(id, c);
            sent++;
            tabUpdates++;
            tabCursor = start + k + 1;
        }
    }

    /**
     * Instante quantizado para saídas "de lista" (TAB nativo, plugin TAB via placeholder): o ciclo de
     * cores é dividido em tablist.frames-per-cycle quadros (no máximo 10 por segundo). Assim a animação
     * continua fluida, mas o texto só muda — e só gera pacote — quando o quadro muda.
     */
    public long tabNow(dev.lpextras.visual.TagStyle style, long now) {
        if (style.mode == dev.lpextras.visual.GradientMode.STATIC) return 0;
        // Duração do quadro arredondada para múltiplo de 50 ms (1 tick): o TAB lê o placeholder a cada
        // 50 ms, então cada quadro fica na tela sempre o mesmo tempo (sem alternar 100/200 ms = "travado").
        long raw = Math.round(style.cycle * 1000.0 / settings().tablistFramesPerCycle / 50.0) * 50L;
        long frame = Math.max(100L, raw);
        return now - Math.floorMod(now, frame);
    }

    /** Relógio único das animações (o mesmo para tag, TAB, chat e placeholders). */
    public long now() {
        long c = clock;
        return c == 0 ? System.currentTimeMillis() : c;
    }

    public FrameCache frames() {
        return frames;
    }

    public long tabUpdates() {
        return tabUpdates;
    }

    /** Um observador passou a rastrear uma entidade: se for um jogador com tag (ou parte dela), religa a montagem. */
    public void onTrack(Player viewer, Entity tracked) {
        if (!ClientMount.available()) return;
        Rig r = null;
        if (tracked instanceof Player owner) {
            r = rigs.get(owner.getUniqueId());
        } else if (tracked instanceof Display && isRigEntity(tracked)) {
            for (Rig x : rigs.values()) {
                if (x.owns(tracked)) {
                    r = x;
                    break;
                }
            }
        }
        if (r == null) return;
        final Rig rig = r;
        // no próximo tick o jogador e as entidades da tag já existem no cliente
        dev.lpextras.util.Sched.later(1L, () -> {
            if (rigs.containsValue(rig) && viewer.isOnline()) rig.remount(viewer);
        });
    }

    /** Os passageiros reais do jogador mudaram (outro plugin): reenvia a lista completa. */
    public void onPassengersChanged(Player owner) {
        Rig r = rigs.get(owner.getUniqueId());
        if (r != null) dev.lpextras.util.Sched.later(1L, r::remountAll);
    }

    // --------------------------------------------------- perfis/jogadores

    /** Determina o perfil visual do jogador a partir dos grupos do LuckPerms e (re)cria o rig se mudou. */
    public void refresh(Player p) {
        refresh(p, false);
    }

    public void refresh(Player p, boolean force) {
        if (!p.isOnline()) return;
        Active a = resolve(p);
        Active old = a == null ? active.remove(p.getUniqueId()) : active.put(p.getUniqueId(), a);
        if (a == null && old != null && settings().tablistEnabled && !tablistBlocked) p.playerListName(null);
        if (a == null || old == null || old.profile() != a.profile() || !old.tagText().equals(a.tagText())) lastList.remove(p.getUniqueId());

        Settings s = settings();
        Rig rig = rigs.get(p.getUniqueId());
        Settings.NametagMode mode = effectiveMode();
        boolean want = s.visualEnabled && a != null && (mode != Settings.NametagMode.OFF || !a.profile().effects.isEmpty());
        if (!want) {
            if (rig != null) {
                rig.destroy();
                rigs.remove(p.getUniqueId());
            }
            setHidden(p, false);
            return;
        }
        if (!force && rig != null && rig.profile == a.profile() && rig.tagText.equals(a.tagText()) && rig.mode == mode) {
            return;
        }
        if (rig != null) rig.destroy();
        double offset = mode == Settings.NametagMode.REPLACE ? s.replaceOffset : s.aboveOffset;
        Rig r = new Rig(this, new Anchor.PlayerAnchor(p, offset, s.hideWhenSneaking), a.profile(), a.tagText(), p.getName(), mode);
        rigs.put(p.getUniqueId(), r);
        setHidden(p, mode == Settings.NametagMode.REPLACE);
    }

    public void refreshAll() {
        refreshAll(false);
    }

    public void refreshAll(boolean force) {
        for (Player p : Bukkit.getOnlinePlayers()) refresh(p, force);
    }

    public void remove(Player p) {
        Rig r = rigs.remove(p.getUniqueId());
        if (r != null) r.destroy();
        Rig pr = previews.remove(p.getUniqueId());
        if (pr != null) pr.destroy();
        active.remove(p.getUniqueId());
        lastList.remove(p.getUniqueId());
        setHidden(p, false);
    }

    /** Modo de nametag efetivo (considera compatibilidade com o plugin TAB). */
    public Settings.NametagMode effectiveMode() {
        Settings s = settings();
        if (s.nametagMode == Settings.NametagMode.REPLACE && s.compatForceAboveWithTab
                && Bukkit.getPluginManager().getPlugin("TAB") != null) {
            return Settings.NametagMode.ABOVE;
        }
        return s.nametagMode;
    }

    private Active resolve(Player p) {
        User user = plugin.lp().api().getUserManager().getUser(p.getUniqueId());
        if (user == null) return null;
        VisualProfile profile = null;
        String groupName = null;
        if (settings().groupSelection == Settings.GroupSelection.PRIMARY) {
            groupName = user.getPrimaryGroup();
            VisualProfile vp = plugin.profiles().get(groupName);
            if (vp != null && vp.enabled) profile = vp;
        } else {
            List<Group> groups = new ArrayList<>(user.getInheritedGroups(user.getQueryOptions()));
            // maior peso primeiro; em empate, "default" sempre por último (grupos sem peso configurado
            // não devem perder para o grupo padrão)
            groups.sort(Comparator.comparingInt((Group g) -> g.getWeight().orElse(0)).reversed()
                    .thenComparing(g -> g.getName().equalsIgnoreCase("default")));
            for (Group g : groups) {
                VisualProfile vp = plugin.profiles().get(g.getName());
                if (vp != null && vp.enabled) {
                    profile = vp;
                    groupName = g.getName();
                    break;
                }
            }
        }
        if (profile == null) return null;
        String text = profile.tag.text;
        if (text == null || text.isBlank()) {
            Group g = plugin.lp().api().getGroupManager().getGroup(groupName);
            String prefix = g == null ? null : plugin.lp().prefixOf(g);
            text = prefix == null ? groupName.toUpperCase(java.util.Locale.ROOT) : Text.stripLp(prefix);
        }
        return new Active(groupName, profile, text);
    }

    public Active active(UUID id) {
        return active.get(id);
    }

    // ----------------------------------------------------- pré-visualização

    /** Mostra a tag/efeitos de um perfil na frente do jogador, visível só para ele. */
    public void preview(Player viewer, VisualProfile profile, String tagText) {
        Rig old = previews.remove(viewer.getUniqueId());
        if (old != null) old.destroy();
        Location eye = viewer.getEyeLocation();
        org.bukkit.util.Vector dir = eye.getDirection().setY(0);
        if (dir.lengthSquared() < 1.0E-4) dir = new org.bukkit.util.Vector(0, 0, 1);
        dir.normalize().multiply(2.6);
        Location at = eye.clone().add(dir).add(0, -0.35, 0);
        long expires = System.currentTimeMillis() + settings().previewSeconds * 1000L;
        Settings.NametagMode mode = effectiveMode() == Settings.NametagMode.OFF ? Settings.NametagMode.ABOVE : effectiveMode();
        Rig r = new Rig(this, new Anchor.FixedAnchor(at, viewer, expires), profile, tagText, viewer.getName(), mode);
        previews.put(viewer.getUniqueId(), r);
        // também mostra no chat
        Component[] parts = TagRenderer.renderTagAndName(profile.tag, tagText, viewer.getName(), System.currentTimeMillis());
        viewer.sendMessage(Text.mm("<gray>Pré-visualização (" + settings().previewSeconds + "s): </gray>").append(formatLine(settings().nametagFormat, parts[0], parts[1])));
    }

    /** Cria um rig sem observador (animação forçada) — usado pelo autoteste. */
    public Rig headless(VisualProfile profile, Location at, String tagText, int seconds) {
        Rig r = new Rig(this, new Anchor.FixedAnchor(at, null, System.currentTimeMillis() + seconds * 1000L), profile, tagText, "SelfTest", Settings.NametagMode.ABOVE);
        previews.put(UUID.randomUUID(), r);
        return r;
    }

    // ------------------------------------------------------------- formatação

    public Component formatLine(String format, Component tag, Component name) {
        return FrameCache.format(format, tag, name);
    }

    public Component renderLine(String format, Active a, String name, long now) {
        return frames.line(format, a.profile().tag, a.tagText(), name, now, false);
    }

    // ------------------------------------------------------------- opt-out

    public boolean isOptedOut(UUID id) {
        return optOut.contains(id);
    }

    public void loadOptOut(Player p) {
        Byte b = p.getPersistentDataContainer().get(optOutKey, PersistentDataType.BYTE);
        if (b != null && b == 1) optOut.add(p.getUniqueId());
        else optOut.remove(p.getUniqueId());
    }

    /** Alterna se o jogador vê os efeitos dos outros. @return novo estado (true = vendo). */
    public boolean toggleOptOut(Player p) {
        boolean nowOff = !optOut.contains(p.getUniqueId());
        if (nowOff) {
            optOut.add(p.getUniqueId());
            p.getPersistentDataContainer().set(optOutKey, PersistentDataType.BYTE, (byte) 1);
        } else {
            optOut.remove(p.getUniqueId());
            p.getPersistentDataContainer().remove(optOutKey);
        }
        resyncViewers();
        return !nowOff;
    }

    /** Recalcula imediatamente quem vê cada rig (entrada de jogador, vanish, opt-out...). */
    public void resyncViewers() {
        for (Rig r : rigs.values()) {
            if (r.anchor.valid() && r.anchor.visible()) r.syncViewers(r.anchor.base());
        }
    }

    // -------------------------------------------------------- nametag vanilla

    private Team hideTeam(boolean create) {
        Scoreboard sb = Bukkit.getScoreboardManager().getMainScoreboard();
        Team t = sb.getTeam(HIDE_TEAM);
        if (t == null && create) {
            t = sb.registerNewTeam(HIDE_TEAM);
            t.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.NEVER);
        }
        return t;
    }

    private void setHidden(Player p, boolean hidden) {
        Team t = hideTeam(hidden);
        if (t == null) return;
        if (hidden) {
            if (!t.hasEntry(p.getName())) t.addEntry(p.getName());
        } else if (t.hasEntry(p.getName())) {
            t.removeEntry(p.getName());
        }
    }

    // ----------------------------------------------------------------- heads

    /** Perfil de cabeça (com textura) por nome — carregado de forma assíncrona e cacheado. */
    PlayerProfile headProfile(String name) {
        PlayerProfile cached = heads.get(name.toLowerCase(java.util.Locale.ROOT));
        if (cached != null) return cached;
        if (headsLoading.add(name.toLowerCase(java.util.Locale.ROOT))) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
                PlayerProfile pp = Bukkit.createProfile(name);
                try {
                    pp.complete(true);
                } catch (Exception ignored) {
                    // sem internet / nome inválido
                }
                heads.put(name.toLowerCase(java.util.Locale.ROOT), pp);
                Bukkit.getScheduler().runTask(plugin, () -> refreshAll(true));
            });
        }
        return null;
    }

    // ----------------------------------------------------------------- debug

    public int rigCount() {
        return rigs.size();
    }

    public int previewCount() {
        return previews.size();
    }

    public int entityCount() {
        int n = 0;
        for (Rig r : rigs.values()) n += r.entityCount();
        for (Rig r : previews.values()) n += r.entityCount();
        return n;
    }

    public int animatedCount() {
        int n = 0;
        for (Rig r : rigs.values()) if (r.viewerCount() > 0) n++;
        return n;
    }

    /** Média móvel exponencial (~50 ticks) do custo do motor por tick. */
    public double avgTickMillis() {
        return avgTickNanos / 1_000_000.0;
    }

    /** Média do tempo de CPU da thread principal gasto pelo motor por tick (-1 se a JVM não suporta). */
    public double avgCpuMillis() {
        return CPU_TIME ? avgCpuNanos / 1_000_000.0 : -1;
    }

    /** Maior custo de tick nos últimos 100 ticks (5 s). */
    public double peakTickMillis() {
        return Math.max(shownPeakNanos, peakWindow) / 1_000_000.0;
    }

    public double lastTickMillis() {
        return lastTickNanos / 1_000_000.0;
    }

    public boolean tablistBlocked() {
        return tablistBlocked;
    }

    public long ticks() {
        return tick;
    }

    public Map<UUID, Rig> rigs() {
        return rigs;
    }

    /** Entidade pertence ao LPExtras? */
    public boolean isRigEntity(Entity e) {
        return e.getPersistentDataContainer().has(rigKey, PersistentDataType.BYTE);
    }
}
