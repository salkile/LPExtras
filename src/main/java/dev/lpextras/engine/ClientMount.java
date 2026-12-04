package dev.lpextras.engine;

import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.logging.Logger;

/**
 * "Montagem" das entidades da tag no jogador APENAS no cliente de quem observa.
 *
 * <p>O cliente recebe um pacote de passageiros dizendo que as entidades de exibição estão montadas no
 * jogador, e passa a posicioná-las ele mesmo a cada frame, junto com o modelo do jogador — exatamente
 * como faz com um nametag vanilla. Resultado: a tag fica presa à cabeça, sem atraso, balanço ou
 * "física", mesmo voando/correndo/com lag.</p>
 *
 * <p>No servidor as entidades NÃO são passageiros reais: teleportes entre mundos, portais, /tp de outros
 * plugins, mortes e montarias continuam funcionando exatamente como antes (o Paper recusa teleportar
 * entre mundos um jogador que carrega passageiros reais).</p>
 *
 * <p>Usa reflexão nas classes do servidor (nomes Mojang, iguais da 1.21 até a 26.x). Se algo não
 * existir numa versão futura, {@link #available()} fica false e o plugin volta ao modo antigo
 * (seguir por teleporte), sem erros.</p>
 */
public final class ClientMount {

    private static boolean available;
    private static String failure = "não inicializado";
    private static Method getHandle;
    private static Field connection;
    private static Method send;
    private static Method decode;
    private static Object codec;
    private static Constructor<?> bufCtor;
    private static Method writeVarInt;
    private static Method writeVarIntArray;
    private static Method unpooledBuffer;
    private static Method release;
    /** Pacotes enviados (debug). */
    private static long sent;

    private ClientMount() {}

    public static void init(Logger log, boolean enabled) {
        available = false;
        if (!enabled) {
            failure = "desativado no config (visual.client-mount: false)";
            return;
        }
        try {
            ClassLoader cl = Bukkit.getServer().getClass().getClassLoader();
            Class<?> packetCls = Class.forName("net.minecraft.network.protocol.game.ClientboundSetPassengersPacket", true, cl);
            Class<?> packetItf = Class.forName("net.minecraft.network.protocol.Packet", true, cl);
            Class<?> bufCls = Class.forName("net.minecraft.network.FriendlyByteBuf", true, cl);
            Class<?> byteBuf = Class.forName("io.netty.buffer.ByteBuf", true, cl);
            Class<?> unpooled = Class.forName("io.netty.buffer.Unpooled", true, cl);
            Class<?> decoder = Class.forName("net.minecraft.network.codec.StreamDecoder", true, cl);
            codec = packetCls.getField("STREAM_CODEC").get(null);
            decode = decoder.getMethod("decode", Object.class);
            bufCtor = bufCls.getConstructor(byteBuf);
            writeVarInt = bufCls.getMethod("writeVarInt", int.class);
            writeVarIntArray = bufCls.getMethod("writeVarIntArray", int[].class);
            unpooledBuffer = unpooled.getMethod("buffer");
            release = byteBuf.getMethod("release");

            Class<?> craftPlayer = Class.forName(Bukkit.getServer().getClass().getPackageName() + ".entity.CraftPlayer", true, cl);
            getHandle = craftPlayer.getMethod("getHandle");
            Class<?> serverPlayer = Class.forName("net.minecraft.server.level.ServerPlayer", true, cl);
            connection = serverPlayer.getField("connection");
            send = null;
            for (Method m : connection.getType().getMethods()) {
                if (m.getName().equals("send") && m.getParameterCount() == 1 && m.getParameterTypes()[0] == packetItf) {
                    send = m;
                    break;
                }
            }
            if (send == null) throw new NoSuchMethodException("send(Packet)");
            // teste: monta um pacote de verdade
            Object test = build(1, new int[]{2, 3});
            if (!packetCls.isInstance(test)) throw new IllegalStateException("pacote inválido");
            available = true;
            failure = null;
        } catch (Throwable t) {
            failure = t.getClass().getSimpleName() + ": " + t.getMessage();
            log.warning("[LPExtras] Montagem no cliente indisponível nesta versão (" + failure
                    + ") — as tags vão seguir o jogador por teleporte (pode haver um leve atraso).");
        }
    }

    public static boolean available() {
        return available;
    }

    /** Motivo de estar indisponível (null = ok). */
    public static String failure() {
        return failure;
    }

    public static long sent() {
        return sent;
    }

    private static Object build(int vehicle, int[] passengers) throws Exception {
        Object raw = unpooledBuffer.invoke(null);
        try {
            Object buf = bufCtor.newInstance(raw);
            writeVarInt.invoke(buf, vehicle);
            writeVarIntArray.invoke(buf, (Object) passengers);
            return decode.invoke(codec, buf);
        } finally {
            release.invoke(raw);
        }
    }

    /**
     * Diz ao cliente de {@code viewer} que {@code rig} (+ passageiros reais do veículo) está montado em
     * {@code vehicle}. Os passageiros reais são mantidos para não "desmontar" nada de outros plugins.
     */
    public static void mount(Player viewer, Entity vehicle, int[] rig) {
        if (!available || rig.length == 0) return;
        List<Entity> real = vehicle.getPassengers();
        int[] all;
        if (real.isEmpty()) {
            all = rig;
        } else {
            all = new int[rig.length + real.size()];
            int i = 0;
            for (Entity e : real) all[i++] = e.getEntityId();
            System.arraycopy(rig, 0, all, i, rig.length);
        }
        try {
            Object packet = build(vehicle.getEntityId(), all);
            Object conn = connection.get(getHandle.invoke(viewer));
            if (conn == null) return;
            send.invoke(conn, packet);
            sent++;
        } catch (Throwable t) {
            available = false;
            failure = t.getClass().getSimpleName() + ": " + t.getMessage();
            Bukkit.getLogger().warning("[LPExtras] Montagem no cliente falhou (" + failure + ") — voltando ao modo por teleporte.");
        }
    }
}
