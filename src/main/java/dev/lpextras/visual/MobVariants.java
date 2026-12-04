package dev.lpextras.visual;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.DyeColor;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Allay;
import org.bukkit.entity.Axolotl;
import org.bukkit.entity.Bat;
import org.bukkit.entity.Bee;
import org.bukkit.entity.Cat;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.Enderman;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Fox;
import org.bukkit.entity.Frog;
import org.bukkit.entity.Ghast;
import org.bukkit.entity.Goat;
import org.bukkit.entity.Hoglin;
import org.bukkit.entity.Horse;
import org.bukkit.entity.Llama;
import org.bukkit.entity.Mob;
import org.bukkit.entity.MushroomCow;
import org.bukkit.entity.Panda;
import org.bukkit.entity.Parrot;
import org.bukkit.entity.Phantom;
import org.bukkit.entity.Piglin;
import org.bukkit.entity.PiglinAbstract;
import org.bukkit.entity.PolarBear;
import org.bukkit.entity.Pose;
import org.bukkit.entity.PufferFish;
import org.bukkit.entity.Rabbit;
import org.bukkit.entity.Sheep;
import org.bukkit.entity.Shulker;
import org.bukkit.entity.Sittable;
import org.bukkit.entity.Sniffer;
import org.bukkit.entity.Snowman;
import org.bukkit.entity.Spellcaster;
import org.bukkit.entity.Strider;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.TropicalFish;
import org.bukkit.entity.Vex;
import org.bukkit.entity.Villager;
import org.bukkit.entity.Wither;
import org.bukkit.entity.Wolf;
import org.bukkit.entity.Zombie;
import org.bukkit.entity.ZombieVillager;
import org.bukkit.material.Colorable;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Introspecção e aplicação das variações visuais e animações próprias suportadas por cada mob.
 *
 * <p>Garante a regra estrita do sistema: <b>nenhuma opção incompatível é exibida para o mob
 * selecionado</b>, e novas variantes adicionadas pelo servidor (como variantes climáticas da
 * 1.21.5+ e criaturas da 26.x) são descobertas automaticamente via {@link RegistryAccess}.</p>
 */
public final class MobVariants {

    public record Choice(String id, String label) {}

    public record Axis(String label, List<Choice> choices) {}

    private static final Map<String, String> DYE_LABELS = Map.ofEntries(
            Map.entry("WHITE", "Branco"),
            Map.entry("ORANGE", "Laranja"),
            Map.entry("MAGENTA", "Magenta"),
            Map.entry("LIGHT_BLUE", "Azul-claro"),
            Map.entry("YELLOW", "Amarelo"),
            Map.entry("LIME", "Verde-limão"),
            Map.entry("PINK", "Rosa"),
            Map.entry("GRAY", "Cinza"),
            Map.entry("LIGHT_GRAY", "Cinza-claro"),
            Map.entry("CYAN", "Ciano"),
            Map.entry("PURPLE", "Roxo"),
            Map.entry("BLUE", "Azul"),
            Map.entry("BROWN", "Marrom"),
            Map.entry("GREEN", "Verde"),
            Map.entry("RED", "Vermelho"),
            Map.entry("BLACK", "Preto")
    );

    private static final Map<String, String> VARIANT_LABELS = Map.ofEntries(
            // Climáticas (Sapo / Vaca / Porco / Galinha)
            Map.entry("temperate", "Temperado (Padrão)"),
            Map.entry("warm", "Quente (Tropical/Deserto)"),
            Map.entry("cold", "Frio (Neve/Taiga)"),
            // Gatos
            Map.entry("tabby", "Malhado (Tabby)"),
            Map.entry("black", "Preto (Smoking)"),
            Map.entry("red", "Ruivo / Laranja"),
            Map.entry("siamese", "Siamês"),
            Map.entry("british_shorthair", "Pelo Curto Inglês"),
            Map.entry("calico", "Cálico (Tricolor)"),
            Map.entry("persian", "Persa"),
            Map.entry("ragdoll", "Ragdoll"),
            Map.entry("white", "Branco"),
            Map.entry("jellie", "Jellie"),
            Map.entry("all_black", "Preto de Bruxa"),
            // Lobos
            Map.entry("pale", "Clássico (Pálido)"),
            Map.entry("spotted", "Malhado"),
            Map.entry("snowy", "Nevado"),
            Map.entry("ashen", "Cinzento"),
            Map.entry("rusty", "Ferrugem"),
            Map.entry("woods", "Floresta"),
            Map.entry("chestnut", "Castanho"),
            Map.entry("striped", "Listrado"),
            // Aldeões - biomas
            Map.entry("plains", "Planície"),
            Map.entry("desert", "Deserto"),
            Map.entry("jungle", "Selva"),
            Map.entry("savanna", "Savana"),
            Map.entry("snow", "Neve"),
            Map.entry("swamp", "Pântano"),
            Map.entry("taiga", "Taiga"),
            // Aldeões - profissões
            Map.entry("none", "Sem profissão"),
            Map.entry("armorer", "Armeiro"),
            Map.entry("butcher", "Açougueiro"),
            Map.entry("cartographer", "Cartógrafo"),
            Map.entry("cleric", "Clérigo"),
            Map.entry("farmer", "Fazendeiro"),
            Map.entry("fisherman", "Pescador"),
            Map.entry("fletcher", "Flecheiro"),
            Map.entry("leatherworker", "Coureiro"),
            Map.entry("librarian", "Bibliotecário"),
            Map.entry("mason", "Pedreiro"),
            Map.entry("nitwit", "Simplório"),
            Map.entry("shepherd", "Pastor"),
            Map.entry("toolsmith", "Ferreiro de Ferramentas"),
            Map.entry("weaponsmith", "Armeiro de Armas")
    );

