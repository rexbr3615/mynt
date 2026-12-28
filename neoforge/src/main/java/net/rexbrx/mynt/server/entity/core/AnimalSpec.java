package net.rexbrx.mynt.server.entity.core;

import java.util.*;
import java.util.function.Predicate;

import net.minecraft.core.Holder;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.pathfinder.PathType;
import net.rexbrx.mynt.server.entity.data.*;

import javax.annotation.Nullable;

/**
 * Descricao ESTATICA de uma especie. Guarde num {@code static final} e devolva em {@link AnimalBase#getSpec()}
 * (o construtor do Mob ja precisa dela para criar navegacao, goals e dados sincronizados).
 */
public final class AnimalSpec {
    /**
     * GROUND: terrestre. CLIMBER: escala paredes. WATER: so agua (respira debaixo d'agua). AMPHIBIOUS: respira dentro
     * e fora d'agua (nada em 3D). SEMI_AQUATIC: terrestre que respira AR e nada na SUPERFICIE (capivara, hipopotamo):
     * passeia pela agua sem evita-la e foge para ela. FLYING: voa.
     */
    public enum Mobility { GROUND, CLIMBER, WATER, AMPHIBIOUS, SEMI_AQUATIC, FLYING }
    public enum Activity { DIURNAL, NOCTURNAL, CREPUSCULAR, CATHEMERAL }

    private final Mobility mobility;
    private final Activity activity;
    private final AnimalDiet diet;
    private final Predicate<ItemStack> food;
    private final boolean requireOppositeSex;
    private final boolean herd;
    private final boolean skittish;
    private final boolean fleesPredators;
    private final Predicate<LivingEntity> extraThreat;
    private final List<String> variantNames;
    private final Map<Holder<Attribute>, Double> geneSpread;
    private final double mutation;
    private final Map<PathType, Float> maluses;
    private final int breedCooldownTicks;
    private final int growUpTicks;
    private final boolean restrictsToHome;
    private final float maxHunger;
    private final int hungerInterval;
    private final float hungerPerInterval;
    private final boolean starves;
    private final float starvationDamage;
    private final AnimalPersonality personality;
    private final AnimalDnaPurity purity;
    private final float turnSpeed;
    @Nullable
    private final CarcassSpec carcass;
    private final float carcassBite;
    private final BirthType birthType;
    private final RotationSpec rotation;
    private final float foodNutrition;
    private final float foodHeal;
    private final boolean cannibal;
    private final boolean playerFeeding;
    private final float sleepHungerMultiplier;
    private final Set<AnimalBehavior> behaviors;
    private final float huntBelow;
    private final float territoryRadius;
    private final float weight;
    private final WeightUnit weightUnit;
    private final BlinkSpec blink;
    private final ProceduralSpec procedural;
    @Nullable
    private final GrowthSpec growth;
    private final float finalSize;
    private final AgeStageSpec ageStages;
    private final TextureSpec texture;

    private AnimalSpec(Builder b) {
        this.mobility = b.mobility;
        this.activity = b.activity;
        this.diet = b.diet;
        this.food = b.food != null ? b.food : b.diet::accepts;
        this.requireOppositeSex = b.requireOppositeSex;
        this.herd = b.herd;
        this.skittish = b.skittish;
        this.fleesPredators = b.fleesPredators;
        this.extraThreat = b.extraThreat;
        this.variantNames = List.copyOf(b.variantNames);
        this.geneSpread = Map.copyOf(b.geneSpread);
        this.mutation = b.mutation;
        this.maluses = Map.copyOf(b.maluses);
        this.breedCooldownTicks = b.breedCooldownTicks;
        this.growUpTicks = b.growUpTicks;
        this.restrictsToHome = b.restrictsToHome;
        this.maxHunger = b.maxHunger;
        this.hungerInterval = b.hungerInterval;
        this.hungerPerInterval = b.hungerPerInterval;
        this.starves = b.starves;
        this.starvationDamage = b.starvationDamage;
        this.personality = b.personality;
        this.purity = b.purity;
        this.turnSpeed = b.turnSpeed;
        this.carcass = b.carcass;
        this.carcassBite = b.carcassBite;
        this.birthType = b.birthType;
        this.rotation = b.rotation;
        this.foodNutrition = b.foodNutrition;
        this.foodHeal = b.foodHeal;
        this.cannibal = b.cannibal;
        this.playerFeeding = b.playerFeeding;
        this.sleepHungerMultiplier = b.sleepHungerMultiplier;
        this.behaviors = Set.copyOf(b.behaviors);
        this.huntBelow = b.huntBelow;
        this.territoryRadius = b.territoryRadius;
        this.weight = b.weight;
        this.weightUnit = b.weightUnit;
        this.blink = b.blink;
        this.procedural = b.procedural;
        this.growth = b.growth;
        this.finalSize = b.finalSize;
        this.ageStages = b.ageStages;
        this.texture = b.texture;
    }

