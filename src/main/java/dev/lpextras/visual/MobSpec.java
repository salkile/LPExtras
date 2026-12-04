package dev.lpextras.visual;

import org.bukkit.configuration.ConfigurationSection;

import java.util.Locale;

/**
 * Configuração específica de um efeito da categoria {@link EffectType#MOB}.
 *
 * <p>Armazena o mob selecionado, comportamento visual em relação à tag, deslocamentos 3D,
 * orientação, visibilidade, animação própria e variações (bebê/adulto, cores, raças e estados)
 * suportadas pelo mob.</p>
 */
public final class MobSpec {

    /** Comportamento visual do mob em relação à tag/jogador. */
    public enum Behavior {
        STATIC("Estático", "Parado na posição configurada, preso à tag"),
        FLOAT("Flutuando suavemente", "Oscilação vertical suave e natural"),
        COMPANION("Acompanhando a tag", "Posicionado ao lado da tag (largura automática) com flutuação sutil"),
        ROTATE("Girando", "Gira continuamente no próprio eixo horizontal"),
        ORBITAL("Órbita suave", "Circula suavemente ao redor da tag"),
        HORIZONTAL("Travessia horizontal", "Percorre suavemente a largura da tag");

        public final String label;
        public final String description;

        Behavior(String label, String description) {
            this.label = label;
            this.description = description;
        }

        public static Behavior parse(String s, Behavior def) {
            if (s == null || s.isBlank()) return def;
            String v = s.trim().toUpperCase(Locale.ROOT);
            if (v.equals("ACCOMPANY") || v.equals("FOLLOW")) return COMPANION;
            if (v.equals("SPIN")) return ROTATE;
            try {
                return valueOf(v);
            } catch (IllegalArgumentException e) {
                return def;
            }
        }
    }

    /** Como o corpo e a cabeça do mob são orientados. */
    public enum Orientation {
        PLAYER("Acompanhar jogador", "Olha na mesma direção horizontal do dono da tag"),
        VIEWER("Olhar para quem vê", "Vira de frente para cada observador"),
        FIXED("Ângulo fixo", "Mantém o ângulo horizontal/vertical configurado"),
        MOVEMENT("Direção do movimento", "Aponta na direção da trajetória (órbita/travessia)");

        public final String label;
        public final String description;

        Orientation(String label, String description) {
            this.label = label;
            this.description = description;
        }

        public static Orientation parse(String s, Orientation def) {
            if (s == null || s.isBlank()) return def;
            try {
                return valueOf(s.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                return def;
            }
        }
    }

    /** Controle fino de quem enxerga este mob visual. */
    public enum Visibility {
        DEFAULT("Padrão do servidor", "Outros jogadores no alcance (e o dono se show-own estiver ativo)"),
        OTHERS("Apenas outros jogadores", "Visível somente para quem observa o dono da tag"),
        SELF("Apenas o próprio jogador", "Visível somente para o dono da tag"),
        PERMISSION("Com permissão", "Visível para quem possui lpextras.mobs.see");

        public final String label;
        public final String description;

        Visibility(String label, String description) {
            this.label = label;
            this.description = description;
        }

        public static Visibility parse(String s, Visibility def) {
            if (s == null || s.isBlank()) return def;
            try {
                return valueOf(s.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                return def;
            }
        }
    }

    /** Nome do EntityType no Minecraft (ex.: ALLAY, WOLF, WARDEN, ENDER_DRAGON). */
    public String entityType = "ALLAY";
    /** Comportamento de posicionamento/movimento do mob. */
    public Behavior behavior = Behavior.FLOAT;
    /** Regra de orientação do mob. */
    public Orientation orientation = Orientation.PLAYER;
    /** Regra de visibilidade por observador. */
    public Visibility visibility = Visibility.DEFAULT;

    /** Posição horizontal em blocos relativa à tag (negativo = esquerda, positivo = direita). */
    public double offsetX = 0.0;
    /** Distância frontal/profundidade em blocos relativa à tag. */
    public double offsetZ = 0.0;
    /** Ângulo horizontal base em graus (-180..180). */
    public double yaw = 0.0;
    /** Inclinação vertical (cabeça/corpo) em graus (-90..90). */
    public double pitch = 0.0;

    /** Liga/desliga movimentos e animações próprias do mob (false = totalmente estático). */
    public boolean animationEnabled = true;
    /** Identificador da animação/postura própria do mob (ex.: DEFAULT, DANCING, ROARING, SLEEPING). */
    public String nativeAnimation = "DEFAULT";

