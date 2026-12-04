package dev.lpextras.engine;

import dev.lpextras.Settings;
import dev.lpextras.util.Text;
import dev.lpextras.visual.EffectSpec;
import dev.lpextras.visual.EffectType;
import dev.lpextras.visual.MobCatalog;
import dev.lpextras.visual.MobSpec;
import dev.lpextras.visual.MovementFrame;
import dev.lpextras.visual.Movements;
import dev.lpextras.visual.TagRenderer;
import dev.lpextras.visual.VisualProfile;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Conjunto de entidades de exibição (Text/Item/Block Display) que formam a tag animada de um jogador
 * ou de uma pré-visualização.
 *
 * <p><b>Seguimento rígido:</b> para jogadores, as entidades são montadas no jogador apenas no cliente de
 * cada observador ({@link ClientMount}). O próprio cliente as posiciona a cada frame junto com o modelo
 * do jogador, como um nametag vanilla — sem atraso, balanço ou oscilação. No servidor elas continuam
 * livres (teleportes entre mundos, portais e /tp de outros plugins não são afetados) e só são
 * teleportadas de vez em quando para continuarem sendo rastreadas.</p>
 *
 * <p>As animações usam a interpolação de transformação nativa — o servidor só envia "keyframes", e só
 * quando algo muda.</p>
 */
public final class Rig {

    private static final double LINE_HEIGHT = 0.25;

    private final AnimationEngine engine;
    final Anchor anchor;
    final VisualProfile profile;
    final String tagText;
    final String name;
    final Settings.NametagMode mode;
    private final UUID ownerId;

    private TextDisplay tagEntity;
    private final List<Fx> fx = new ArrayList<>();
    /** Mobs visuais (entidades virtuais renderizadas por pacotes). */
    private final List<MobRender> mobs = new ArrayList<>();
    private World world;
    private boolean spawned;
    private boolean dimmed;
    private final Set<UUID> shownTo = new HashSet<>();
    private List<Player> viewers = List.of();
    /** Montado no jogador (no cliente dos observadores)? */
    private boolean mounted;
    /** IDs das entidades montadas. */
    private int[] mountIds = new int[0];
    /** Última posição das entidades no servidor (modo montado). */
    private Location serverPos;
    /** Último ponto de montagem calculado (para detectar quando o dono parou de andar). */
    private Location lastTarget;
    /**
     * Interpolação de teleporte (ticks) das entidades MONTADAS. Precisa ser &gt;= 1: com 0, o cliente
     * trata cada sincronização de posição do servidor com {@code snapTo}, que também redefine a
     * posição "anterior" usada na renderização — a tag aparece por 1 frame na posição do servidor e
     * volta para a cabeça (glitch a cada ~3 s parado e a cada reposicionamento andando). Com &gt;= 1 o
     * cliente só interpola, e a montagem recoloca a entidade na cabeça no mesmo tick: nenhum salto.
     */
    static final int MOUNTED_TELEPORT_SMOOTHING = 3;
    private final MovementFrame frame = new MovementFrame();
    private Component lastTagText;
    private double halfWidth;
    private int entityCount;
    /** Contadores (debug/autoteste). */
    long transformUpdates;
    long textUpdates;
    long teleports;

    private static final class Fx {
        final EffectSpec spec;
        final double dist;
        final List<Display> entities = new ArrayList<>();
        final List<Location> lastPos = new ArrayList<>();
        int[] lastInterp;
        int[] lastAlpha;
        TextColor lastColor;
        boolean initialized;
        private final boolean animated;

        Fx(EffectSpec spec, double dist) {
            this.spec = spec;
            this.dist = dist;
            this.animated = !"STATIC".equals(spec.movement) || spec.spin != 0;
        }

        /** O efeito muda com o tempo? (STATIC sem giro só precisa de uma transformação) */
        boolean animated() {
            return animated;
        }
    }

