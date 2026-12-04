package dev.lpextras.visual;

import org.bukkit.Material;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Boss;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Monster;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Catálogo completo e dinâmico dos mobs do Minecraft suportados pela versão atual do servidor.
 *
 * <p>Não limita artificialmente a lista: descobre em tempo de execução todas as entidades {@link Mob}
 * geráveis ({@link EntityType#isSpawnable()}) presentes na API do servidor (incluindo mobs recentes da
 * 1.21.x e 26.x) e organiza em cinco categorias temáticas com nomes em português, ícones e proporções
 * recomendadas para uso junto às tags.</p>
 */
public final class MobCatalog {

    public enum Category {
        ANIMALS("Animais", "Vaca, porco, ovelha, galinha, coelho, cavalo, gato...", Material.WHEAT),
        PASSIVE_SPECIAL("Passivas especiais", "Allay, Sniffer, tartaruga, axolote, papagaio, golfinho...", Material.AMETHYST_SHARD),
        NEUTRAL("Criaturas neutras", "Abelha, lobo, raposa, enderman, panda, urso-polar, golem...", Material.HONEYCOMB),
        HOSTILE("Criaturas hostis", "Zumbi, esqueleto, creeper, aranha, Blaze, Breeze...", Material.IRON_SWORD),
        SPECIAL("Criaturas especiais", "Warden, Wither, Ender Dragon, Elder Guardian...", Material.NETHER_STAR);

        public final String label;
        public final String description;
        public final Material icon;

        Category(String label, String description, Material icon) {
            this.label = label;
            this.description = description;
            this.icon = icon;
        }
    }

    /** Entrada do catálogo representando um mob suportado pelo servidor atual. */
    public record Entry(
            EntityType type,
            String id,
            String label,
            Category category,
            Material icon,
            double defaultScale,
            double defaultHeight,
            boolean invertYaw,
            boolean humanoidSitsAsPassenger
    ) {
        public Class<? extends Mob> mobClass() {
            Class<? extends Entity> ec = type.getEntityClass();
            if (ec != null && Mob.class.isAssignableFrom(ec)) {
                return ec.asSubclass(Mob.class);
            }
            return null;
        }
    }

    private record Meta(Category category, String label, double scale, double height) {}

    private static final Map<String, Meta> KNOWN = new HashMap<>();
    private static final java.util.Set<String> HUMANOID_SITTERS = java.util.Set.of(
            "ZOMBIE", "HUSK", "DROWNED", "ZOMBIE_VILLAGER", "ZOMBIFIED_PIGLIN",
            "SKELETON", "STRAY", "WITHER_SKELETON", "BOGGED", "PARCHED",
            "PIGLIN", "PIGLIN_BRUTE", "VINDICATOR", "EVOKER", "PILLAGER", "ILLUSIONER",
            "WITCH", "VILLAGER", "WANDERING_TRADER", "ENDERMAN", "CREAKING", "GIANT"
    );

    static {
        // 1. Animais
        put("COW", Category.ANIMALS, "Vaca", 0.30, 0.30);
        put("PIG", Category.ANIMALS, "Porco", 0.34, 0.28);
        put("SHEEP", Category.ANIMALS, "Ovelha", 0.32, 0.28);
        put("CHICKEN", Category.ANIMALS, "Galinha", 0.45, 0.26);
        put("RABBIT", Category.ANIMALS, "Coelho", 0.50, 0.25);
        put("HORSE", Category.ANIMALS, "Cavalo", 0.24, 0.30);
        put("DONKEY", Category.ANIMALS, "Burro", 0.26, 0.28);
        put("MULE", Category.ANIMALS, "Mula", 0.25, 0.28);
        put("CAMEL", Category.ANIMALS, "Camelo", 0.20, 0.30);
        put("CAT", Category.ANIMALS, "Gato", 0.45, 0.26);
        put("OCELOT", Category.ANIMALS, "Jaguatirica", 0.44, 0.26);
        put("MOOSHROOM", Category.ANIMALS, "Coguvaca", 0.30, 0.30);
        put("ARMADILLO", Category.ANIMALS, "Tatu", 0.46, 0.26);
        put("FROG", Category.ANIMALS, "Sapo", 0.48, 0.25);
        put("TADPOLE", Category.ANIMALS, "Girino", 0.60, 0.25);
        put("BAT", Category.ANIMALS, "Morcego", 0.50, 0.32);
        put("COD", Category.ANIMALS, "Bacalhau", 0.50, 0.28);
        put("SALMON", Category.ANIMALS, "Salmão", 0.45, 0.28);
        put("TROPICAL_FISH", Category.ANIMALS, "Peixe Tropical", 0.55, 0.28);
        put("PUFFERFISH", Category.ANIMALS, "Baiacu", 0.48, 0.28);
        put("SQUID", Category.ANIMALS, "Lula", 0.32, 0.32);

        // 2. Criaturas passivas especiais
        put("ALLAY", Category.PASSIVE_SPECIAL, "Allay", 0.50, 0.30);
        put("SNIFFER", Category.PASSIVE_SPECIAL, "Sniffer (Farejador)", 0.20, 0.30);
        put("TURTLE", Category.PASSIVE_SPECIAL, "Tartaruga", 0.36, 0.26);
        put("AXOLOTL", Category.PASSIVE_SPECIAL, "Axolote", 0.45, 0.26);
        put("PARROT", Category.PASSIVE_SPECIAL, "Papagaio", 0.50, 0.28);
        put("GLOW_SQUID", Category.PASSIVE_SPECIAL, "Lula-brilhante", 0.32, 0.32);
        put("STRIDER", Category.PASSIVE_SPECIAL, "Lavagante (Strider)", 0.28, 0.28);
        put("SNOW_GOLEM", Category.PASSIVE_SPECIAL, "Golem de Neve", 0.30, 0.28);
        put("VILLAGER", Category.PASSIVE_SPECIAL, "Aldeão", 0.30, 0.28);
        put("WANDERING_TRADER", Category.PASSIVE_SPECIAL, "Vendedor Ambulante", 0.30, 0.28);
        put("SKELETON_HORSE", Category.PASSIVE_SPECIAL, "Cavalo-esqueleto", 0.24, 0.30);
        put("ZOMBIE_HORSE", Category.PASSIVE_SPECIAL, "Cavalo-zumbi", 0.24, 0.30);
        put("HAPPY_GHAST", Category.PASSIVE_SPECIAL, "Happy Ghast", 0.12, 0.34);
        put("COPPER_GOLEM", Category.PASSIVE_SPECIAL, "Golem de Cobre", 0.38, 0.26);
        put("NAUTILUS", Category.PASSIVE_SPECIAL, "Náutilo", 0.38, 0.28);

        // 3. Criaturas neutras
        put("BEE", Category.NEUTRAL, "Abelha", 0.48, 0.30);
        put("WOLF", Category.NEUTRAL, "Lobo", 0.38, 0.26);
        put("FOX", Category.NEUTRAL, "Raposa", 0.42, 0.26);
        put("ENDERMAN", Category.NEUTRAL, "Enderman", 0.22, 0.28);
        put("PANDA", Category.NEUTRAL, "Panda", 0.28, 0.28);
        put("POLAR_BEAR", Category.NEUTRAL, "Urso-polar", 0.26, 0.28);
        put("GOAT", Category.NEUTRAL, "Cabra", 0.34, 0.28);
        put("LLAMA", Category.NEUTRAL, "Lhama", 0.26, 0.28);
        put("TRADER_LLAMA", Category.NEUTRAL, "Lhama do Vendedor", 0.26, 0.28);
        put("DOLPHIN", Category.NEUTRAL, "Golfinho", 0.36, 0.28);
        put("IRON_GOLEM", Category.NEUTRAL, "Golem de Ferro", 0.20, 0.28);
        put("PIGLIN", Category.NEUTRAL, "Piglin", 0.30, 0.28);
        put("ZOMBIFIED_PIGLIN", Category.NEUTRAL, "Piglin-zumbi", 0.30, 0.28);

        // 4. Criaturas hostis
        put("ZOMBIE", Category.HOSTILE, "Zumbi", 0.30, 0.28);
        put("ZOMBIE_VILLAGER", Category.HOSTILE, "Aldeão Zumbi", 0.30, 0.28);
        put("HUSK", Category.HOSTILE, "Zumbi-múmia (Husk)", 0.30, 0.28);
        put("DROWNED", Category.HOSTILE, "Afogado", 0.30, 0.28);
        put("SKELETON", Category.HOSTILE, "Esqueleto", 0.30, 0.28);
        put("STRAY", Category.HOSTILE, "Esqueleto-errante (Stray)", 0.30, 0.28);
        put("WITHER_SKELETON", Category.HOSTILE, "Esqueleto Wither", 0.26, 0.28);
        put("BOGGED", Category.HOSTILE, "Atolado (Bogged)", 0.30, 0.28);
        put("PARCHED", Category.HOSTILE, "Ressequido (Parched)", 0.30, 0.28);
        put("CREEPER", Category.HOSTILE, "Creeper", 0.32, 0.28);
        put("SPIDER", Category.HOSTILE, "Aranha", 0.32, 0.26);
        put("CAVE_SPIDER", Category.HOSTILE, "Aranha das Cavernas", 0.38, 0.26);
        put("BLAZE", Category.HOSTILE, "Blaze", 0.30, 0.30);
        put("BREEZE", Category.HOSTILE, "Breeze", 0.32, 0.30);
        put("CREAKING", Category.HOSTILE, "Rangente (Creaking)", 0.24, 0.28);
        put("SLIME", Category.HOSTILE, "Slime", 0.34, 0.26);
        put("MAGMA_CUBE", Category.HOSTILE, "Cubo de Magma", 0.34, 0.26);
        put("SULFUR_CUBE", Category.HOSTILE, "Cubo de Enxofre", 0.34, 0.26);
        put("GHAST", Category.HOSTILE, "Ghast", 0.12, 0.34);
        put("PHANTOM", Category.HOSTILE, "Phantom", 0.36, 0.32);
        put("WITCH", Category.HOSTILE, "Bruxa", 0.30, 0.28);
        put("PILLAGER", Category.HOSTILE, "Saqueador", 0.30, 0.28);
        put("VINDICATOR", Category.HOSTILE, "Vingador", 0.30, 0.28);
        put("EVOKER", Category.HOSTILE, "Invocador", 0.30, 0.28);
        put("ILLUSIONER", Category.HOSTILE, "Ilusionista", 0.30, 0.28);
        put("VEX", Category.HOSTILE, "Vex", 0.48, 0.30);
        put("RAVAGER", Category.HOSTILE, "Devastador (Ravager)", 0.18, 0.28);
        put("HOGLIN", Category.HOSTILE, "Hoglin", 0.25, 0.28);
        put("ZOGLIN", Category.HOSTILE, "Zoglin", 0.25, 0.28);
        put("PIGLIN_BRUTE", Category.HOSTILE, "Piglin Bruto", 0.30, 0.28);
        put("GUARDIAN", Category.HOSTILE, "Guardião", 0.32, 0.30);
        put("SHULKER", Category.HOSTILE, "Shulker", 0.34, 0.26);
        put("SILVERFISH", Category.HOSTILE, "Traça (Silverfish)", 0.55, 0.24);
        put("ENDERMITE", Category.HOSTILE, "Endermite", 0.55, 0.24);
        put("CAMEL_HUSK", Category.HOSTILE, "Camelo-múmia", 0.20, 0.30);
        put("ZOMBIE_NAUTILUS", Category.HOSTILE, "Náutilo-zumbi", 0.38, 0.28);

        // 5. Criaturas especiais / chefes
        put("WARDEN", Category.SPECIAL, "Warden", 0.18, 0.28);
        put("WITHER", Category.SPECIAL, "Wither", 0.18, 0.32);
        put("ENDER_DRAGON", Category.SPECIAL, "Ender Dragon", 0.08, 0.38);
        put("ELDER_GUARDIAN", Category.SPECIAL, "Elder Guardian", 0.20, 0.32);
        put("GIANT", Category.SPECIAL, "Zumbi Gigante", 0.0625, 0.28);
    }

    private static void put(String id, Category cat, String label, double scale, double height) {
        KNOWN.put(id, new Meta(cat, label, scale, height));
    }

    private static volatile List<Entry> allCached;
    private static volatile Map<String, Entry> byIdCached;
    private static volatile Map<Category, List<Entry>> byCategoryCached;

    private MobCatalog() {}

    private static void ensureLoaded() {
        if (allCached != null) return;
        synchronized (MobCatalog.class) {
            if (allCached != null) return;
            List<Entry> list = new ArrayList<>();
            Map<String, Entry> map = new HashMap<>();
            Map<Category, List<Entry>> byCat = new EnumMap<>(Category.class);
            for (Category c : Category.values()) byCat.put(c, new ArrayList<>());

            for (EntityType et : EntityType.values()) {
                if (!et.isSpawnable()) continue;
                Class<? extends Entity> ec = et.getEntityClass();
                if (ec == null || !Mob.class.isAssignableFrom(ec)) continue;
                String id = et.name();
                Meta meta = KNOWN.get(id);
                Category cat = meta != null ? meta.category : classifyDynamic(ec);
                String label = meta != null ? meta.label : prettify(id);
                double scale = meta != null ? meta.scale : 0.32;
                double height = meta != null ? meta.height : 0.28;
                Material icon = resolveIcon(id);
                boolean invertYaw = "ENDER_DRAGON".equals(id);
                boolean sits = HUMANOID_SITTERS.contains(id);
                Entry entry = new Entry(et, id, label, cat, icon, scale, height, invertYaw, sits);
                list.add(entry);
                map.put(id, entry);
                byCat.get(cat).add(entry);
            }

            Comparator<Entry> cmp = Comparator.comparing(e -> normalize(e.label()));
            list.sort(cmp);
            for (Category c : Category.values()) {
                List<Entry> sub = byCat.get(c);
                sub.sort(cmp);
                byCat.put(c, Collections.unmodifiableList(sub));
            }
            allCached = Collections.unmodifiableList(list);
            byIdCached = Collections.unmodifiableMap(map);
            byCategoryCached = Collections.unmodifiableMap(byCat);
        }
    }

    private static Category classifyDynamic(Class<? extends Entity> ec) {
        if (Boss.class.isAssignableFrom(ec)) return Category.SPECIAL;
        if (Monster.class.isAssignableFrom(ec) || Enemy.class.isAssignableFrom(ec)) return Category.HOSTILE;
        if (Animals.class.isAssignableFrom(ec)) return Category.ANIMALS;
        return Category.PASSIVE_SPECIAL;
    }

    private static Material resolveIcon(String id) {
        Material egg = Material.matchMaterial(id + "_SPAWN_EGG");
        if (egg != null && egg.isItem()) return egg;
        return switch (id) {
            case "ENDER_DRAGON" -> Material.DRAGON_BREATH;
            case "WITHER" -> Material.NETHER_STAR;
            case "GIANT" -> Material.ROTTEN_FLESH;
            case "ILLUSIONER" -> Material.BOW;
            case "IRON_GOLEM" -> Material.IRON_INGOT;
            case "SNOW_GOLEM" -> Material.SNOWBALL;
            default -> Material.NAME_TAG;
        };
    }

    static String prettify(String id) {
        String[] parts = id.toLowerCase(Locale.ROOT).split("_");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
        }
        return sb.toString();
    }

    private static String normalize(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT);
    }

    /** Todos os mobs suportados pela versão atual do servidor, em ordem alfabética. */
    public static List<Entry> all() {
        ensureLoaded();
        return allCached;
    }

    /** Mobs de uma categoria específica. */
    public static List<Entry> byCategory(Category category) {
        ensureLoaded();
        return byCategoryCached.getOrDefault(category, List.of());
    }

    /** Busca um mob pelo nome do EntityType (null se não existir nesta versão do servidor). */
    public static Entry get(String id) {
        if (id == null || id.isBlank()) return null;
        ensureLoaded();
        String key = id.trim().toUpperCase(Locale.ROOT);
        if (key.startsWith("MINECRAFT:")) key = key.substring("MINECRAFT:".length());
        return byIdCached.get(key);
    }

    /** Pesquisa mobs por nome em português, ID técnico ou categoria. */
    public static List<Entry> search(Category category, String query) {
        List<Entry> src = category == null ? all() : byCategory(category);
        if (query == null || query.isBlank()) return src;
        String q = normalize(query.trim());
        List<Entry> out = new ArrayList<>();
        for (Entry e : src) {
            if (normalize(e.label()).contains(q)
                    || e.id().toLowerCase(Locale.ROOT).contains(q)
                    || normalize(e.category().label).contains(q)) {
                out.add(e);
            }
        }
        return out;
    }
}