    public static Builder builder() { return new Builder(); }

    public Mobility mobility()                      { return mobility; }
    public Activity activity()                      { return activity; }
    public AnimalDiet diet()                        { return diet; }
    public boolean isFood(ItemStack stack)          { return food.test(stack); }
    public boolean requireOppositeSex()             { return requireOppositeSex; }
    public boolean herd()                           { return herd; }
    public boolean skittish()                       { return skittish; }
    public boolean fleesPredators()                 { return fleesPredators; }
    public Predicate<LivingEntity> extraThreat()    { return extraThreat; }
    /** 1 (padrao, sem sufixo) + numero de variantes nomeadas. */
    public int variantCount()                       { return 1 + variantNames.size(); }
    /** Nomes das variantes ALEM da padrao (indice 1..n). */
    public List<String> variantNames()              { return variantNames; }
    public Map<Holder<Attribute>, Double> geneSpread() { return geneSpread; }
    public double mutation()                        { return mutation; }
    public Map<PathType, Float> maluses()           { return maluses; }
    public int breedCooldownTicks()                 { return breedCooldownTicks; }
    public int growUpTicks()                        { return growUpTicks; }
    public boolean restrictsToHome()                { return restrictsToHome; }
    /** 0 = sistema de fome desligado. */
    public float maxHunger()                        { return maxHunger; }
    public int hungerInterval()                     { return hungerInterval; }
    public float hungerPerInterval()                { return hungerPerInterval; }
    public boolean starves()                        { return starves; }
    public float starvationDamage()                 { return starvationDamage; }
    public AnimalPersonality personality()          { return personality; }
    public AnimalDnaPurity purity()                 { return purity; }
    /** 0..1: fracao da rotacao permitida por tick (usada pelos seus controles de rotacao). */
    public float turnSpeed()                        { return turnSpeed; }
    /** null = a especie nao deixa carcaca (morre normalmente). */
    @Nullable
    public CarcassSpec carcass()                    { return carcass; }
    /** Quanto de carne este animal arranca por mordida ao comer carcacas. */
    public float carcassBite()                      { return carcassBite; }
    public BirthType birthType()                    { return birthType; }
    public RotationSpec rotation()                  { return rotation; }
    /** Fome recuperada por unidade de comida comida do chao (padrao 20, como no Prelude). */
    public float foodNutrition()                    { return foodNutrition; }
    /** Vida (HP; 2 = 1 coracao) recuperada a cada alimentacao (padrao 1). */
    public float foodHeal()                         { return foodHeal; }
    /** Pode comer carcacas da PROPRIA especie. */
    public boolean cannibal()                       { return cannibal; }
    /** Jogador pode alimentar clicando com comida (se a fome nao esta cheia). */
    public boolean playerFeeding()                  { return playerFeeding; }
    /** Multiplicador do ritmo de fome dormindo (padrao 0.5 = 50% mais lenta). */
    public float sleepHungerMultiplier()            { return sleepHungerMultiplier; }
    public Set<AnimalBehavior> behaviors()          { return behaviors; }
    public boolean has(AnimalBehavior behavior)     { return behaviors.contains(behavior); }
    /** HUNTER/PROTECTIVE/TERRITORIAL: revida, ataca e nao foge. */
    public boolean combatant()                      { return behaviors.stream().anyMatch(AnimalBehavior::isCombat); }
    /** HUNTER: so caca com a fome abaixo desta fracao (0..1; sem fome ligada, caca sempre). */
    public float huntBelow()                        { return huntBelow; }
    /** TERRITORIAL: raio do territorio (blocos) em torno da casa. */
    public float territoryRadius()                  { return territoryRadius; }
    /** Peso adulto na unidade {@link #weightUnit()} (0 = nao definido). So exibicao. */
    public float weight()                           { return weight; }
    public WeightUnit weightUnit()                  { return weightUnit; }
    /** Piscada do osso de olho (padrao: osso "eye", a cada 6 s). */
    public BlinkSpec blink()                        { return blink; }
    /** Cauda procedural + inclinacao do corpo (cliente). */
    public ProceduralSpec procedural()              { return procedural; }
    /** Inclinacao do corpo ligada? (automatico: WATER, AMPHIBIOUS e FLYING; ou {@code .bodyPitch(...)}). */
    public boolean bodyPitchEnabled() {
        Boolean explicit = procedural.bodyPitch();
        if (explicit != null) return explicit;
        return mobility == Mobility.WATER || mobility == Mobility.AMPHIBIOUS || mobility == Mobility.FLYING;
    }
    /** null = sem crescimento por tamanho (usa a idade vanilla). */
    @Nullable
    public GrowthSpec growth()                      { return growth; }
    /**
     * Tamanho ADULTO = escala do modelo no render (padrao 1.0). Com {@link #growth()} o animal cresce de
     * initial ate este valor. A hitbox continua sendo a do {@code .size(w, h)} do registro (do adulto).
     */
    public float finalSize()                        { return finalSize; }
    public AgeStageSpec ageStages()                 { return ageStages; }
    public TextureSpec texture()                    { return texture; }