    Rig(AnimationEngine engine, Anchor anchor, VisualProfile profile, String tagText, String name, Settings.NametagMode mode) {
        this.engine = engine;
        this.anchor = anchor;
        this.profile = profile;
        this.tagText = tagText == null ? "" : tagText;
        this.name = name == null ? "" : name;
        this.mode = mode;
        Player o = anchor.owner();
        this.ownerId = o == null ? null : o.getUniqueId();
        this.halfWidth = TagRenderer.halfWidth(profile.tag, mode == Settings.NametagMode.REPLACE ? this.tagText + " " + this.name : this.tagText);
    }

    public UUID ownerId() {
        return ownerId;
    }

    public int entityCount() {
        return spawned ? entityCount : 0;
    }

    public long transformUpdates() {
        return transformUpdates;
    }

    public long textUpdates() {
        return textUpdates;
    }

    public long teleports() {
        return teleports;
    }

    public int viewerCount() {
        return viewers.size();
    }

    /** As entidades estão montadas no jogador (seguimento rígido no cliente)? */
    public boolean isMounted() {
        return spawned && mounted;
    }

    public boolean isDimmed() {
        return dimmed;
    }

    /** @return false quando o rig deve ser descartado. */
    boolean tick(long tick, long now) {
        if (!anchor.valid()) {
            destroy();
            return false;
        }
        if (!anchor.visible()) {
            if (spawned) despawn();
            return true;
        }
        Settings s = engine.settings();
        Location base = anchor.base();
        if (!spawned || base.getWorld() != world || mounted != wantMount()) {
            despawn();
            spawn(base, now);
            syncViewers(base);
        } else if (tick % 10 == 0) {
            if (entitiesLost()) {
                // removidas externamente (/kill, ClearLag, chunk descarregado): recria
                despawn();
                spawn(base, now);
            }
            syncViewers(base);
        }
        // segurança: reenvia o vínculo de montagem (caso o cliente tenha recriado o jogador, outro plugin
        // tenha mudado os passageiros reais, etc.). Pacote minúsculo, 1x a cada 2 s por observador.
        if (mounted && tick % 40 == 7) remountAll();

        boolean dim = anchor.dimmed();
        if (dim != dimmed) {
            dimmed = dim;
            float range = dim ? 0f : (float) (s.viewDistance / 64.0);
            if (tagEntity != null) tagEntity.setViewRange(range);
            for (Fx f : fx) for (Display d : f.entities) d.setViewRange(range);
        }

        boolean headless = anchor instanceof Anchor.FixedAnchor fa && fa.viewer() == null;
        if (viewers.isEmpty() && !headless) {
            // ninguém vê as entidades: só acompanha a posição de vez em quando
            if (tick % 10 == 0) follow(base, now, false);
            return true;
        }
        if (dimmed) {
            // escondido (agachado): só acompanha a posição, sem animar
            if (tick % 5 == 0) follow(base, now, false);
            return true;
        }
        boolean transform = tick % s.transformInterval == 0;
        follow(base, now, transform);
        // mobs visuais: sincronização por pacotes (posição/rotação/animação)
        for (MobRender mr : mobs) {
            if (!mr.isValid()) continue;
            mr.tick(tick, base);
        }
        if (tick % s.textInterval == 0) updateText(now);
        return true;
    }

    // ------------------------------------------------------------------ spawn

    private boolean entitiesLost() {
        if (tagEntity != null && !tagEntity.isValid()) return true;
        for (Fx f : fx) for (Display d : f.entities) if (!d.isValid()) return true;
        // mobs são entidades virtuais (não no mundo): gerenciados por MobRender, sem perda externa
        return false;
    }

