package dev.lpextras.engine;

import dev.lpextras.visual.EffectSpec;
import dev.lpextras.visual.MobCatalog;
import dev.lpextras.visual.MobSpec;
import dev.lpextras.visual.MobVariants;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Render de <b>um mob visual</b> vinculado a um efeito {@link EffectType#MOB} de um rig.
 *
 * <p>Cria a entidade modelo do mob via {@code World#createEntity} (<b>não</b> adicionada ao mundo:
 * sem IA, colisão, dano, drops ou comportamento). Renderiza no cliente de cada observador exclusivamente
 * por pacotes NMS ({@link MobPackets}): spawn atomico + sincronização de posição/rotação por teleporte
 * suave, com time de scoreboard {@code CollisionRule.NEVER} (packet-only) para evitar empurrões.</p>
 *
 * <p>O mob segue a tag por sincronização de posição a cada tick em que há movimento relevante —
 * suave e sem "física" artificial, exatamente como os elementos Display não-montados do rig.</p>
 */
final class MobRender {

    private final AnimationEngine engine;
    private final EffectSpec spec;
    private final MobSpec mob;
    private final MobCatalog.Entry entry;
    private final double halfWidth;

    /** Entidade modelo do mob (NMS), criada via createEntity — não está no mundo. */
    private Entity mobEntity;
    private Object nmsMob;
    private World world;
    private boolean initialized;

    /** Posição/rotação alvo server-side. */
    private double tx, ty, tz;
    private float yaw, pitch, headYaw;
    private double cx = Double.NaN, cy = Double.NaN, cz = Double.NaN;
    private float lastYaw, lastPitch, lastHead;

    private final Map<UUID, Viewer> viewers = new HashMap<>();
    private UUID ownerId;

    private static final class Viewer {
        boolean spawned;
        Object team;
        boolean animSent;
    }

    MobRender(AnimationEngine engine, EffectSpec spec, double halfWidth) {
        this.engine = engine;
        this.spec = spec;
        this.mob = spec.mob;
        this.entry = MobCatalog.get(mob.entityType);
        this.halfWidth = halfWidth;
    }

    void setOwner(UUID owner) {
        this.ownerId = owner;
    }

    boolean isValid() {
        return entry != null && mobEntity != null;
    }

    int entityCount() {
        return mobEntity != null ? 1 : 0;
    }

    int mobId() {
        return nmsMob != null ? MobPackets.entityId(nmsMob) : -1;
    }

    /** A entidade modelo do mob (para identificação/cleanup). */
    Entity mobEntity() {
        return mobEntity;
    }

    /** Cria a entidade modelo do mob. */
    boolean create(Location base) {
        if (entry == null || !MobPackets.available()) return false;
        Class<? extends org.bukkit.entity.Mob> clazz = entry.mobClass();
        if (clazz == null) return false;
        world = base.getWorld();
        Location at = base.clone();
        try {
            mobEntity = world.createEntity(at, clazz);
            nmsMob = getHandle(mobEntity);
            if (nmsMob == null) return false;
            // segurança sem-IA + variações + escala
            MobVariants.apply(mobEntity, mob, spec.glow);
            MobPackets.applyScale(nmsMob, spec.scale);
            // posição inicial: calcula o alvo e aplica à entidade (o primeiro show usa tx,ty,tz)
            computeTarget(at, 0);
            MobPackets.applyTransform(nmsMob, tx, ty, tz, yaw, pitch, headYaw);
            cx = tx; cy = ty; cz = tz;
            lastYaw = yaw; lastPitch = pitch; lastHead = headYaw;
            initialized = true;
            return true;
        } catch (Throwable t) {
            destroyEntities();
            return false;
        }
    }

    /** Atualiza posição/rotação alvo e sincroniza para os viewers ativos. */
    void tick(long tick, Location base) {
        if (!initialized || mobEntity == null) return;
        computeTarget(base, tick);
        boolean posChanged = !(Math.abs(tx - cx) <= 1e-4 && Math.abs(ty - cy) <= 1e-4 && Math.abs(tz - cz) <= 1e-4);
        boolean rotChanged = yaw != lastYaw || pitch != lastPitch;

        // aplica a posição/rotação-alvo à entidade antes de sincronizar: syncPosition lê a
        // posição da entidade (NMS), não os valores-alvo calculados acima.
        if (posChanged || rotChanged) {
            MobPackets.applyTransform(nmsMob, tx, ty, tz, yaw, pitch, headYaw);
        }

        Iterator<Map.Entry<UUID, Viewer>> it = viewers.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Viewer> e = it.next();
            Player v = engine.plugin().getServer().getPlayer(e.getKey());
            if (v == null || !v.isOnline() || v.getWorld() != world) {
                hide(v != null ? v : null, e.getValue());
                it.remove();
                continue;
            }
            Viewer vr = e.getValue();
            if (!vr.spawned) continue;
            // sincronização de posição/rotação: só quando mudou (evita pacotes desnecessários)
            if (posChanged) {
                MobPackets.syncPosition(v, nmsMob);
            }
            if (rotChanged) {
                MobPackets.syncRotation(v, nmsMob, yaw, pitch);
                MobPackets.syncHead(v, nmsMob, headYaw);
            }
            // animação nativa periódica (a cada ~3 s)
            int ev = MobVariants.periodicEvent(entry.type(), mob, tick);
            if (ev != -1 && !vr.animSent) {
                MobPackets.animateEvent(v, nmsMob, ev);
                vr.animSent = true;
            } else if (ev == -1) {
                vr.animSent = false;
            }
        }
        if (posChanged) { cx = tx; cy = ty; cz = tz; }
        if (rotChanged) { lastYaw = yaw; lastPitch = pitch; lastHead = headYaw; }
    }

    /** Calcula a posição/rotação alvo do mob para o tick dado, baseado no behavior. */
    private void computeTarget(Location base, long tick) {
        double period = Math.max(0.1, spec.period());
        double t = (tick / 20.0) / period;
        double ph = t - Math.floor(t);

        double cx0 = base.getX();
        double cy0 = base.getY();
        double cz0 = base.getZ();

        double dist = spec.distance > 0 ? spec.distance : Math.max(0.3, halfWidth + 0.3);

        double dx = 0, dy = spec.height, dz = 0;
        float yawT = (float) mob.yaw;
        float pitchT = (float) mob.pitch;

        switch (mob.behavior) {
            case STATIC -> {
                dx = mob.offsetX;
                dy = spec.height + mob.offsetZ;
            }
            case FLOAT -> {
                dx = mob.offsetX;
                dy = spec.height + Math.sin(t * 2 * Math.PI) * 0.18;
            }
            case COMPANION -> {
                dx = mob.offsetX + Math.sin(t * 2 * Math.PI) * 0.12;
                dy = spec.height + Math.sin(t * 2 * Math.PI * 1.5) * 0.1;
            }
            case ROTATE -> {
                dx = mob.offsetX;
                dy = spec.height;
                yawT = (float) ((t * 2 * Math.PI) + mob.yaw);
            }
            case ORBITAL -> {
                dx = Math.cos(t * 2 * Math.PI) * dist;
                dz = Math.sin(t * 2 * Math.PI) * dist;
                dy = spec.height + Math.sin(t * 2 * Math.PI * 2) * 0.1;
                yawT = (float) (Math.toDegrees(Math.atan2(dz, dx)) + mob.yaw);
            }
            case HORIZONTAL -> {
                dx = Math.sin(t * 2 * Math.PI) * halfWidth;
                dy = spec.height + Math.sin(t * 2 * Math.PI * 1.5) * 0.08;
            }
        }

        tx = cx0 + dx;
        ty = cy0 + dy;
        tz = cz0 + dz;

        // orientação
        Player o = owner();
        switch (mob.orientation) {
            case PLAYER -> {
                if (o != null) yawT = yawT + o.getLocation().getYaw();
            }
            case VIEWER -> {
                // sentado por viewer: a rotação correta é enviada no tick do viewer abaixo
            }
            case FIXED -> {
                yawT = (float) mob.yaw;
                pitchT = (float) mob.pitch;
            }
            case MOVEMENT -> {
                // mantém yaw do movimento calculado acima
            }
        }
        // correção de yaw para o EnderDragon (sentido invertido)
        if (entry.invertYaw()) yawT = yawT + 180f;
        headYaw = yawT + pitchT;

        this.yaw = yawT;
        this.pitch = pitchT;
        this.headYaw = headYaw;
    }

    /** Rotação para um viewer específico (VIEWER orientation = virar para quem vê). */
    float yawForViewer(Player viewer) {
        if (mob.orientation != MobSpec.Orientation.VIEWER) return yaw;
        if (viewer == null || ownerId == null) return yaw;
        Player o = owner();
        if (o == null) return yaw;
        double dx = viewer.getLocation().getX() - o.getLocation().getX();
        double dz = viewer.getLocation().getZ() - o.getLocation().getZ();
        if (Math.abs(dx) < 1e-4 && Math.abs(dz) < 1e-4) return yaw;
        return (float) Math.toDegrees(Math.atan2(-dz, dx)) + (entry.invertYaw() ? 180f : 0f);
    }

    /**
     * O viewer pode enxergar este mob? Aplica a regra {@link MobSpec.Visibility}. O filtro de
     * distância/alcance já foi feito pelo {@link Rig#syncViewers}; aqui só a regra de visibilidade.
     */
    boolean canSee(Player viewer) {
        boolean isOwner = ownerId != null && viewer.getUniqueId().equals(ownerId);
        return switch (mob.visibility) {
            case DEFAULT -> true;
            case OTHERS -> !isOwner;
            case SELF -> isOwner;
            case PERMISSION -> viewer.hasPermission("lpextras.mobs.see");
        };
    }

    private Player owner() {
        if (ownerId == null) return null;
        return engine.plugin().getServer().getPlayer(ownerId);
    }

    /** Mostra o mob para um viewer (spawn + time collisionless). */
    void show(Player viewer) {
        if (!initialized || mobEntity == null || !MobPackets.available()) return;
        Viewer vr = viewers.computeIfAbsent(viewer.getUniqueId(), k -> new Viewer());
        if (vr.spawned) return;
        MobPackets.applyTransform(nmsMob, tx, ty, tz, yaw, pitch, headYaw);
        MobPackets.spawn(viewer, nmsMob, null, tx, ty, tz, yaw, pitch, headYaw, spec.scale);
        vr.spawned = true;
        // orientação VIEWER: envia rotação própria logo no spawn
        if (mob.orientation == MobSpec.Orientation.VIEWER) {
            float vy = yawForViewer(viewer);
            MobPackets.syncRotation(viewer, nmsMob, vy, pitch);
            MobPackets.syncHead(viewer, nmsMob, vy + pitch);
        }
        // time collisionless (packet-only, não toca o scoreboard real)
        String teamName = "lpx_m_" + Integer.toHexString(spec.hashCode() & 0x7fffffff);
        vr.team = MobPackets.createTeam(viewer, teamName);
        String sid = MobPackets.entityStringId(nmsMob);
        if (sid != null) MobPackets.addToTeam(viewer, vr.team, sid);
    }

    /** Esconde e remove o mob do viewer (busca o estado interno). */
    void hide(Player viewer) {
        if (viewer == null) return;
        Viewer vr = viewers.get(viewer.getUniqueId());
        if (vr == null) return;
        if (vr.spawned) {
            MobPackets.remove(viewer, MobPackets.entityId(nmsMob));
            vr.spawned = false;
        }
    }

    /** Esconde e remove o mob do viewer (com estado explícito, usado na remoção por cleanup). */
    void hide(Player viewer, Viewer vr) {
        if (viewer == null || vr == null) return;
        if (vr.spawned) {
            MobPackets.remove(viewer, MobPackets.entityId(nmsMob));
            vr.spawned = false;
        }
    }

    /** Remove de todos os viewers e limpa a entidade modelo. */
    void destroy() {
        for (Map.Entry<UUID, Viewer> e : viewers.entrySet()) {
            Player v = engine.plugin().getServer().getPlayer(e.getKey());
            hide(v, e.getValue());
        }
        viewers.clear();
        destroyEntities();
        initialized = false;
    }

    private void destroyEntities() {
        try {
            if (mobEntity != null) {
                mobEntity.remove();
                mobEntity = null;
                nmsMob = null;
            }
        } catch (Throwable ignored) { }
    }

    private static Object getHandle(Entity e) {
        try {
            Method m = e.getClass().getMethod("getHandle");
            return m.invoke(e);
        } catch (Throwable t) {
            return null;
        }
    }
}
