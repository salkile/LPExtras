package dev.lpextras.engine;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Envio de pacotes NMS para renderizar <b>mob visuais</b> no cliente, sem adicionar nenhuma entidade
 * real ao mundo.
 *
 * <p>A entidade modelo do mob é criada via {@code World#createEntity} (não é adicionada ao
 * {@code ServerLevel}): não tem IA, colisão server-side, dano, drops ou comportamento. Aqui só
 * empacotamos e enviamos os pacotes que o cliente precisa para desenhar essa entidade na posição e
 * rotação desejadas:</p>
 *
 * <ul>
 *   <li>Spawn atomico via {@code ClientboundBundlePacket}: {@code AddEntity} + {@code SetEntityData}
 *       + {@code UpdateAttributes} (escala) + {@code RotateHead}.</li>
 *   <li>Sincronização de posição via {@code ClientboundEntityPositionSyncPacket.of(entity)} (1.21.2+)
 *       ou {@code ClientboundTeleportEntityPacket(entity)} (1.21.0–1.21.1).</li>
 *   <li>Rotação do corpo via {@code ClientboundMoveEntityPacket$Rot} e da cabeça via
 *       {@code ClientboundRotateHeadPacket}.</li>
 *   <li>Remoção via {@code ClientboundRemoveEntitiesPacket}.</li>
 *   <li>Animações nativas periódicas via {@code ClientboundEntityEventPacket} / {@code ClientboundAnimatePacket}.</li>
 *   <li>Time de scoreboard packet-only (sem tocar o scoreboard real do servidor) com
 *       {@code CollisionRule.NEVER} para evitar empurrões client-side.</li>
 * </ul>
 *
 * <p>Todas as classes NMS são acessadas por reflexão com nomes Mojang, iguais da 1.21 até a 26.x.
 * Se algo não existir numa versão futura, {@link #available()} fica false e o renderizador de mobs
 * é desabilitado (sem erros).</p>
 */
public final class MobPackets {

    private static boolean available;
    private static String failure = "não inicializado";

    // --- entidade / mundo ---
    private static Method getHandle;
    private static Method setPosRaw;
    private static Method setXRot;
    private static Method setYRot;
    private static Method setYHeadRot;
    private static Method setYBodyRot;
    private static Method getEntityData;
    private static Method getType;
    private static Method getId;
    private static Method getUUID;
    private static Method getStringUUID;
    private static Method getDeltaMovement;
    private static Method getAttributesMethod;

    // --- SynchedEntityData ---
    private static Method getNonDefault;

    // --- Attributes / AttributeInstance ---
    private static Field scaleField;
    private static Method getAttribute;
    private static Method setBaseValue;
    private static Method getSyncable;

    // --- pacotes ---
    private static Class<?> addEntityCls;
    private static Constructor<?> addEntityCtor;
    private static Constructor<?> setEntityDataCtor;
    private static Constructor<?> updateAttributesCtor;
    private static Class<?> moveRotCls;
    private static Constructor<?> moveRotCtor;
    private static Constructor<?> rotateHeadCtor;
    private static Constructor<?> removeEntitiesCtor;
    private static Constructor<?> bundleCtor;
    private static Constructor<?> animateCtor;
    private static Constructor<?> entityEventCtor;
    private static Method positionSyncOf;
    private static Constructor<?> teleportCtor;

    // --- time de scoreboard (packet-only) ---
    private static Constructor<?> playerTeamCtor;
    private static Method setCollisionRule;
    private static Method setColor;
    private static Method setColorChat;
    private static Object collisionNever;
    private static Class<?> teamColorCls;
    private static Class<?> chatFormattingCls;
    private static Method addEntityPacket;      // createAddOrModifyPacket
    private static Method playerPacket;         // createPlayerPacket
    private static Object teamActionAdd;
    private static Constructor<?> scoreboardCtor;

    // --- conexão do jogador ---
    private static Field connectionField;
    private static Method sendPacket;

    /** Pacotes enviados (debug). */
    private static long sent;

    private MobPackets() {}

    public static void init(Logger log, boolean enabled) {
        available = false;
        if (!enabled) {
            failure = "desativado no config (visual.mobs-packets: false)";
            return;
        }
        try {
            ClassLoader cl = Bukkit.getServer().getClass().getClassLoader();

            // Entity
            Class<?> entityCls = Class.forName("net.minecraft.world.entity.Entity", true, cl);
            Class<?> livingCls = Class.forName("net.minecraft.world.entity.LivingEntity", true, cl);
            getHandle = Class.forName(Bukkit.getServer().getClass().getPackageName() + ".entity.CraftEntity", true, cl)
                    .getMethod("getHandle");
            setPosRaw = entityCls.getMethod("setPosRaw", double.class, double.class, double.class);
            setXRot = entityCls.getMethod("setXRot", float.class);
            setYRot = entityCls.getMethod("setYRot", float.class);
            setYHeadRot = entityCls.getMethod("setYHeadRot", float.class);
            setYBodyRot = entityCls.getMethod("setYBodyRot", float.class);
            getEntityData = entityCls.getMethod("getEntityData");
            getType = entityCls.getMethod("getType");
            getId = entityCls.getMethod("getId");
            getUUID = entityCls.getMethod("getUUID");
            getStringUUID = entityCls.getMethod("getStringUUID");
            getDeltaMovement = entityCls.getMethod("getDeltaMovement");
            getAttributesMethod = livingCls.getMethod("getAttributes");

            // SynchedEntityData
            Class<?> dataCls = Class.forName("net.minecraft.network.syncher.SynchedEntityData", true, cl);
            getNonDefault = dataCls.getMethod("getNonDefaultValues");

            // Attributes.SCALE + AttributeInstance
            Class<?> attributesCls = Class.forName("net.minecraft.world.entity.ai.attributes.Attributes", true, cl);
            scaleField = attributesCls.getField("SCALE");
            Class<?> attrInstanceCls = Class.forName("net.minecraft.world.entity.ai.attributes.AttributeInstance", true, cl);
            getAttribute = livingCls.getMethod("getAttribute", Class.forName("net.minecraft.core.Holder", true, cl));
            setBaseValue = attrInstanceCls.getMethod("setBaseValue", double.class);
            Class<?> attrMapCls = Class.forName("net.minecraft.world.entity.ai.attributes.AttributeMap", true, cl);
            getSyncable = attrMapCls.getMethod("getSyncableAttributes");

            // packets
            Class<?> packetItf = Class.forName("net.minecraft.network.protocol.Packet", true, cl);
            addEntityCls = Class.forName("net.minecraft.network.protocol.game.ClientboundAddEntityPacket", true, cl);
            addEntityCtor = addEntityCls.getConstructor(int.class, UUID.class, double.class, double.class, double.class,
                    float.class, float.class, Class.forName("net.minecraft.world.entity.EntityType", true, cl),
                    int.class, Class.forName("net.minecraft.world.phys.Vec3", true, cl), double.class);
            setEntityDataCtor = Class.forName("net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket", true, cl)
                    .getConstructor(int.class, List.class);
            updateAttributesCtor = Class.forName("net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket", true, cl)
                    .getConstructor(int.class, Collection.class);
            moveRotCls = Class.forName("net.minecraft.network.protocol.game.ClientboundMoveEntityPacket$Rot", true, cl);
            moveRotCtor = moveRotCls.getConstructor(int.class, byte.class, byte.class, boolean.class);
            rotateHeadCtor = Class.forName("net.minecraft.network.protocol.game.ClientboundRotateHeadPacket", true, cl)
                    .getConstructor(entityCls, byte.class);
            removeEntitiesCtor = Class.forName("net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket", true, cl)
                    .getConstructor(int[].class);
            bundleCtor = Class.forName("net.minecraft.network.protocol.game.ClientboundBundlePacket", true, cl)
                    .getConstructor(Iterable.class);
            animateCtor = Class.forName("net.minecraft.network.protocol.game.ClientboundAnimatePacket", true, cl)
                    .getConstructor(entityCls, int.class);
            entityEventCtor = Class.forName("net.minecraft.network.protocol.game.ClientboundEntityEventPacket", true, cl)
                    .getConstructor(entityCls, byte.class);

            // position sync: tenta o pacote novo (1.21.2+) e usa o teleport como fallback (1.21.0–1.21.1)
            positionSyncOf = null;
            teleportCtor = null;
            try {
                Class<?> posSyncCls = Class.forName("net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket", true, cl);
                positionSyncOf = posSyncCls.getMethod("of", entityCls);
            } catch (ClassNotFoundException | NoSuchMethodException ignored) {
                positionSyncOf = null;
            }
            try {
                teleportCtor = Class.forName("net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket", true, cl)
                        .getConstructor(entityCls);
            } catch (ClassNotFoundException | NoSuchMethodException ignored) {
                teleportCtor = null;
            }
            if (positionSyncOf == null && teleportCtor == null) {
                throw new NoSuchMethodException("EntityPositionSyncPacket/TeleportEntityPacket");
            }

            // scoreboard teams
            Class<?> scoreboardCls = Class.forName("net.minecraft.world.scores.Scoreboard", true, cl);
            scoreboardCtor = scoreboardCls.getConstructor();
            playerTeamCtor = Class.forName("net.minecraft.world.scores.PlayerTeam", true, cl)
                    .getConstructor(scoreboardCls, String.class);
            Class<?> teamCls = Class.forName("net.minecraft.world.scores.Team", true, cl);
            Class<?> playerTeamCls = Class.forName("net.minecraft.world.scores.PlayerTeam", true, cl);
            collisionNever = Class.forName("net.minecraft.world.scores.Team$CollisionRule", true, cl)
                    .getField("NEVER").get(null);
            setCollisionRule = playerTeamCls.getMethod("setCollisionRule", Class.forName("net.minecraft.world.scores.Team$CollisionRule", true, cl));
            // 26.x: setColor(Optional<TeamColor>); 1.21.x: setColor(ChatFormatting) — detecção com fallback
            chatFormattingCls = Class.forName("net.minecraft.ChatFormatting", true, cl);
            setColor = null;
            setColorChat = null;
            teamColorCls = null;
            try {
                Method setColorOpt = playerTeamCls.getMethod("setColor", Class.forName("java.util.Optional", true, cl));
                setColor = setColorOpt;
                try {
                    teamColorCls = Class.forName("net.minecraft.world.scores.TeamColor", true, cl);
                } catch (ClassNotFoundException ignored) {
                    teamColorCls = null;
                }
            } catch (NoSuchMethodException ignored) { }
            try {
                setColorChat = playerTeamCls.getMethod("setColor", chatFormattingCls);
            } catch (NoSuchMethodException ignored) { }
            if (setColor == null && setColorChat == null) {
                throw new NoSuchMethodException("PlayerTeam.setColor");
            }
            addEntityPacket = Class.forName("net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket", true, cl)
                    .getMethod("createAddOrModifyPacket", playerTeamCtor.getDeclaringClass(), boolean.class);
            playerPacket = Class.forName("net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket", true, cl)
                    .getMethod("createPlayerPacket", playerTeamCtor.getDeclaringClass(), String.class,
                            Class.forName("net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket$Action", true, cl));
            teamActionAdd = Class.forName("net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket$Action", true, cl)
                    .getField("ADD").get(null);

            // conexão do jogador
            Class<?> craftPlayer = Class.forName(Bukkit.getServer().getClass().getPackageName() + ".entity.CraftPlayer", true, cl);
            Method gh = craftPlayer.getMethod("getHandle");
            Class<?> serverPlayer = Class.forName("net.minecraft.server.level.ServerPlayer", true, cl);
            connectionField = serverPlayer.getField("connection");
            sendPacket = null;
            for (Method m : connectionField.getType().getMethods()) {
                if (m.getName().equals("send") && m.getParameterCount() == 1 && m.getParameterTypes()[0] == packetItf) {
                    sendPacket = m;
                    break;
                }
            }
            if (sendPacket == null) throw new NoSuchMethodException("ServerPlayerConnection.send(Packet)");

            // verificação de compilação dos construtores (classcast safety)
            Object probe = bundleCtor.newInstance(List.of());
            if (!bundleCtor.getDeclaringClass().isInstance(probe)) throw new IllegalStateException("bundle inválido");
            available = true;
            failure = null;
        } catch (Throwable t) {
            failure = t.getClass().getSimpleName() + ": " + t.getMessage();
            log.warning("[LPExtras] Pacotes de mob visuais indisponíveis nesta versão (" + failure
                    + ") — a categoria Mob não será renderizada.");
        }
    }

    public static boolean available() {
        return available;
    }

    public static String failure() {
        return failure;
    }

    public static long sent() {
        return sent;
    }

    // --------------------------------------------------------------- envio bruto

    /** Envia um pacote NMS já construído para um jogador. */
    public static void send(Player viewer, Object packet) {
        if (!available || packet == null) return;
        try {
            Object conn = connectionField.get(getHandle.invoke(viewer));
            if (conn == null) return;
            sendPacket.invoke(conn, packet);
            sent++;
        } catch (Throwable ignored) {
            // silent: packets não-críticos (animações) podem ser ignorados
        }
    }

    // --------------------------------------------------------------- configuração da entidade modelo

    /** Aplica posição/rotação interna da entidade modelo (NMS) antes de empacotar. */
    public static void applyTransform(Object nmsEntity, double x, double y, double z, float yaw, float pitch, float headYaw) {
        try {
            setPosRaw.invoke(nmsEntity, x, y, z);
            setYRot.invoke(nmsEntity, yaw);
            setXRot.invoke(nmsEntity, pitch);
            setYHeadRot.invoke(nmsEntity, headYaw);
            setYBodyRot.invoke(nmsEntity, yaw);
        } catch (Throwable ignored) { }
    }

    /** Define a escala do mob via atributo SCALE (sem tocar o Attribute enum Bukkit). */
    public static void applyScale(Object nmsEntity, double scale) {
        try {
            Object holder = scaleField.get(null);
            Object instance = getAttribute.invoke(nmsEntity, holder);
            if (instance != null) setBaseValue.invoke(instance, scale);
        } catch (Throwable ignored) { }
    }

    /** Lista de valores de entidade não-padrão para o pacote SetEntityData. */
    public static List<?> nonDefaultData(Object nmsEntity) {
        try {
            Object data = getEntityData.invoke(nmsEntity);
            Object vals = getNonDefault.invoke(data);
            return (List<?>) vals;
        } catch (Throwable t) {
            return List.of();
        }
    }

    /** Coleção de instâncias de atributo sincronizada (inclui o SCALE). */
    public static Collection<?> syncableAttributes(Object nmsEntity) {
        try {
            Object map = getAttributesMethod.invoke(nmsEntity);
            return (Collection<?>) getSyncable.invoke(map);
        } catch (Throwable t) {
            return List.of();
        }
    }

    public static int entityId(Object nmsEntity) {
        try {
            return (int) getId.invoke(nmsEntity);
        } catch (Throwable t) {
            return -1;
        }
    }

    /** Retorna o handle NMS de uma entidade Bukkit (para diagnóstico/teste). */
    public static Object handle(org.bukkit.entity.Entity e) {
        try {
            Method m = e.getClass().getMethod("getHandle");
            return m.invoke(e);
        } catch (Throwable t) {
            return null;
        }
    }

    public static String entityStringId(Object nmsEntity) {
        try {
            return (String) getStringUUID.invoke(nmsEntity);
        } catch (Throwable t) {
            return null;
        }
    }

    // --------------------------------------------------------------- pacotes de spawn

    /**
     * Empacota e envia o spawn atomico do mob (+ espaço Interaction quando fornecido) para o viewer.
     *
     * @param nmsMob     entidade modelo do mob (NMS, não adicionada ao mundo)
     * @param nmsSpacer  espaço Interaction (opcional; null = sem mount)
     * @param x,y,z     posição world do mob
     * @param yaw,pitch rotação do corpo
     * @param headYaw   rotação da cabeça
     * @param scale     escala do mob
     */
    public static void spawn(Player viewer, Object nmsMob, Object nmsSpacer,
                             double x, double y, double z, float yaw, float pitch, float headYaw, double scale) {
        if (!available) return;
        try {
            List<Object> packets = new ArrayList<>(6);

            // espaço Interaction (se usado): spawn primeiro, para o cliente montar o mob nele
            if (nmsSpacer != null) {
                double sx = x, sy = y, sz = z;
                applyTransform(nmsSpacer, sx, sy, sz, yaw, 0f, 0f);
                Object spacerType = getType.invoke(nmsSpacer);
                UUID spacerUuid = (UUID) getUUID.invoke(nmsSpacer);
                int spacerId = entityId(nmsSpacer);
                Object spacerAdd = addEntityCtor.newInstance(spacerId, spacerUuid, sx, sy, sz,
                        0f, yaw, spacerType, 0, vecZero(), 0f);
                packets.add(spacerAdd);
                packets.add(setEntityDataCtor.newInstance(spacerId, nonDefaultData(nmsSpacer)));
            }

            // mob
            applyTransform(nmsMob, x, y, z, yaw, pitch, headYaw);
            applyScale(nmsMob, scale);
            int id = entityId(nmsMob);
            UUID uuid = (UUID) getUUID.invoke(nmsMob);
            Object type = getType.invoke(nmsMob);
            Object add = addEntityCtor.newInstance(id, uuid, x, y, z,
                    pitch, yaw, type, 0, vecZero(), headYaw);
            packets.add(add);
            packets.add(setEntityDataCtor.newInstance(id, nonDefaultData(nmsMob)));
            packets.add(updateAttributesCtor.newInstance(id, syncableAttributes(nmsMob)));
            packets.add(rotateHeadCtor.newInstance(nmsMob, (byte) headYaw));

            Object bundle = bundleCtor.newInstance(packets);
            send(viewer, bundle);
        } catch (Throwable t) {
            logSpawnError(t);
        }
    }

    private static Object vecZero() {
        try {
            return Class.forName("net.minecraft.world.phys.Vec3", true,
                    Bukkit.getServer().getClass().getClassLoader()).getField("ZERO").get(null);
        } catch (Throwable t) {
            try {
                return Class.forName("net.minecraft.world.phys.Vec3", true,
                        Bukkit.getServer().getClass().getClassLoader())
                        .getConstructor(double.class, double.class, double.class).newInstance(0, 0, 0);
            } catch (Throwable t2) {
                return null;
            }
        }
    }

    private static void logSpawnError(Throwable t) {
        // não spam: registra uma vez por tipo
        String msg = t.getClass().getSimpleName() + ": " + t.getMessage();
        if (!spawnErrorShown) {
            spawnErrorShown = true;
            Bukkit.getLogger().warning("[LPExtras] Erro ao empacotar spawn de mob (" + msg + ")");
        }
    }

    private static boolean spawnErrorShown;

    // --------------------------------------------------------------- sincronização contínua

    /** Sincroniza a posição da entidade modelo para o cliente (pos + rot). */
    public static void syncPosition(Player viewer, Object nmsEntity) {
        if (!available) return;
        try {
            Object packet = null;
            if (positionSyncOf != null) {
                packet = positionSyncOf.invoke(null, nmsEntity);
            } else if (teleportCtor != null) {
                packet = teleportCtor.newInstance(nmsEntity);
            }
            if (packet != null) send(viewer, packet);
        } catch (Throwable ignored) { }
    }

    /** Sincroniza a rotação do corpo (yaw/pitch) do mob. */
    public static void syncRotation(Player viewer, Object nmsMob, float yaw, float pitch) {
        if (!available) return;
        try {
            int id = entityId(nmsMob);
            Object packet = moveRotCtor.newInstance(id, (byte) pitch, (byte) yaw, false);
            send(viewer, packet);
        } catch (Throwable ignored) { }
    }

    /** Sincroniza a rotação da cabeça. */
    public static void syncHead(Player viewer, Object nmsMob, float headYaw) {
        if (!available) return;
        try {
            Object packet = rotateHeadCtor.newInstance(nmsMob, (byte) headYaw);
            send(viewer, packet);
        } catch (Throwable ignored) { }
    }

    /** Envia o evento de animação nativa (ex.: EntityEvent 61 = WARDEN_TENDRILS). */
    public static void animateEvent(Player viewer, Object nmsMob, int eventId) {
        if (!available) return;
        try {
            if (eventId >= 0) {
                Object packet = entityEventCtor.newInstance(nmsMob, (byte) eventId);
                send(viewer, packet);
            } else if (eventId == -100) {
                Object packet = animateCtor.newInstance(nmsMob, 0); // SWING
                send(viewer, packet);
            }
        } catch (Throwable ignored) { }
    }

    /** Remove o(s) mob(s) do cliente do viewer. */
    public static void remove(Player viewer, int... ids) {
        if (!available || ids.length == 0) return;
        try {
            Object packet = removeEntitiesCtor.newInstance((Object) ids);
            send(viewer, packet);
        } catch (Throwable ignored) { }
    }

    // --------------------------------------------------------------- time de scoreboard (packet-only)

    /**
     * Cria (no servidor, sem tocar scoreboards reais de jogadores) e envia um time com
     * {@code CollisionRule.NEVER} para o viewer. Retorna o time NMS para uso nas chamadas
     * {@link #addToTeam}. O nome do time é único por chamada.
     */
    public static Object createTeam(Player viewer, String teamName) {
        if (!available) return null;
        try {
            Object scoreboard = scoreboardCtor.newInstance();
            Object team = playerTeamCtor.newInstance(scoreboard, teamName);
            setCollisionRule.invoke(team, collisionNever);
            // cor do time: tenta Optional<TeamColor> (26.x); em 1.21.x usa ChatFormatting
            try {
                if (setColor != null) {
                    Object color = teamColorCls.getField("AQUA").get(null);
                    Object opt = java.util.Optional.of(color);
                    setColor.invoke(team, opt);
                } else if (setColorChat != null) {
                    Object color = chatFormattingCls.getField("AQUA").get(null);
                    setColorChat.invoke(team, color);
                }
            } catch (Throwable ignored) { }
            Object packet = addEntityPacket.invoke(null, team, false);
            send(viewer, packet);
            return team;
        } catch (Throwable t) {
            return null;
        }
    }

    /** Adiciona uma entidade ao time (via stringUUID) e envia o packet de junção. */
    public static void addToTeam(Player viewer, Object team, String entityStringUUID) {
        if (!available || team == null || entityStringUUID == null) return;
        try {
            Object packet = playerPacket.invoke(null, team, entityStringUUID, teamActionAdd);
            send(viewer, packet);
        } catch (Throwable ignored) { }
    }
}
