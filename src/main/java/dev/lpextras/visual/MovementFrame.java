package dev.lpextras.visual;

/**
 * Resultado de um movimento em um instante.
 * Deslocamentos "screen" são relativos à câmera de cada observador (a entidade sempre encara quem olha);
 * deslocamentos "world" são no espaço do mundo (ex.: órbita 3D ao redor da cabeça).
 */
public final class MovementFrame {
    public double sx, sy, sz;
    public double wx, wy, wz;
    /** Rotação extra em radianos (somada ao spin configurado). */
    public double spin;
    /** Multiplicador de escala (0 = invisível). */
    public double scale = 1;
    /** Opacidade 0..1 (aplicada em símbolos/TEXT; itens usam escala). */
    public double alpha = 1;
    /** true = este frame é um salto (sem interpolação). */
    public boolean jump;

    public MovementFrame reset() {
        sx = sy = sz = wx = wy = wz = spin = 0;
        scale = 1;
        alpha = 1;
        jump = false;
        return this;
    }
}
