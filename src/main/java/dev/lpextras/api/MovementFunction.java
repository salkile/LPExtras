package dev.lpextras.api;

import dev.lpextras.visual.MovementFrame;

/**
 * Movimento personalizado para efeitos do LPExtras.
 * <pre>
 * LPExtrasAPI.get().registerMovement("ZIGZAG", (phase, distance, frame) -> {
 *     frame.sx = distance * (2 * phase - 1);
 *     frame.sy = 0.1 * Math.signum(Math.sin(phase * Math.PI * 8));
 * });
 * </pre>
 */
@FunctionalInterface
public interface MovementFunction {
    /**
     * @param phase    posição no ciclo (0..1), contínua
     * @param distance amplitude configurada (ou automática)
     * @param frame    frame a ser preenchido (já zerado)
     */
    void apply(double phase, double distance, MovementFrame frame);
}
