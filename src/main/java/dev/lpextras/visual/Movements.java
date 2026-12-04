package dev.lpextras.visual;

import dev.lpextras.api.MovementFunction;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Movimentos embutidos + registro de movimentos personalizados (API). */
public final class Movements {

    public static final Map<String, String> BUILTIN = new LinkedHashMap<>();
    private static final Map<String, MovementFunction> CUSTOM = new ConcurrentHashMap<>();
    private static final double TAU = Math.PI * 2;

    static {
        BUILTIN.put("STATIC", "Parado na posição configurada");
        BUILTIN.put("HORIZONTAL", "Item atravessa a tag (vai e volta)");
        BUILTIN.put("VERTICAL", "Item sobe e desce");
        BUILTIN.put("ORBITAL", "Item circula a cabeça em 3D");
        BUILTIN.put("PULSE", "Elemento aumenta e diminui suavemente");
        BUILTIN.put("ROTATE", "Item gira no próprio eixo");
        BUILTIN.put("FLOAT", "Subida e descida suave com leve balanço");
        BUILTIN.put("SWEEP", "Percorre a tag e desaparece");
        BUILTIN.put("BOUNCE", "Percorre a tag quicando");
        BUILTIN.put("CIRCULAR", "Circula a tag no plano da tela");
        BUILTIN.put("FADE", "Aparece e desaparece gradualmente");
        BUILTIN.put("SPIRAL", "Espiral subindo ao redor da cabeça");
        BUILTIN.put("FALL", "Cai suavemente ao redor da tag (ex.: flocos ❄)");
    }

    private Movements() {}

    public static void register(String id, MovementFunction fn) {
        CUSTOM.put(id.toUpperCase(Locale.ROOT), fn);
    }

    public static void unregister(String id) {
        CUSTOM.remove(id.toUpperCase(Locale.ROOT));
    }

    public static List<String> ids() {
        List<String> l = new ArrayList<>(BUILTIN.keySet());
        l.addAll(CUSTOM.keySet());
        return l;
    }

    public static String describe(String id) {
        String d = BUILTIN.get(id);
        return d != null ? d : (CUSTOM.containsKey(id) ? "Movimento personalizado (API)" : "?");
    }

    /** Distância automática para um movimento, com base na meia-largura da tag. */
    public static double autoDistance(String id, double halfWidth) {
        return switch (id) {
            case "HORIZONTAL", "SWEEP", "BOUNCE" -> halfWidth + 0.12;
            case "ORBITAL", "SPIRAL" -> Math.max(0.55, halfWidth * 0.9);
            case "CIRCULAR" -> halfWidth + 0.18;
            case "VERTICAL" -> 0.18;
            case "FALL" -> halfWidth + 0.15;
            case "FLOAT" -> 0.08;
            default -> 0.0;
        };
    }

    /**
     * Calcula o frame do movimento.
     * @param p fase do ciclo 0..1 (já deslocada para cada cópia)
     * @param d distância/amplitude efetiva
     */
    public static void eval(String id, double p, double d, MovementFrame f) {
        f.reset();
        MovementFunction custom = CUSTOM.get(id);
        if (custom != null) {
            custom.apply(p, d, f);
            return;
        }
        switch (id) {
            case "HORIZONTAL" -> f.sx = d * Math.sin(p * TAU);
            case "VERTICAL" -> f.sy = d * Math.sin(p * TAU);
            case "ORBITAL" -> {
                f.wx = d * Math.cos(p * TAU);
                f.wz = d * Math.sin(p * TAU);
            }
            case "PULSE" -> f.scale = 1 + 0.3 * Math.sin(p * TAU);
            case "ROTATE" -> f.spin = p * TAU;
            case "FLOAT" -> {
                f.sy = d * Math.sin(p * TAU);
                f.sx = d * 0.4 * Math.sin(p * TAU * 2);
            }
            case "SWEEP" -> {
                double active = 0.72;
                if (p < active) {
                    double s = p / active;
                    f.sx = -d + 2 * d * s;
                    f.scale = Math.sin(Math.PI * s);
                    if (f.scale < 0.02) f.scale = 0;
                } else {
                    f.sx = -d;
                    f.scale = 0;
                    f.jump = true; // volta ao início invisível
                }
            }
            case "BOUNCE" -> {
                double tri = 1 - Math.abs(2 * p - 1);
                f.sx = -d + 2 * d * tri;
                f.sy = 0.14 * Math.abs(Math.sin(Math.PI * 3 * tri));
            }
            case "CIRCULAR" -> {
                f.sx = d * Math.cos(p * TAU);
                f.sy = 0.32 * Math.sin(p * TAU);
            }
            case "FADE" -> {
                double k = 0.5 - 0.5 * Math.cos(p * TAU);
                f.scale = k;
                f.alpha = k;
            }
            case "SPIRAL" -> {
                f.wx = d * Math.cos(p * TAU * 2);
                f.wz = d * Math.sin(p * TAU * 2);
                f.wy = -0.35 + 0.7 * p;
                f.scale = Math.sin(Math.PI * p);
            }
            case "FALL" -> {
                // desce de cima da tag até a altura do peito, balançando de leve; some nas pontas
                f.sy = 0.55 - 1.25 * p;
                double lane = Math.sin(p * TAU * 0.5 + 1.3) * 0.85;
                f.sx = d * lane + 0.06 * Math.sin(p * TAU * 2);
                f.spin = p * TAU * 0.5;
                double edge = Math.min(1, Math.min(p * 7, (1 - p) * 7));
                f.scale = Math.max(0, edge);
                f.alpha = f.scale;
                if (p < 0.07) f.jump = true; // volta ao topo sem animação (invisível)
            }
            default -> { }
        }
    }
}