    private MobVariants() {}

    /** O mob suporta versão bebê e adulto? */
    public static boolean supportsBaby(EntityType type) {
        if (type == null || type.getEntityClass() == null) return false;
        return Ageable.class.isAssignableFrom(type.getEntityClass());
    }

    /** Variante principal suportada pelo mob (null quando não aplicável). */
    public static Axis primaryVariant(EntityType type) {
        if (type == null) return null;
        String id = type.name();
        return switch (id) {
            case "CAT" -> registryAxis("Tipo de gato", "CAT_VARIANT");
            case "WOLF" -> registryAxis("Tipo de lobo", "WOLF_VARIANT");
            case "HORSE" -> new Axis("Cor do cavalo", List.of(
                    new Choice("WHITE", "Branco"),
                    new Choice("CREAMY", "Creme"),
                    new Choice("CHESTNUT", "Alazão"),
                    new Choice("BROWN", "Castanho"),
                    new Choice("BLACK", "Preto"),
                    new Choice("GRAY", "Cinza / Tordilho"),
                    new Choice("DARK_BROWN", "Castanho-escuro")));
            case "AXOLOTL" -> new Axis("Variante de axolote", List.of(
                    new Choice("LUCY", "Rosa (Lucy)"),
                    new Choice("WILD", "Marrom (Selvagem)"),
                    new Choice("GOLD", "Dourado"),
                    new Choice("CYAN", "Ciano"),
                    new Choice("BLUE", "Azul Raro")));
            case "FOX" -> new Axis("Variante de raposa", List.of(
                    new Choice("RED", "Vermelha"),
                    new Choice("SNOW", "Ártica (Branca)")));
            case "FROG" -> registryAxis("Variante de sapo", "FROG_VARIANT");
            case "RABBIT" -> new Axis("Tipo de coelho", List.of(
                    new Choice("BROWN", "Marrom"),
                    new Choice("WHITE", "Branco"),
                    new Choice("BLACK", "Preto"),
                    new Choice("BLACK_AND_WHITE", "Preto e Branco"),
                    new Choice("GOLD", "Dourado"),
                    new Choice("SALT_AND_PEPPER", "Sal e Pimenta"),
                    new Choice("THE_KILLER_BUNNY", "Coelho Assassino")));
            case "PARROT" -> new Axis("Cor do papagaio", List.of(
                    new Choice("RED", "Vermelho"),
                    new Choice("BLUE", "Azul"),
                    new Choice("GREEN", "Verde"),
                    new Choice("CYAN", "Ciano"),
                    new Choice("GRAY", "Cinza")));
            case "LLAMA", "TRADER_LLAMA" -> new Axis("Cor da lhama", List.of(
                    new Choice("CREAMY", "Creme"),
                    new Choice("WHITE", "Branca"),
                    new Choice("BROWN", "Marrom"),
                    new Choice("GRAY", "Cinza")));
            case "MOOSHROOM" -> new Axis("Variante de coguvaca", List.of(
                    new Choice("RED", "Vermelha"),
                    new Choice("BROWN", "Marrom")));
            case "PANDA" -> new Axis("Personalidade / gene", List.of(
                    new Choice("NORMAL", "Normal"),
                    new Choice("LAZY", "Preguiçoso (Sorridente)"),
                    new Choice("WORRIED", "Preocupado"),
                    new Choice("PLAYFUL", "Brincalhão"),
                    new Choice("BROWN", "Marrom Raro"),
                    new Choice("WEAK", "Fraco"),
                    new Choice("AGGRESSIVE", "Bravo")));
            case "VILLAGER", "ZOMBIE_VILLAGER" -> registryAxis("Profissão", "VILLAGER_PROFESSION");
            case "TROPICAL_FISH" -> enumAxis("Padrão do peixe", TropicalFish.Pattern.class);
            case "SLIME", "MAGMA_CUBE", "SULFUR_CUBE" -> new Axis("Tamanho do cubo", List.of(
                    new Choice("1", "Pequeno (1)"),
                    new Choice("2", "Médio (2)"),
                    new Choice("3", "Grande (3)")));
            case "PHANTOM" -> new Axis("Envergadura", List.of(
                    new Choice("0", "Padrão"),
                    new Choice("2", "Médio"),
                    new Choice("5", "Grande")));
            case "CREEPER" -> new Axis("Carga elétrica", List.of(
                    new Choice("NORMAL", "Normal"),
                    new Choice("POWERED", "Carregado (Aura elétrica)")));
            case "WITHER" -> new Axis("Escudo de energia", List.of(
                    new Choice("NORMAL", "Normal"),
                    new Choice("SHIELDED", "Com escudo azul translúcido")));
            case "SNOW_GOLEM" -> new Axis("Cabeça", List.of(
                    new Choice("PUMPKIN", "Com abóbora"),
                    new Choice("DERP", "Sem abóbora")));
            case "GOAT" -> new Axis("Chifres", List.of(
                    new Choice("BOTH", "Ambos os chifres"),
                    new Choice("LEFT", "Apenas chifre esquerdo"),
                    new Choice("RIGHT", "Apenas chifre direito"),
                    new Choice("NONE", "Sem chifres")));
            case "BOGGED" -> new Axis("Cogumelos", List.of(
                    new Choice("NORMAL", "Com cogumelos"),
                    new Choice("SHEARED", "Tosquiado")));
            case "COW" -> registryAxis("Variante climática", "COW_VARIANT");
            case "PIG" -> registryAxis("Variante climática", "PIG_VARIANT");
            case "CHICKEN" -> registryAxis("Variante climática", "CHICKEN_VARIANT");
            case "ZOMBIE_NAUTILUS" -> registryAxis("Variante", "ZOMBIE_NAUTILUS_VARIANT");
            case "SALMON" -> dynamicEnumAxis(type, "Tamanho do salmão", "setVariant");
            case "COPPER_GOLEM" -> new Axis("Oxidação do cobre", List.of(
                    new Choice("UNAFFECTED", "Cobre polido"),
                    new Choice("EXPOSED", "Exposto"),
                    new Choice("WEATHERED", "Desgastado"),
                    new Choice("OXIDIZED", "Oxidado (Verde)")));
            default -> null;
        };
    }