    public static final class Builder {
        private Mobility mobility = Mobility.GROUND;
        private Activity activity = Activity.CATHEMERAL;
        private AnimalDiet diet = AnimalDiet.NONE;
        private Predicate<ItemStack> food = null;
        private boolean requireOppositeSex = false;
        private boolean herd = false;
        private boolean skittish = false;
        private boolean fleesPredators = true;
        private Predicate<LivingEntity> extraThreat = e -> false;
        private final List<String> variantNames = new ArrayList<>();
        private final Map<Holder<Attribute>, Double> geneSpread = new LinkedHashMap<>();
        private double mutation = 0.02D;
        private final Map<PathType, Float> maluses = new LinkedHashMap<>();
        private int breedCooldownTicks = 6000;
        private int growUpTicks = 24000;
        private boolean restrictsToHome = true;
        private float maxHunger = 0F;
        private int hungerInterval = 100;
        private float hungerPerInterval = 0.5F;
        private boolean starves = false;
        private float starvationDamage = 2.0F;
        private AnimalPersonality personality = AnimalPersonality.NONE;
        private AnimalDnaPurity purity = AnimalDnaPurity.NONE;
        private float turnSpeed = 1.0F;
        private CarcassSpec carcass = null;
        private float carcassBite = 15F;
        private BirthType birthType = BirthType.LIVE_BIRTH;
        private RotationSpec rotation = RotationSpec.disabled();
        private float foodNutrition = 20F;
        private float foodHeal = 1.0F;
        private boolean cannibal = false;
        private boolean playerFeeding = true;
        private float sleepHungerMultiplier = 0.5F;
        private final Set<AnimalBehavior> behaviors = EnumSet.noneOf(AnimalBehavior.class);
        private float huntBelow = 0.5F;
        private float territoryRadius = 12F;
        private float weight = 0F;
        private WeightUnit weightUnit = WeightUnit.KILOGRAMS;
        private BlinkSpec blink = BlinkSpec.defaults();
        private ProceduralSpec procedural = ProceduralSpec.defaults();
        private GrowthSpec growth = null;
        private float finalSize = 1.0F;
        private AgeStageSpec ageStages = AgeStageSpec.defaults();
        private TextureSpec texture = TextureSpec.defaults();

        public Builder mobility(Mobility m)  { this.mobility = m; return this; }
        public Builder activity(Activity a)  { this.activity = a; return this; }

        /** Dieta; tambem define a comida aceita (tags animallib:foods/*), a menos que {@code food(...)} seja usado. */
        public Builder diet(AnimalDiet d)    { this.diet = d; return this; }

        public Builder food(Predicate<ItemStack> p) { this.food = p; return this; }
        public Builder food(TagKey<Item> tag)       { this.food = s -> s.is(tag); return this; }
        public Builder food(ItemLike... items) {
            this.food = s -> Arrays.stream(items).anyMatch(i -> s.is(i.asItem()));
            return this;
        }

