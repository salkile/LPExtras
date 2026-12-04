package dev.lpextras.visual;

/** Modos do sistema de gradientes animados. */
public enum GradientMode {
    STATIC("Estático", "Gradiente fixo, sem movimento"),
    HORIZONTAL("Horizontal", "A cor percorre a tag da esquerda para a direita"),
    VERTICAL("Vertical", "Transição entre linhas (use \\n no texto para várias linhas)"),
    DIAGONAL("Diagonal", "Combina horizontal + vertical"),
    PULSE("Pulsante", "O texto muda de intensidade"),
    REVERSE("Reverso", "A animação vai e volta ao ponto de origem"),
    CYCLIC("Cíclico", "O texto inteiro passa por uma sequência contínua de cores"),
    STEPS("Por etapas", "Cada cor permanece por um intervalo e depois transiciona"),
    SHINE("Brilho", "Um brilho percorre o texto sobre o gradiente base");

    public final String label;
    public final String description;

    GradientMode(String label, String description) {
        this.label = label;
        this.description = description;
    }

    public static GradientMode parse(String s, GradientMode def) {
        if (s == null) return def;
        try {
            return valueOf(s.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return def;
        }
    }
}