    /** Variante secundária suportada pelo mob (null quando não aplicável). */
    public static Axis secondaryVariant(EntityType type) {
        if (type == null) return null;
        return switch (type.name()) {
            case "HORSE" -> new Axis("Marcações / pelagem", List.of(
                    new Choice("NONE", "Sem manchas"),
                    new Choice("WHITE", "Patas e focinho brancos"),
                    new Choice("WHITEFIELD", "Malhado branco"),
                    new Choice("WHITE_DOTS", "Pintas brancas"),
                    new Choice("BLACK_DOTS", "Pintas pretas")));
            case "VILLAGER", "ZOMBIE_VILLAGER" -> registryAxis("Traje de bioma", "VILLAGER_TYPE");
            case "SHEEP" -> new Axis("Tosquia", List.of(
                    new Choice("WOOL", "Com lã"),
                    new Choice("SHEARED", "Tosquiada")));
            default -> null;
        };
    }

    /** Cor primária / coleira suportada pelo mob (null quando não aplicável). */
    public static Axis primaryColor(EntityType type) {
        if (type == null) return null;
        return switch (type.name()) {
            case "SHEEP" -> {
                List<Choice> c = new ArrayList<>(dyeChoices());
                c.add(new Choice("JEB", "🌈 Arco-íris animado (jeb_)"));
                yield new Axis("Cor da lã", c);
            }
            case "SHULKER" -> {
                List<Choice> c = new ArrayList<>();
                c.add(new Choice("DEFAULT", "Roxo natural"));
                c.addAll(dyeChoices());
                yield new Axis("Cor da casca", c);
            }
            case "CAT", "WOLF" -> {
                List<Choice> c = new ArrayList<>();
                c.add(new Choice("NONE", "Sem coleira"));
                c.addAll(dyeChoices());
                yield new Axis("Cor da coleira", c);
            }
            case "TROPICAL_FISH" -> new Axis("Cor do corpo", dyeChoices());
            default -> null;
        };
    }

    /** Cor secundária suportada pelo mob (null quando não aplicável). */
    public static Axis secondaryColor(EntityType type) {
        if (type != null && "TROPICAL_FISH".equals(type.name())) {
            return new Axis("Cor do padrão", dyeChoices());
        }
        return null;
    }