        public Builder requireOppositeSex(boolean v) { this.requireOppositeSex = v; return this; }
        public Builder herd(boolean v)               { this.herd = v; return this; }
        public Builder skittish(boolean v)           { this.skittish = v; return this; }
        public Builder fleesPredators(boolean v)     { this.fleesPredators = v; return this; }
        public Builder threat(Predicate<LivingEntity> p) { this.extraThreat = p; return this; }
        /**
         * Variantes NOMEADAS alem da padrao (que nao tem sufixo): {@code variants("albino", "dark")}
         * -> adult_deer_male.png, adult_deer_male_albino.png, adult_deer_male_dark.png.
         */
        public Builder variants(String... names) {
            this.variantNames.clear();
            this.variantNames.addAll(Arrays.asList(names));
            return this;
        }
        /** Atalho legado: variantes "1".."n-1". */
        public Builder variants(int n) {
            this.variantNames.clear();
            for (int i = 1; i < n; i++) this.variantNames.add(String.valueOf(i));
            return this;
        }

        public Builder gene(Holder<Attribute> attribute, double spread) {
            this.geneSpread.put(attribute, spread);
            return this;
        }
        public Builder mutation(double m)            { this.mutation = m; return this; }
        public Builder malus(PathType type, float malus) { this.maluses.put(type, malus); return this; }
        public Builder breedCooldownTicks(int t)     { this.breedCooldownTicks = t; return this; }
        public Builder growUpTicks(int t)            { this.growUpTicks = t; return this; }
        public Builder restrictsToHome(boolean v)    { this.restrictsToHome = v; return this; }

        /** Liga a fome: estomago {@code max}; perde {@code perInterval} a cada {@code intervalTicks}. */
        public Builder hunger(float max, int intervalTicks, float perInterval) {
            this.maxHunger = max;
            this.hungerInterval = Math.max(1, intervalTicks);
            this.hungerPerInterval = perInterval;
            return this;
        }
        public Builder hunger(float max)             { return hunger(max, 100, 0.5F); }

        /** Dano por fome quando chega a zero (pode ser desligado em runtime via AnimalBase#starvationEnabled). */
        public Builder starves(boolean v, float damage) { this.starves = v; this.starvationDamage = damage; return this; }

        public Builder personality(AnimalPersonality p) { this.personality = p; return this; }
        public Builder purity(AnimalDnaPurity p)        { this.purity = p; return this; }
        public Builder turnSpeed(float v)               { this.turnSpeed = v; return this; }

        /** Habilita carcaca (o animal cai no chao em vez de sumir). */
        public Builder carcass(CarcassSpec c)        { this.carcass = c; return this; }
        public Builder carcassBite(float v)          { this.carcassBite = v; return this; }

        /** LIVE_BIRTH (padrao) ou EGG (ovos: Etapa 7; por ora chama o gancho onEggBirth). */
        public Builder birthType(BirthType t)        { this.birthType = t; return this; }

        /** Liga a rotacao customizada do Prelude com os numeros padrao (use junto de {@link #turnSpeed}). */
        public Builder customRotation()              { this.rotation = RotationSpec.enabled(); return this; }
        public Builder rotation(RotationSpec r)      { this.rotation = r; return this; }

        /** Fome recuperada por item de comida do chao. */
        public Builder foodNutrition(float v)        { this.foodNutrition = v; return this; }

        /** Vida recuperada ao alimentar (comida do chao, jogador ou carcaca). Padrao 1 HP. */
        public Builder foodHeal(float hp)            { this.foodHeal = hp; return this; }

        /** Permite comer carcacas da mesma especie (ainda exige uma dieta que coma carne/detrito). */
        public Builder cannibal(boolean v)           { this.cannibal = v; return this; }

        /** Liga/desliga a alimentacao manual pelo jogador (padrao ligada). */
        public Builder playerFeeding(boolean v)      { this.playerFeeding = v; return this; }

        /** Ritmo da fome dormindo (padrao 0.5 = metade da velocidade). 1.0 = igual a acordado. */
        public Builder sleepHungerMultiplier(float v) { this.sleepHungerMultiplier = v; return this; }