    private void spawn(Location base, long now) {
        Settings s = engine.settings();
        world = base.getWorld();
        spawned = true;
        dimmed = false;
        lastTagText = null;
        entityCount = 0;
        mounted = wantMount();
        // montado: as entidades nascem exatamente no ponto onde o cliente vai montá-las (topo da cabeça),
        // para não haver nenhum deslocamento no primeiro frame
        Location at0 = serverTarget(base);
        serverPos = at0.clone();
        lastTarget = at0.clone();
        int budget = s.maxEntities;

        if (mode != Settings.NametagMode.OFF && !tagText.isEmpty()) {
            tagEntity = world.spawn(at0, TextDisplay.class, e -> {
                common(e, s);
                e.setAlignment(TextDisplay.TextAlignment.CENTER);
                e.setLineWidth(1000);
                e.setShadowed(s.shadow);
                e.setSeeThrough(s.seeThrough);
                e.setDefaultBackground(false);
                e.setBackgroundColor(Color.fromARGB(s.backgroundArgb));
                float sc = (float) profile.tag.scale;
                // montado: o cliente coloca a entidade no topo da cabeça; a altura extra vai na translação
                Vector3f t = new Vector3f(0, mounted ? (float) mountOffset() : 0f, 0);
                e.setTransformation(new Transformation(t, new Quaternionf(), new Vector3f(sc, sc, sc), new Quaternionf()));
                lastTagText = buildTagText(now);
                e.text(lastTagText);
            });
            budget--;
            entityCount++;
        }

        Location center = center(base);
        fx.clear();
        mobs.clear();
        for (EffectSpec spec : profile.effects) {
            if (!spec.enabled) continue;
            if (spec.type == EffectType.MOB) {
                // mob visual: entidade virtual, não conta no budget de Displays
                if (s.maxMobEntities > 0 && mobs.size() >= s.maxMobEntities) continue;
                MobRender mr = new MobRender(engine, spec, halfWidth);
                if (ownerId != null) mr.setOwner(ownerId);
                if (mr.create(mounted ? at0 : center)) {
                    mobs.add(mr);
                    entityCount++;
                }
                continue;
            }
            double dist = spec.distance > 0 ? spec.distance : Movements.autoDistance(spec.movement, halfWidth);
            Fx f = new Fx(spec, dist);
            for (int i = 0; i < spec.count && budget > 0; i++, budget--) {
                Movements.eval(spec.movement, phase(spec, now, i), dist, frame);
                Location at = mounted ? at0 : effectLocation(center, spec, frame);
                Display d = spawnEffect(at, spec, s, now);
                if (d != null) {
                    f.entities.add(d);
                    f.lastPos.add(at);
                    entityCount++;
                }
            }
            f.lastInterp = new int[f.entities.size()];
            java.util.Arrays.fill(f.lastInterp, s.transformInterval);
            f.lastAlpha = new int[f.entities.size()];
            java.util.Arrays.fill(f.lastAlpha, -1);
            fx.add(f);
        }
        rebuildMountIds();
    }

    /** Posição das entidades no servidor: no modo montado, o ponto exato de montagem do cliente. */
    private Location serverTarget(Location base) {
        if (mounted && anchor instanceof Anchor.PlayerAnchor pa) return pa.mountPoint();
        return base;
    }

    /** Usa a montagem no cliente? (só para jogadores, e só se o servidor suportar). */
    private boolean wantMount() {
        return anchor instanceof Anchor.PlayerAnchor && ClientMount.available();
    }

    /** Altura (blocos) da base da tag acima do topo da cabeça, no modo montado. */
    private double mountOffset() {
        return anchor instanceof Anchor.PlayerAnchor pa ? pa.offset() : 0;
    }

    private void rebuildMountIds() {
        if (!mounted) {
            mountIds = new int[0];
            return;
        }
        int n = tagEntity != null ? 1 : 0;
        for (Fx f : fx) n += f.entities.size();
        int[] ids = new int[n];
        int i = 0;
        if (tagEntity != null) ids[i++] = tagEntity.getEntityId();
        for (Fx f : fx) for (Display d : f.entities) ids[i++] = d.getEntityId();
        mountIds = ids;
    }

    /** A entidade faz parte deste rig? */
    boolean owns(org.bukkit.entity.Entity e) {
        if (tagEntity != null && tagEntity.equals(e)) return true;
        for (Fx f : fx) for (Display d : f.entities) if (d.equals(e)) return true;
        for (MobRender mr : mobs) if (mr.isValid() && mr.mobEntity() == e) return true;
        return false;
    }