    /**
     * Animações/posturas próprias selecionáveis para o mob (lista vazia quando o mob possui apenas
     * sua animação natural padrão controlada pelo interruptor "Animação ativada").
     */
    public static List<Choice> nativeAnimations(EntityType type) {
        if (type == null) return List.of();
        return switch (type.name()) {
            case "ALLAY" -> List.of(
                    new Choice("DEFAULT", "Voando suave (Padrão)"),
                    new Choice("DANCING", "Dançando / pirueta musical"));
            case "WARDEN" -> List.of(
                    new Choice("DEFAULT", "Batimento padrão"),
                    new Choice("ROARING", "Rugindo"),
                    new Choice("SNIFFING", "Farejando"),
                    new Choice("EMERGING", "Emergindo do solo"),
                    new Choice("TENDRILS", "Antenas vibrando"),
                    new Choice("SONIC_BOOM", "Ataque sônico periódico"));
            case "SNIFFER" -> List.of(
                    new Choice("DEFAULT", "Calmo (Padrão)"),
                    new Choice("FEELING_HAPPY", "Feliz (Orelhas abanando)"),
                    new Choice("SNIFFING", "Farejando o ar"),
                    new Choice("SCENTING", "Sentindo aroma"));
            case "BREEZE" -> List.of(
                    new Choice("DEFAULT", "Vórtice de vento (Padrão)"),
                    new Choice("SHOOTING", "Disparando rajada"),
                    new Choice("INHALING", "Inspirando vento"),
                    new Choice("SLIDING", "Deslizando"));
            case "FROG" -> List.of(
                    new Choice("DEFAULT", "Padrão"),
                    new Choice("CROAKING", "Coaxando (Papo inflado)"),
                    new Choice("USING_TONGUE", "Língua estendida"),
                    new Choice("LONG_JUMPING", "Salto no ar"));
            case "ARMADILLO" -> hasMethod(type, "rollUp") ? List.of(
                    new Choice("DEFAULT", "Aberto (Padrão)"),
                    new Choice("ROLLED", "Enrolado na carapaça")) : List.of();
            case "FOX" -> List.of(
                    new Choice("DEFAULT", "Em pé (Padrão)"),
                    new Choice("SITTING", "Sentada"),
                    new Choice("SLEEPING", "Dormindo enrolada"),
                    new Choice("CROUCHING", "Espreitando agachada"),
                    new Choice("FACEPLANTED", "Focinho enterrado"));
            case "CAT" -> List.of(
                    new Choice("DEFAULT", "Em pé (Padrão)"),
                    new Choice("SITTING", "Sentado"),
                    new Choice("LYING", "Deitado relaxando"));
            case "WOLF" -> List.of(
                    new Choice("DEFAULT", "Em pé (Padrão)"),
                    new Choice("SITTING", "Sentado"),
                    new Choice("INTERESTED", "Cabeça inclinada curiosa"),
                    new Choice("ANGRY", "Bravo (Olhos vermelhos)"),
                    new Choice("SHAKING", "Sacudindo o pelo"));
            case "PARROT", "CAMEL", "CAMEL_HUSK" -> List.of(
                    new Choice("DEFAULT", "Em pé / Padrão"),
                    new Choice("SITTING", "Sentado"));
            case "PANDA" -> List.of(
                    new Choice("DEFAULT", "Em pé (Padrão)"),
                    new Choice("SITTING", "Sentado"),
                    new Choice("ON_BACK", "Deitado de costas"),
                    new Choice("ROLLING", "Cambalhota / Rolando"),
                    new Choice("EATING", "Comendo"));
            case "BAT" -> List.of(
                    new Choice("DEFAULT", "Voando (Asas abertas)"),
                    new Choice("RESTING", "Pendurado de cabeça para baixo"));
            case "AXOLOTL" -> List.of(
                    new Choice("DEFAULT", "Nadando ativo"),
                    new Choice("PLAYING_DEAD", "Fingindo de morto"));
            case "POLAR_BEAR" -> List.of(
                    new Choice("DEFAULT", "Em quatro patas"),
                    new Choice("STANDING", "Ergendo-se nas patas traseiras"));
            case "HORSE", "DONKEY", "MULE", "SKELETON_HORSE", "ZOMBIE_HORSE" -> List.of(
                    new Choice("DEFAULT", "Em pé (Padrão)"),
                    new Choice("REARING", "Empinado"),
                    new Choice("GRAZING", "Pastando"));
            case "PIGLIN" -> List.of(
                    new Choice("DEFAULT", "Normal"),
                    new Choice("DANCING", "Dança da vitória"),
                    new Choice("CROSSBOW", "Mirando besta"));
            case "ZOMBIE", "HUSK", "DROWNED", "ZOMBIE_VILLAGER", "ZOMBIFIED_PIGLIN" -> List.of(
                    new Choice("DEFAULT", "Normal"),
                    new Choice("AGGRESSIVE", "Braços erguidos"),
                    new Choice("SWING", "Golpeando periodicamente"));
            case "SKELETON", "STRAY", "WITHER_SKELETON", "BOGGED", "PARCHED", "VINDICATOR", "PILLAGER" -> List.of(
                    new Choice("DEFAULT", "Normal"),
                    new Choice("AGGRESSIVE", "Postura de combate"),
                    new Choice("SWING", "Golpeando periodicamente"));
            case "EVOKER", "ILLUSIONER" -> List.of(
                    new Choice("DEFAULT", "Normal"),
                    new Choice("SPELLCASTING", "Conjurando magia"));
            case "IRON_GOLEM" -> List.of(
                    new Choice("DEFAULT", "Sentinela (Padrão)"),
                    new Choice("FLOWER", "Oferecendo flor (Papoula)"),
                    new Choice("ATTACK", "Balanço de ataque periódico"));
            case "ENDERMAN" -> List.of(
                    new Choice("DEFAULT", "Calmo"),
                    new Choice("SCREAMING", "Gritando (Mandíbula aberta)"));
            case "SHULKER" -> List.of(
                    new Choice("DEFAULT", "Fechado"),
                    new Choice("PEEK", "Espiando entreaberto"),
                    new Choice("OPEN", "Totalmente aberto"));
            case "PUFFERFISH" -> List.of(
                    new Choice("DEFAULT", "Totalmente inflado"),
                    new Choice("HALF", "Meio inflado"),
                    new Choice("SMALL", "Desinflado"));
            case "STRIDER" -> List.of(
                    new Choice("DEFAULT", "Quente (Vermelho)"),
                    new Choice("SHIVERING", "Tremendo de frio (Roxo)"));
            case "BEE" -> List.of(
                    new Choice("DEFAULT", "Voando calma"),
                    new Choice("NECTAR", "Com pólen dourado"),
                    new Choice("ANGRY", "Zangada (Olhos vermelhos)"));
            case "GHAST", "VEX" -> List.of(
                    new Choice("DEFAULT", "Calmo"),
                    new Choice("CHARGING", "Atacando / Investida"));
            case "BLAZE" -> List.of(
                    new Choice("DEFAULT", "Normal (Hastes girando)"),
                    new Choice("BLAZING", "Em chamas intensas"));
            case "CREEPER" -> List.of(
                    new Choice("DEFAULT", "Normal"),
                    new Choice("IGNITED", "Inflando prestes a explodir"));
            case "RAVAGER" -> List.of(
                    new Choice("DEFAULT", "Normal"),
                    new Choice("ROARING", "Rugindo"),
                    new Choice("ATTACK", "Mordida periódica"));
            default -> List.of();
        };
    }