        /** Comportamentos basicos (HUNTER, PROTECTIVE, TERRITORIAL, HERD_ALARM). */
        public Builder behaviors(AnimalBehavior... values) {
            this.behaviors.clear();
            this.behaviors.addAll(Arrays.asList(values));
            return this;
        }
        /** HUNTER: caca abaixo desta fracao de fome (padrao 0.5). */
        public Builder huntBelow(float fraction)     { this.huntBelow = fraction; return this; }
        /** TERRITORIAL: raio do territorio em blocos (padrao 12). */
        public Builder territoryRadius(float blocks) { this.territoryRadius = blocks; return this; }

        /** Peso ADULTO para exibicao: {@code .weight(450, WeightUnit.KILOGRAMS)} -> "450 kg". Nao muda nada no jogo. */
        public Builder weight(float value, WeightUnit unit) {
            this.weight = value;
            this.weightUnit = unit;
            return this;
        }
        /** Atalho em quilos. */
        public Builder weight(float kilograms)       { return weight(kilograms, WeightUnit.KILOGRAMS); }

        // ---- visual (GeckoLib) ----

        /** Piscar o osso "eye" (padrao ligado; modelos sem o osso sao ignorados). */
        public Builder blink(boolean enabled)        { this.blink = enabled ? BlinkSpec.defaults() : BlinkSpec.disabled(); return this; }
        /** Osso e intervalo (segundos) da piscada. */
        public Builder blink(String bone, float intervalSeconds) { this.blink = new BlinkSpec(true, bone, intervalSeconds); return this; }

        /** Configuracao completa da animacao procedural. */
        public Builder procedural(ProceduralSpec p)  { this.procedural = p; return this; }
        /** Cauda procedural: ossos da base para a ponta. Ex.: {@code .tailBones("tail1", "tail2", "tail3")}. */
        public Builder tailBones(String... names)    { this.procedural = procedural.withTailBones(names); return this; }
        /** Cauda procedural numerada: {@code .tailBones("tail", 16)} = tail1..tail16. */
        public Builder tailBones(String prefix, int count) { this.procedural = procedural.withNumberedTail(prefix, count); return this; }
        /** Forca ligar/desligar a inclinacao do corpo (padrao: automatico por mobilidade). */
        public Builder bodyPitch(boolean value)      { this.procedural = procedural.withBodyPitch(value); return this; }

        /**
         * Tamanho final (escala do modelo no render; padrao 1.0). Ex.: {@code .finalSize(1.3F)}.
         * Vale com ou sem crescimento. A hitbox vem do .size() do registro: ajuste-a se mudar a escala.
         */
        public Builder finalSize(float size) {
            if (size <= 0F) throw new IllegalArgumentException("finalSize deve ser > 0");
            this.finalSize = size;
            return this;
        }

        /** Crescimento por tamanho (inicial -> {@link #finalSize}) com atributos que crescem junto. */
        public Builder growth(GrowthSpec g)          { this.growth = g; return this; }

        /** Fases de vida (limiares, fases com textura, elder). Padrao: so a textura ADULT. */
        public Builder ageStages(AgeStageSpec a)     { this.ageStages = a; return this; }
        /** Atalho: quais fases tem textura propria (ADULT sempre e o fallback). */
        public Builder textureStages(AgeStage... stages) {
            this.ageStages = this.ageStages.withTextures(stages);
            return this;
        }
        /** Atalho: limiares de progresso HATCHLING->JUVENILE->SUBADULT->ADULT. */
        public Builder ageThresholds(float juvenileAt, float subadultAt, float adultAt) {
            this.ageStages = this.ageStages.withThresholds(juvenileAt, subadultAt, adultAt);
            return this;
        }
        /** Atalho: vira ELDER depois destes ticks como adulto completo (0 = nunca). */
        public Builder elderAfter(int ticks) {
            this.ageStages = this.ageStages.withElderAfter(ticks);
            return this;
        }

        /** Nome da especie nos arquivos de textura (padrao: path do id do EntityType). */
        public Builder textureSpecies(String species) {
            this.texture = new TextureSpec(species, texture.folder());
            return this;
        }
        /** Pasta das texturas; "{species}" e substituido. Ex.: "textures/dinosaurs/{species}/". */
        public Builder textureFolder(String folder) {
            this.texture = new TextureSpec(texture.species(), folder);
            return this;
        }

        public AnimalSpec build() { return new AnimalSpec(this); }
    }
}

