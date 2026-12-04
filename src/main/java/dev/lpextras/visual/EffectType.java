package dev.lpextras.visual;

/**
 * Tipos de efeito visual que podem acompanhar uma tag. Todos usam entidades de exibição nativas
 * (Item/Block/Text Display) — sem partículas e sem resource pack.
 *
 * <p>Configs antigas: {@code PARTICLE} é ignorado e {@code SNOWFALL} vira símbolos ❄ com o movimento
 * {@code FALL} (veja {@link EffectSpec#load}).</p>
 */
public enum EffectType {
    ITEM("Item", "Item real do Minecraft (Item Display) — espadas, estrelas, cabeças..."),
    BLOCK("Bloco", "Bloco em miniatura (Block Display)"),
    TEXT("Símbolo", "Símbolo/texto flutuante (Text Display), ex.: ★ ✦ ◆ ❄"),
    MOB("Mob", "Criatura real do Minecraft integrada à tag (visual, sem IA ou colisão)");

    public final String label;
    public final String description;

    EffectType(String label, String description) {
        this.label = label;
        this.description = description;
    }

    public boolean usesEntity() {
        return true;
    }

    public static EffectType parse(String s, EffectType def) {
        if (s == null) return def;
        try {
            return valueOf(s.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return def;
        }
    }
}