    /**
     * Aplica todas as propriedades visuais, segurança sem-IA, variações e postura própria
     * diretamente na entidade modelo (não adicionada ao mundo).
     */
    @SuppressWarnings({"unchecked", "rawtypes", "deprecation"})
    public static void apply(Entity entity, MobSpec spec, boolean glow) {
        entity.setSilent(true);
        entity.setGravity(false);
        entity.setInvulnerable(true);
        entity.setPersistent(false);
        entity.setGlowing(glow);
        entity.setCustomNameVisible(false);
        if (entity instanceof Mob mob) {
            mob.setAI(false);
            mob.setCollidable(false);
            mob.setAware(false);
        }
        // Evita tremor de conversão no Overworld
        if (entity instanceof PiglinAbstract pig) pig.setImmuneToZombification(true);
        if (entity instanceof Hoglin hog) hog.setImmuneToZombification(true);

        EntityType type = entity.getType();
        if (supportsBaby(type) && entity instanceof Ageable age) {
            if (spec.baby) age.setBaby();
            else age.setAdult();
        }

        // ---------------- Variante principal ----------------
        String v = spec.variant == null ? "" : spec.variant.trim();
        String vu = v.toUpperCase(Locale.ROOT);
        switch (type.name()) {
            case "CAT" -> {
                if (entity instanceof Cat cat && !v.isEmpty()) {
                    Cat.Type ct = lookupRegistry("CAT_VARIANT", v);
                    if (ct != null) cat.setCatType(ct);
                }
            }
            case "WOLF" -> {
                if (entity instanceof Wolf wolf && !v.isEmpty()) {
                    Wolf.Variant wv = lookupRegistry("WOLF_VARIANT", v);
                    if (wv != null) wolf.setVariant(wv);
                }
            }
            case "HORSE" -> {
                if (entity instanceof Horse horse) {
                    Horse.Color hc = parseEnum(Horse.Color.class, vu);
                    if (hc != null) horse.setColor(hc);
                    Horse.Style hs = parseEnum(Horse.Style.class, spec.subVariant);
                    if (hs != null) horse.setStyle(hs);
                }
            }
            case "AXOLOTL" -> {
                if (entity instanceof Axolotl ax) {
                    Axolotl.Variant av = parseEnum(Axolotl.Variant.class, vu);
                    if (av != null) ax.setVariant(av);
                }
            }
            case "FOX" -> {
                if (entity instanceof Fox fox) {
                    Fox.Type ft = parseEnum(Fox.Type.class, vu);
                    if (ft != null) fox.setFoxType(ft);
                }
            }
            case "FROG" -> {
                if (entity instanceof Frog frog && !v.isEmpty()) {
                    Frog.Variant fv = lookupRegistry("FROG_VARIANT", v);
                    if (fv != null) frog.setVariant(fv);
                }
            }
            case "RABBIT" -> {
                if (entity instanceof Rabbit rab) {
                    Rabbit.Type rt = parseEnum(Rabbit.Type.class, vu);
                    if (rt != null) rab.setRabbitType(rt);
                }
            }
            case "PARROT" -> {
                if (entity instanceof Parrot par) {
                    Parrot.Variant pv = parseEnum(Parrot.Variant.class, vu);
                    if (pv != null) par.setVariant(pv);
                }
            }
            case "LLAMA", "TRADER_LLAMA" -> {
                if (entity instanceof Llama ll) {
                    Llama.Color lc = parseEnum(Llama.Color.class, vu);
                    if (lc != null) ll.setColor(lc);
                }
            }
            case "MOOSHROOM" -> {
                if (entity instanceof MushroomCow mc) {
                    MushroomCow.Variant mv = parseEnum(MushroomCow.Variant.class, vu);
                    if (mv != null) mc.setVariant(mv);
                }
            }
            case "PANDA" -> {
                if (entity instanceof Panda pan) {
                    Panda.Gene pg = parseEnum(Panda.Gene.class, vu);
                    if (pg != null) {
                        pan.setMainGene(pg);
                        pan.setHiddenGene(pg);
                    }
                }
            }
            case "VILLAGER" -> {
                if (entity instanceof Villager vil) {
                    Villager.Profession prof = lookupRegistry("VILLAGER_PROFESSION", v);
                    if (prof != null) vil.setProfession(prof);
                    Villager.Type vt = lookupRegistry("VILLAGER_TYPE", spec.subVariant);
                    if (vt != null) vil.setVillagerType(vt);
                }
            }
            case "ZOMBIE_VILLAGER" -> {
                if (entity instanceof ZombieVillager zv) {
                    Villager.Profession prof = lookupRegistry("VILLAGER_PROFESSION", v);
                    if (prof != null) zv.setVillagerProfession(prof);
                    Villager.Type vt = lookupRegistry("VILLAGER_TYPE", spec.subVariant);
                    if (vt != null) zv.setVillagerType(vt);
                }
            }
            case "TROPICAL_FISH" -> {
                if (entity instanceof TropicalFish tf) {
                    TropicalFish.Pattern pat = parseEnum(TropicalFish.Pattern.class, vu);
                    if (pat != null) tf.setPattern(pat);
                    DyeColor bc = parseEnum(DyeColor.class, spec.dyeColor);
                    if (bc != null) tf.setBodyColor(bc);
                    DyeColor pc = parseEnum(DyeColor.class, spec.secondColor);
                    if (pc != null) tf.setPatternColor(pc);
                }
            }
            case "SLIME", "MAGMA_CUBE", "SULFUR_CUBE" -> {
                int sz = parseInt(v, 1);
                invoke(entity, "setSize", int.class, Math.max(1, Math.min(4, sz)));
            }
            case "PHANTOM" -> {
                if (entity instanceof Phantom ph && !v.isEmpty()) {
                    ph.setSize(Math.max(0, Math.min(8, parseInt(v, 0))));
                }
            }
            case "CREEPER" -> {
                if (entity instanceof Creeper cr) cr.setPowered("POWERED".equals(vu));
            }
            case "WITHER" -> {
                if (entity instanceof Wither wi) wi.setInvulnerableTicks("SHIELDED".equals(vu) ? 800 : 0);
            }
            case "SNOW_GOLEM" -> {
                if (entity instanceof Snowman sm) sm.setDerp("DERP".equals(vu));
            }
            case "GOAT" -> {
                if (entity instanceof Goat goat && !vu.isEmpty()) {
                    goat.setLeftHorn(vu.equals("BOTH") || vu.equals("LEFT"));
                    goat.setRightHorn(vu.equals("BOTH") || vu.equals("RIGHT"));
                }
            }
            case "BOGGED" -> {
                if ("SHEARED".equals(vu)) invoke(entity, "setSheared", boolean.class, true);
            }
            case "COW" -> applyDynamicRegistryVariant(entity, "COW_VARIANT", v);
            case "PIG" -> applyDynamicRegistryVariant(entity, "PIG_VARIANT", v);
            case "CHICKEN" -> applyDynamicRegistryVariant(entity, "CHICKEN_VARIANT", v);
            case "ZOMBIE_NAUTILUS" -> applyDynamicRegistryVariant(entity, "ZOMBIE_NAUTILUS_VARIANT", v);
            case "SALMON" -> applyDynamicEnumSetter(entity, "setVariant", vu);
            case "COPPER_GOLEM" -> applyDynamicEnumSetter(entity, "setWeatheringState", vu);
            default -> { }
        }

        // ---------------- Cores / Coleiras / Tosquia ----------------
        if (entity instanceof Sheep sheep) {
            if ("JEB".equalsIgnoreCase(spec.dyeColor)) {
                sheep.setCustomName("jeb_");
                sheep.setCustomNameVisible(false);
            } else {
                DyeColor dc = parseEnum(DyeColor.class, spec.dyeColor);
                if (dc != null) sheep.setColor(dc);
            }
            if ("SHEARED".equalsIgnoreCase(spec.subVariant)) sheep.setSheared(true);
        } else if (entity instanceof Shulker shulker) {
            if ("DEFAULT".equalsIgnoreCase(spec.dyeColor) || spec.dyeColor == null || spec.dyeColor.isBlank()) {
                shulker.setColor(null);
            } else {
                DyeColor dc = parseEnum(DyeColor.class, spec.dyeColor);
                if (dc != null) shulker.setColor(dc);
            }
        } else if ((entity instanceof Cat || entity instanceof Wolf) && entity instanceof Tameable tame) {
            DyeColor dc = parseEnum(DyeColor.class, spec.dyeColor);
            if (dc != null) {
                tame.setTamed(true);
                if (entity instanceof Cat cat) cat.setCollarColor(dc);
                if (entity instanceof Wolf wolf) wolf.setCollarColor(dc);
            }
        }

        // ---------------- Animações / posturas próprias ----------------
        applyNativeAnimation(entity, spec.animationEnabled ? spec.nativeAnimation : "STATIC_POSE");
    }