    // ---------------- Variações especiais (aplicadas apenas quando suportadas pelo mob) ----------------
    /** Bebê (true) ou adulto (false), quando o mob suporta idade. */
    public boolean baby = false;
    /** Variante principal (raça de gato/lobo, cor de cavalo, variante de axolote/raposa/sapo, profissão...). */
    public String variant = "";
    /** Variante secundária (marcações de cavalo, roupa de bioma de aldeão, tosquia...). */
    public String subVariant = "";
    /** Cor primária / coleira / lã (ex.: RED, CYAN, JEB para ovelha arco-íris). */
    public String dyeColor = "";
    /** Cor secundária (ex.: cor do padrão em peixes tropicais). */
    public String secondColor = "";

    public static MobSpec load(ConfigurationSection s) {
        MobSpec m = new MobSpec();
        if (s == null) return m;
        ConfigurationSection sub = s.getConfigurationSection("mob");
        String p = sub != null ? "" : "mob-";
        ConfigurationSection src = sub != null ? sub : s;
        m.entityType = cleanUpper(src.getString(p + "entity", "ALLAY"), "ALLAY");
        m.behavior = Behavior.parse(src.getString(p + "behavior"), Behavior.FLOAT);
        m.orientation = Orientation.parse(src.getString(p + "orientation"), Orientation.PLAYER);
        m.visibility = Visibility.parse(src.getString(p + "visibility"), Visibility.DEFAULT);
        m.offsetX = TagStyle.clamp(src.getDouble(p + "offset-x", 0.0), -4.0, 4.0);
        m.offsetZ = TagStyle.clamp(src.getDouble(p + "offset-z", 0.0), -4.0, 4.0);
        m.yaw = TagStyle.clamp(src.getDouble(p + "yaw", 0.0), -180.0, 180.0);
        m.pitch = TagStyle.clamp(src.getDouble(p + "pitch", 0.0), -90.0, 90.0);
        m.animationEnabled = src.getBoolean(p + "animation-enabled", true);
        m.nativeAnimation = cleanUpper(src.getString(p + "native-animation", "DEFAULT"), "DEFAULT");
        m.baby = src.getBoolean(p + "baby", false);
        m.variant = cleanId(src.getString(p + "variant", ""));
        m.subVariant = cleanId(src.getString(p + "sub-variant", ""));
        m.dyeColor = cleanUpper(src.getString(p + "dye-color", ""), "");
        m.secondColor = cleanUpper(src.getString(p + "second-color", ""), "");
        return m;
    }

    public void save(ConfigurationSection s) {
        s.set("mob-entity", entityType);
        s.set("mob-behavior", behavior.name());
        s.set("mob-orientation", orientation.name());
        s.set("mob-visibility", visibility.name());
        s.set("mob-offset-x", offsetX);
        s.set("mob-offset-z", offsetZ);
        s.set("mob-yaw", yaw);
        s.set("mob-pitch", pitch);
        s.set("mob-animation-enabled", animationEnabled);
        s.set("mob-native-animation", nativeAnimation == null || nativeAnimation.isBlank() ? "DEFAULT" : nativeAnimation);
        s.set("mob-baby", baby ? Boolean.TRUE : null);
        s.set("mob-variant", emptyToNull(variant));
        s.set("mob-sub-variant", emptyToNull(subVariant));
        s.set("mob-dye-color", emptyToNull(dyeColor));
        s.set("mob-second-color", emptyToNull(secondColor));
    }

    /** Remove chaves de mob quando o efeito não é da categoria MOB. */
    public static void clearKeys(ConfigurationSection s) {
        for (String k : new String[]{
                "mob-entity", "mob-behavior", "mob-orientation", "mob-visibility",
                "mob-offset-x", "mob-offset-z", "mob-yaw", "mob-pitch",
                "mob-animation-enabled", "mob-native-animation",
                "mob-baby", "mob-variant", "mob-sub-variant", "mob-dye-color", "mob-second-color"
        }) {
            s.set(k, null);
        }
    }

    /** Limpa as variações ao trocar de espécie para não herdar valores incompatíveis. */
    public void resetVariants() {
        baby = false;
        variant = "";
        subVariant = "";
        dyeColor = "";
        secondColor = "";
        nativeAnimation = "DEFAULT";
    }

    private static String cleanUpper(String s, String def) {
        if (s == null || s.isBlank()) return def;
        return s.trim().toUpperCase(Locale.ROOT);
    }

    private static String cleanId(String s) {
        return s == null ? "" : s.trim();
    }

    private static String emptyToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