    /** Reenvia o vínculo de montagem para um observador (entrou no alcance, respawn do dono...). */
    void remount(Player viewer) {
        if (!mounted) return;
        Player owner = anchor.owner();
        if (owner == null || !owner.isOnline()) return;
        if (mountIds.length > 0 && shownTo.contains(viewer.getUniqueId())) ClientMount.mount(viewer, owner, mountIds);
    }

    /** Reenvia o vínculo de montagem para todos os observadores. */
    void remountAll() {
        if (!mounted) return;
        Player owner = anchor.owner();
        if (owner == null || !owner.isOnline()) return;
        if (mountIds.length > 0) for (Player v : viewers) if (shownTo.contains(v.getUniqueId())) ClientMount.mount(v, owner, mountIds);
    }

    private Display spawnEffect(Location at, EffectSpec spec, Settings s, long now) {
        TextColor color = colorFor(spec, now);
        Transformation tf = transformFor(spec, frame, now);
        switch (spec.type) {
            case ITEM -> {
                ItemStack item = buildItem(spec);
                return world.spawn(at, ItemDisplay.class, e -> {
                    common(e, s);
                    e.setItemStack(item);
                    e.setItemDisplayTransform(isFlat(spec) && fixedFace(spec)
                            ? ItemDisplay.ItemDisplayTransform.FIXED : ItemDisplay.ItemDisplayTransform.GUI);
                    if (isFlat(spec)) e.setBrightness(new Display.Brightness(15, 15));
                    glow(e, spec, color);
                    e.setTransformation(tf);
                });
            }
            case BLOCK -> {
                Material m = spec.material.isBlock() ? spec.material : Material.STONE;
                return world.spawn(at, BlockDisplay.class, e -> {
                    common(e, s);
                    e.setBlock(m.createBlockData());
                    if (isFlat(spec)) e.setBrightness(new Display.Brightness(15, 15));
                    glow(e, spec, color);
                    e.setTransformation(tf);
                });
            }
            case TEXT -> {
                return world.spawn(at, TextDisplay.class, e -> {
                    common(e, s);
                    e.setDefaultBackground(false);
                    e.setBackgroundColor(Color.fromARGB(0));
                    e.setShadowed(true);
                    e.setAlignment(TextDisplay.TextAlignment.CENTER);
                    e.text(Component.text(spec.text, color));
                    e.setTransformation(tf);
                });
            }
        }
        return null;
    }

    private void common(Display e, Settings s) {
        e.setPersistent(false);
        e.setVisibleByDefault(false);
        e.getPersistentDataContainer().set(engine.rigKey(), PersistentDataType.BYTE, (byte) 1);
        e.setBillboard(Display.Billboard.CENTER);
        // montado: o cliente posiciona a entidade junto com o jogador (teleporte só mantém o rastreio no servidor)
        e.setTeleportDuration(mounted ? MOUNTED_TELEPORT_SMOOTHING : s.followSmoothing);
        e.setInterpolationDelay(0);
        e.setInterpolationDuration(s.transformInterval);
        e.setViewRange((float) (s.viewDistance / 64.0));
        e.setShadowRadius(0f);
        e.setShadowStrength(0f);
        if (s.fullbright) e.setBrightness(new Display.Brightness(15, 15));
    }

    private void glow(Display e, EffectSpec spec, TextColor color) {
        if (!spec.glow) return;
        e.setGlowing(true);
        e.setGlowColorOverride(Text.bukkit(color));
    }