    private static void applyNativeAnimation(Entity entity, String animRaw) {
        String anim = animRaw == null ? "DEFAULT" : animRaw.trim().toUpperCase(Locale.ROOT);
        if ("STATIC_POSE".equals(anim)) {
            if (entity instanceof Bat bat) bat.setAwake(false);
            if (entity instanceof PufferFish pf) pf.setPuffState(1);
            return;
        }
        switch (entity.getType().name()) {
            case "ALLAY" -> {
                if (entity instanceof Allay al && "DANCING".equals(anim)) al.startDancing();
            }
            case "WARDEN" -> {
                switch (anim) {
                    case "ROARING" -> setPoseSafe(entity, "ROARING");
                    case "SNIFFING" -> setPoseSafe(entity, "SNIFFING");
                    case "EMERGING" -> setPoseSafe(entity, "EMERGING");
                    default -> { }
                }
            }
            case "SNIFFER" -> {
                if (entity instanceof Sniffer sn) {
                    Sniffer.State st = parseEnum(Sniffer.State.class, anim);
                    if (st != null) sn.setState(st);
                }
            }
            case "BREEZE" -> {
                switch (anim) {
                    case "SHOOTING" -> setPoseSafe(entity, "SHOOTING");
                    case "INHALING" -> setPoseSafe(entity, "INHALING");
                    case "SLIDING" -> setPoseSafe(entity, "SLIDING");
                    default -> { }
                }
            }
            case "FROG" -> {
                switch (anim) {
                    case "CROAKING" -> setPoseSafe(entity, "CROAKING");
                    case "USING_TONGUE" -> setPoseSafe(entity, "USING_TONGUE");
                    case "LONG_JUMPING" -> setPoseSafe(entity, "LONG_JUMPING");
                    default -> { }
                }
            }
            case "ARMADILLO" -> {
                if ("ROLLED".equals(anim)) invokeNoArgs(entity, "rollUp");
            }
            case "FOX" -> {
                if (entity instanceof Fox fox) {
                    switch (anim) {
                        case "SITTING" -> fox.setSitting(true);
                        case "SLEEPING" -> fox.setSleeping(true);
                        case "CROUCHING" -> fox.setCrouching(true);
                        case "FACEPLANTED" -> fox.setFaceplanted(true);
                        default -> { }
                    }
                }
            }
            case "CAT" -> {
                if (entity instanceof Cat cat) {
                    if ("SITTING".equals(anim)) cat.setSitting(true);
                    else if ("LYING".equals(anim)) cat.setLyingDown(true);
                }
            }
            case "WOLF" -> {
                if (entity instanceof Wolf wolf) {
                    switch (anim) {
                        case "SITTING" -> wolf.setSitting(true);
                        case "INTERESTED" -> wolf.setInterested(true);
                        case "ANGRY" -> wolf.setAngry(true);
                        default -> { }
                    }
                }
            }
            case "PARROT", "CAMEL", "CAMEL_HUSK" -> {
                if ("SITTING".equals(anim) && entity instanceof Sittable sit) sit.setSitting(true);
            }
            case "PANDA" -> {
                if (entity instanceof Panda pan) {
                    switch (anim) {
                        case "SITTING" -> pan.setSitting(true);
                        case "ON_BACK" -> pan.setOnBack(true);
                        case "ROLLING" -> pan.setRolling(true);
                        case "EATING" -> pan.setEating(true);
                        default -> { }
                    }
                }
            }
            case "BAT" -> {
                if (entity instanceof Bat bat) bat.setAwake(!"RESTING".equals(anim));
            }
            case "AXOLOTL" -> {
                if (entity instanceof Axolotl ax && "PLAYING_DEAD".equals(anim)) ax.setPlayingDead(true);
            }
            case "POLAR_BEAR" -> {
                if (entity instanceof PolarBear pb && "STANDING".equals(anim)) pb.setStanding(true);
            }
            case "HORSE", "DONKEY", "MULE", "SKELETON_HORSE", "ZOMBIE_HORSE" -> {
                if (entity instanceof AbstractHorse ah) {
                    if ("REARING".equals(anim)) ah.setRearing(true);
                    else if ("GRAZING".equals(anim)) ah.setEatingGrass(true);
                }
            }
            case "PIGLIN" -> {
                if (entity instanceof Piglin pig) {
                    if ("DANCING".equals(anim)) pig.setDancing(true);
                    else if ("CROSSBOW".equals(anim)) pig.setChargingCrossbow(true);
                }
            }
            case "ZOMBIE", "HUSK", "DROWNED", "ZOMBIE_VILLAGER", "ZOMBIFIED_PIGLIN" -> {
                if ("AGGRESSIVE".equals(anim) && entity instanceof Zombie z) {
                    invoke(z, "setArmsRaised", boolean.class, true);
                    if (entity instanceof Mob m) invoke(m, "setAggressive", boolean.class, true);
                }
            }
            case "SKELETON", "STRAY", "WITHER_SKELETON", "BOGGED", "PARCHED", "VINDICATOR", "PILLAGER" -> {
                if ("AGGRESSIVE".equals(anim) && entity instanceof Mob m) {
                    invoke(m, "setAggressive", boolean.class, true);
                }
            }
            case "EVOKER", "ILLUSIONER" -> {
                if ("SPELLCASTING".equals(anim) && entity instanceof Spellcaster sc) {
                    sc.setSpell(Spellcaster.Spell.SUMMON_VEX);
                }
            }
            case "ENDERMAN" -> {
                if (entity instanceof Enderman em && "SCREAMING".equals(anim)) em.setScreaming(true);
            }
            case "SHULKER" -> {
                if (entity instanceof Shulker sh) {
                    if ("PEEK".equals(anim)) sh.setPeek(0.35f);
                    else if ("OPEN".equals(anim)) sh.setPeek(1.0f);
                    else sh.setPeek(0.0f);
                }
            }
            case "PUFFERFISH" -> {
                if (entity instanceof PufferFish pf) {
                    pf.setPuffState(switch (anim) {
                        case "SMALL" -> 0;
                        case "HALF" -> 1;
                        default -> 2;
                    });
                }
            }
            case "STRIDER" -> {
                if (entity instanceof Strider st && "SHIVERING".equals(anim)) st.setShivering(true);
            }
            case "BEE" -> {
                if (entity instanceof Bee bee) {
                    if ("NECTAR".equals(anim)) bee.setHasNectar(true);
                    else if ("ANGRY".equals(anim)) bee.setAnger(10000);
                }
            }
            case "GHAST" -> {
                if (entity instanceof Ghast gh && "CHARGING".equals(anim)) gh.setCharging(true);
            }
            case "VEX" -> {
                if (entity instanceof Vex vx && "CHARGING".equals(anim)) vx.setCharging(true);
            }
            case "BLAZE" -> {
                if ("BLAZING".equals(anim)) entity.setVisualFire(true);
            }
            case "CREEPER" -> {
                if (entity instanceof Creeper cr && "IGNITED".equals(anim)) cr.setIgnited(true);
            }
            case "RAVAGER" -> {
                if ("ROARING".equals(anim)) setPoseSafe(entity, "ROARING");
            }
            default -> { }
        }
    }

    /**
     * Evento periódico de entidade para animações nativas disparadas por pacote (-1 = nenhum).
     * Retorna código &gt;= 0 para {@code EntityEventPacket}, ou {@code -100} para {@code AnimatePacket(SWING)}.
     */
    public static int periodicEvent(EntityType type, MobSpec spec, long tick) {
        if (!spec.animationEnabled || spec.nativeAnimation == null) return -1;
        String anim = spec.nativeAnimation.toUpperCase(Locale.ROOT);
        long period = Math.max(20L, Math.round(60.0 / Math.max(0.2, 1.0)));
        return switch (type.name()) {
            case "WARDEN" -> {
                if ("TENDRILS".equals(anim) && tick % 25 == 0) yield 61;
                if ("SONIC_BOOM".equals(anim) && tick % 80 == 0) yield 62;
                yield -1;
            }
            case "IRON_GOLEM" -> {
                if ("FLOWER".equals(anim) && tick % 180 == 2) yield 11;
                if ("ATTACK".equals(anim) && tick % 40 == 0) yield 4;
                yield -1;
            }
            case "RAVAGER" -> ("ATTACK".equals(anim) && tick % 40 == 0) ? 4 : -1;
            case "WOLF" -> ("SHAKING".equals(anim) && tick % 50 == 0) ? 8 : -1;
            default -> ("SWING".equals(anim) && tick % period == 0) ? -100 : -1;
        };
    }