    private ItemStack buildItem(EffectSpec spec) {
        ItemStack item = new ItemStack(spec.material.isItem() ? spec.material : Material.BARRIER);
        if (spec.material == Material.PLAYER_HEAD && item.getItemMeta() instanceof SkullMeta meta) {
            Player owner = anchor.owner();
            if (spec.headOwner == null || spec.headOwner.isBlank() || spec.headOwner.equalsIgnoreCase("%owner%")) {
                if (owner != null) meta.setPlayerProfile(owner.getPlayerProfile());
            } else {
                com.destroystokyo.paper.profile.PlayerProfile cached = engine.headProfile(spec.headOwner);
                if (cached != null) meta.setPlayerProfile(cached);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    // --------------------------------------------------------------- animação

    private Location center(Location base) {
        return base.clone().add(0, centerHeight(), 0);
    }

    /** Altura do centro da tag acima da base dela. */
    private double centerHeight() {
        double lines = (mode == Settings.NametagMode.REPLACE || tagText.isEmpty()) ? 1 : TagRenderer.lineCount(tagText);
        return lines * LINE_HEIGHT * profile.tag.scale / 2.0 + 0.02;
    }

    private double phase(EffectSpec spec, long now, int copy) {
        double period = spec.period() * 1000.0;
        double p = now / period + (double) copy / Math.max(1, spec.count);
        return p - Math.floor(p);
    }

    private Location effectLocation(Location center, EffectSpec spec, MovementFrame f) {
        return center.clone().add(f.wx, spec.height + f.wy, f.wz);
    }

    private Transformation transformFor(EffectSpec spec, MovementFrame f, long now) {
        float sc = (float) Math.max(0, spec.scale * f.scale);
        boolean flat = isFlat(spec);
        // 2D: modelo achatado na profundidade (sem espessura/perspectiva) — vira um sprite frontal
        float sz = flat ? sc * FLAT_DEPTH : sc;
        float sxy = flat && spec.type == EffectType.ITEM && fixedFace(spec) ? sc * FIXED_TO_GUI : sc;
        if (flat && spec.type == EffectType.ITEM && fixedFace(spec)) sz = sxy * FLAT_DEPTH;
        double spinRad = spinRadians(spec, f, now);
        Quaternionf rot = new Quaternionf();
        switch (spec.effectiveAxis()) {
            case "X" -> rot.rotateX((float) spinRad);
            case "Y" -> rot.rotateY((float) spinRad);
            default -> rot.rotateZ((float) spinRad);
        }
        rot.rotateZ((float) Math.toRadians(spec.tilt));
        Vector3f t = new Vector3f((float) f.sx, (float) f.sy, (float) f.sz);
        if (mounted) {
            // tudo relativo ao topo da cabeça (posição de montagem calculada pelo cliente)
            t.add((float) f.wx, (float) (mountOffset() + centerHeight() + spec.height + f.wy), (float) f.wz);
        }
        if (spec.type == EffectType.BLOCK) {
            Vector3f c = new Vector3f(-0.5f * sxy, -0.5f * sxy, -0.5f * sz);
            rot.transform(c);
            t.add(c);
        } else if (spec.type == EffectType.TEXT) {
            t.add(0, -0.12f * sc, 0); // centraliza verticalmente o símbolo
        }
        return new Transformation(t, rot, new Vector3f(sxy, sxy, sz), new Quaternionf());
    }

    /** Ângulo atual da rotação contínua + giro do movimento (radianos, 0..2π + spin do movimento). */
    static double spinRadians(EffectSpec spec, MovementFrame f, long now) {
        double spinTurns = now / 1000.0 * spec.spin / 360.0;
        return (spinTurns - Math.floor(spinTurns)) * Math.PI * 2 + f.spin;
    }

    /** Profundidade relativa de um efeito 2D (sprite plano). */
    static final float FLAT_DEPTH = 0.01f;
    /** O transform FIXED mostra blocos com escala 0.5; o GUI, com 0.625 — mantém o mesmo tamanho visual. */
    static final float FIXED_TO_GUI = 1.25f;

    static boolean isFlat(EffectSpec spec) {
        return spec.type != EffectType.TEXT && spec.render == EffectSpec.Render.D2;
    }

    /**
     * Item em 2D cujo modelo de inventário é um bloco (cubo isométrico no GUI): usa o transform FIXED, que
     * mostra a face frontal do bloco — o "ícone" frontal plano. Itens comuns (espadas, estrelas...) já têm o
     * ícone plano no transform GUI.
     */
    static boolean fixedFace(EffectSpec spec) {
        Material m = spec.material;
        if (!m.isBlock() || !m.isSolid()) return false;
        String n = m.name();
        return !(n.endsWith("_DOOR") || n.endsWith("SIGN") || n.endsWith("BANNER") || n.endsWith("_BED") || n.endsWith("_PANE")
                || n.endsWith("_BARS") || n.endsWith("CANDLE") || n.endsWith("_HEAD") || n.endsWith("_SKULL") || n.contains("CHEST")
                || n.endsWith("SHULKER_BOX") || n.equals("BELL") || n.endsWith("_PLATE") || n.equals("CONDUIT") || n.endsWith("CAMPFIRE")
                || n.equals("LANTERN") || n.equals("SOUL_LANTERN") || n.endsWith("POINTED_DRIPSTONE") || n.equals("DECORATED_POT"));
    }

    private void follow(Location base, long now, boolean transform) {
        if (mounted) {
            // o cliente já desenha tudo preso ao jogador; no servidor só mantemos as entidades por perto
            // (para o rastreio/visibilidade), com teleportes raros. Quando o dono para, um último
            // reposicionamento deixa a posição do servidor idêntica à da montagem.
            Location target = serverTarget(base);
            boolean stopped = lastTarget != null && lastTarget.getWorld() == target.getWorld()
                    && lastTarget.distanceSquared(target) < 1.0E-4;
            lastTarget = target;
            double d2 = serverPos.getWorld() != target.getWorld() ? Double.MAX_VALUE : serverPos.distanceSquared(target);
            if (d2 > 9.0 || (stopped && d2 > 0.0025)) {
                if (tagEntity != null && tagEntity.isValid()) tagEntity.teleport(target);
                for (Fx f : fx) for (Display d : f.entities) if (d.isValid()) d.teleport(target);
                teleports++;
                serverPos = target.clone();
            }
        } else if (tagEntity != null && tagEntity.isValid()) {
            move(tagEntity, base, null, -1);
        }
        Location center = mounted ? null : center(base);
        for (Fx f : fx) {
            boolean animated = f.animated();
            if (mounted && !(transform && animated) && f.initialized) continue;
            for (int i = 0; i < f.entities.size(); i++) {
                Display d = f.entities.get(i);
                if (!d.isValid()) continue;
                Movements.eval(f.spec.movement, phase(f.spec, now, i), f.dist, frame);
                if (!mounted) move(d, effectLocation(center, f.spec, frame), f, i);
                if ((transform && animated) || !f.initialized) {
                    int interp = frame.jump ? 0 : engine.settings().transformInterval;
                    if (f.lastInterp[i] != interp) {
                        d.setInterpolationDuration(interp);
                        f.lastInterp[i] = interp;
                    }
                    d.setInterpolationDelay(0);
                    d.setTransformation(transformFor(f.spec, frame, now));
                    transformUpdates++;
                    if (d instanceof TextDisplay td && f.spec.type == EffectType.TEXT) {
                        int a = (int) Math.round(Math.max(0.1, frame.alpha) * 255);
                        if (a != f.lastAlpha[i]) {
                            td.setTextOpacity((byte) (a >= 255 ? -1 : a));
                            f.lastAlpha[i] = a;
                        }
                    }
                }
            }
            f.initialized = true;
        }
    }

    private void move(Display d, Location to, Fx f, int idx) {
        Location cur = f == null ? d.getLocation() : f.lastPos.get(idx);
        if (cur.getWorld() == to.getWorld() && cur.distanceSquared(to) < 1.0E-6) return;
        d.teleport(to);
        teleports++;
        if (f != null) f.lastPos.set(idx, to);
    }

    private Component buildTagText(long now) {
        if (mode == Settings.NametagMode.REPLACE) {
            return engine.frames().line(engine.settings().nametagFormat, profile.tag, tagText, name, now, false);
        }
        return engine.frames().tag(profile.tag, tagText, now);
    }

    private void updateText(long now) {
        if (tagEntity != null && tagEntity.isValid()) {
            Component c = buildTagText(now);
            if (!c.equals(lastTagText)) {
                tagEntity.text(c);
                lastTagText = c;
                textUpdates++;
            }
        }
        for (Fx f : fx) {
            if (f.entities.isEmpty() || !f.spec.syncColor) continue;
            TextColor color = colorFor(f.spec, now);
            if (color.equals(f.lastColor)) continue;
            f.lastColor = color;
            for (Display d : f.entities) {
                if (!d.isValid()) continue;
                if (d instanceof TextDisplay td && f.spec.type == EffectType.TEXT) {
                    td.text(Component.text(f.spec.text, color));
                } else if (f.spec.glow) {
                    d.setGlowColorOverride(Text.bukkit(color));
                }
            }
        }
    }

    private TextColor colorFor(EffectSpec spec, long now) {
        return spec.syncColor ? TagRenderer.current(profile.tag, now) : spec.color;
    }

    // ------------------------------------------------------------ visibilidade

    void syncViewers(Location base) {
        Settings s = engine.settings();
        List<Player> list = new ArrayList<>();
        Set<UUID> want = new HashSet<>();
        double show2 = s.viewDistance * s.viewDistance;
        double keep2 = (s.viewDistance + 8) * (s.viewDistance + 8);
        List<Player> candidates = new ArrayList<>();
        if (anchor instanceof Anchor.FixedAnchor fa) {
            Player v = fa.viewer();
            if (v != null && v.isOnline() && v.getWorld() == base.getWorld()) candidates.add(v);
        } else {
            Player owner = anchor.owner();
            for (Player v : base.getWorld().getPlayers()) {
                boolean self = v.getUniqueId().equals(ownerId);
                if (self && !s.showOwn) continue;
                if (!self && engine.isOptedOut(v.getUniqueId())) continue;
                if (owner != null && !self && !v.canSee(owner)) continue;
                double d2 = v.getLocation().distanceSquared(base);
                boolean already = shownTo.contains(v.getUniqueId());
                if (d2 > (already ? keep2 : show2)) continue;
                candidates.add(v);
            }
        }
        for (Player v : candidates) {
            want.add(v.getUniqueId());
            list.add(v);
        }
        for (Player v : list) {
            if (want.contains(v.getUniqueId()) && shownTo.add(v.getUniqueId())) setVisible(v, true);
        }
        Iterator<UUID> it = shownTo.iterator();
        while (it.hasNext()) {
            UUID id = it.next();
            if (want.contains(id)) continue;
            Player p = Bukkit.getPlayer(id);
            if (p != null) setVisible(p, false);
            it.remove();
        }
        viewers = list;
    }

    private void setVisible(Player v, boolean visible) {
        if (tagEntity != null) apply(v, tagEntity, visible);
        for (Fx f : fx) for (Display d : f.entities) apply(v, d, visible);
        for (MobRender mr : mobs) {
            if (visible) mr.show(v);
            else mr.hide(v);
        }
        if (visible && mounted && mountIds.length > 0) {
            Player owner = anchor.owner();
            // o pacote de spawn já foi enviado pelo showEntity: agora o vínculo de montagem
            if (owner != null) ClientMount.mount(v, owner, mountIds);
        }
    }

    private void apply(Player v, Display d, boolean visible) {
        if (!d.isValid()) return;
        if (visible) v.showEntity(engine.plugin(), d);
        else v.hideEntity(engine.plugin(), d);
    }

    void despawn() {
        if (tagEntity != null) {
            tagEntity.remove();
            tagEntity = null;
        }
        for (Fx f : fx) for (Display d : f.entities) d.remove();
        fx.clear();
        for (MobRender mr : mobs) mr.destroy();
        mobs.clear();
        shownTo.clear();
        viewers = List.of();
        mountIds = new int[0];
        spawned = false;
        entityCount = 0;
    }

    void destroy() {
        despawn();
    }

    /** Entidades dos efeitos (na ordem dos efeitos/cópias) — autoteste. */
    public List<Display> effectEntities() {
        List<Display> out = new ArrayList<>();
        for (Fx f : fx) out.addAll(f.entities);
        return out;
    }

    /** Mobs visuais do rig — autoteste/diagnostico. */
    public List<MobRender> mobRenders() {
        return List.copyOf(mobs);
    }
}