    // --------------------------------------------------------- helpers de registro / reflexão

    private static List<Choice> dyeChoices() {
        List<Choice> out = new ArrayList<>();
        for (DyeColor dc : DyeColor.values()) {
            out.add(new Choice(dc.name(), DYE_LABELS.getOrDefault(dc.name(), MobCatalog.prettify(dc.name()))));
        }
        return out;
    }

    private static <E extends Enum<E>> Axis enumAxis(String label, Class<E> cls) {
        List<Choice> out = new ArrayList<>();
        for (E e : cls.getEnumConstants()) out.add(new Choice(e.name(), MobCatalog.prettify(e.name())));
        return out.isEmpty() ? null : new Axis(label, out);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Axis registryAxis(String label, String registryKeyField) {
        try {
            Field f = RegistryKey.class.getField(registryKeyField);
            RegistryKey rk = (RegistryKey) f.get(null);
            Registry<Keyed> reg = RegistryAccess.registryAccess().getRegistry(rk);
            List<Choice> out = new ArrayList<>();
            for (Keyed item : reg) {
                NamespacedKey key = reg.getKey(item);
                if (key == null) key = item.getKey();
                String k = key.getKey();
                String nice = VARIANT_LABELS.getOrDefault(k.toLowerCase(Locale.ROOT), MobCatalog.prettify(k));
                out.add(new Choice(k, nice));
            }
            return out.isEmpty() ? null : new Axis(label, out);
        } catch (Throwable ignored) {
            return null;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static <T extends Keyed> T lookupRegistry(String registryKeyField, String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            Field f = RegistryKey.class.getField(registryKeyField);
            RegistryKey rk = (RegistryKey) f.get(null);
            Registry<T> reg = RegistryAccess.registryAccess().getRegistry(rk);
            String clean = raw.trim().toLowerCase(Locale.ROOT);
            NamespacedKey key = clean.contains(":") ? NamespacedKey.fromString(clean) : NamespacedKey.minecraft(clean);
            return key == null ? null : reg.get(key);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void applyDynamicRegistryVariant(Entity entity, String registryKeyField, String raw) {
        Object val = lookupRegistry(registryKeyField, raw);
        if (val == null) return;
        for (Method m : entity.getClass().getMethods()) {
            if (m.getName().equals("setVariant") && m.getParameterCount() == 1
                    && m.getParameterTypes()[0].isInstance(val)) {
                try {
                    m.invoke(entity, val);
                } catch (Throwable ignored) { }
                return;
            }
        }
    }

    private static Axis dynamicEnumAxis(EntityType type, String label, String setterName) {
        if (type.getEntityClass() == null) return null;
        for (Method m : type.getEntityClass().getMethods()) {
            if (m.getName().equals(setterName) && m.getParameterCount() == 1 && m.getParameterTypes()[0].isEnum()) {
                Object[] constants = m.getParameterTypes()[0].getEnumConstants();
                List<Choice> out = new ArrayList<>();
                for (Object c : constants) {
                    String n = ((Enum<?>) c).name();
                    out.add(new Choice(n, MobCatalog.prettify(n)));
                }
                return out.isEmpty() ? null : new Axis(label, out);
            }
        }
        return null;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void applyDynamicEnumSetter(Entity entity, String setterName, String enumVal) {
        if (enumVal == null || enumVal.isBlank()) return;
        for (Method m : entity.getClass().getMethods()) {
            if (m.getName().equals(setterName) && m.getParameterCount() == 1 && m.getParameterTypes()[0].isEnum()) {
                try {
                    Object val = Enum.valueOf((Class<Enum>) m.getParameterTypes()[0], enumVal);
                    m.invoke(entity, val);
                } catch (Throwable ignored) { }
                return;
            }
        }
    }

    private static boolean hasMethod(EntityType type, String methodName) {
        if (type.getEntityClass() == null) return false;
        for (Method m : type.getEntityClass().getMethods()) {
            if (m.getName().equals(methodName) && m.getParameterCount() == 0) return true;
        }
        return false;
    }

    private static void setPoseSafe(Entity entity, String poseName) {
        try {
            Pose p = Pose.valueOf(poseName);
            entity.setPose(p, true);
        } catch (Throwable ignored) { }
    }

    private static void invoke(Object target, String method, Class<?> argType, Object arg) {
        try {
            target.getClass().getMethod(method, argType).invoke(target, arg);
        } catch (Throwable ignored) { }
    }

    private static void invokeNoArgs(Object target, String method) {
        try {
            target.getClass().getMethod(method).invoke(target);
        } catch (Throwable ignored) { }
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> cls, String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return Enum.valueOf(cls, raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static int parseInt(String raw, int def) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (Exception e) {
            return def;
        }
    }

    // suprime aviso se Colorable não for referenciado diretamente em versões futuras
    static boolean isColorable(Entity e) {
        return e instanceof Colorable;
    }
}
