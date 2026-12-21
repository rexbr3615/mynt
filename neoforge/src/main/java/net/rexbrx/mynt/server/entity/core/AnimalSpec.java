package net.rexbrx.mynt.server.entity.core;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Predicate;

import net.minecraft.core.Holder;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.pathfinder.PathType;

/**
 * Descricao ESTATICA de uma especie (comportamento, dieta, mobilidade, genetica).
 * Deve ser guardada num {@code static final} da sua entidade e devolvida por {@link AnimalBase#getSpec()}
 * (o construtor do Mob ja precisa dela para criar navegacao e goals).
 */
public final class AnimalSpec {
    public enum Mobility { GROUND, CLIMBER, WATER, AMPHIBIOUS, FLYING }
    public enum Activity { DIURNAL, NOCTURNAL, CATHEMERAL }

    private final Mobility mobility;
    private final Activity activity;
    private final Predicate<ItemStack> food;
    private final boolean requireOppositeSex;
    private final boolean herd;
    private final boolean skittish;
    private final boolean fleesPredators;
    private final Predicate<LivingEntity> extraThreat;
    private final int variantCount;
    private final Map<Holder<Attribute>, Double> geneSpread;
    private final double mutation;
    private final Map<PathType, Float> maluses;
    private final int breedCooldownTicks;
    private final int growUpTicks;
    private final boolean restrictsToHome;

    private AnimalSpec(Builder b) {
        this.mobility = b.mobility;
        this.activity = b.activity;
        this.food = b.food;
        this.requireOppositeSex = b.requireOppositeSex;
        this.herd = b.herd;
        this.skittish = b.skittish;
        this.fleesPredators = b.fleesPredators;
        this.extraThreat = b.extraThreat;
        this.variantCount = b.variantCount;
        this.geneSpread = Map.copyOf(b.geneSpread);
        this.mutation = b.mutation;
        this.maluses = Map.copyOf(b.maluses);
        this.breedCooldownTicks = b.breedCooldownTicks;
        this.growUpTicks = b.growUpTicks;
        this.restrictsToHome = b.restrictsToHome;
    }

    public static Builder builder() { return new Builder(); }

    public Mobility mobility()                      { return mobility; }
    public Activity activity()                      { return activity; }
    public boolean isFood(ItemStack stack)          { return food.test(stack); }
    public boolean requireOppositeSex()             { return requireOppositeSex; }
    public boolean herd()                           { return herd; }
    public boolean skittish()                       { return skittish; }
    public boolean fleesPredators()                 { return fleesPredators; }
    public Predicate<LivingEntity> extraThreat()    { return extraThreat; }
    public int variantCount()                       { return variantCount; }
    public Map<Holder<Attribute>, Double> geneSpread() { return geneSpread; }
    public double mutation()                        { return mutation; }
    public Map<PathType, Float> maluses()           { return maluses; }
    public int breedCooldownTicks()                 { return breedCooldownTicks; }
    public int growUpTicks()                        { return growUpTicks; }
    public boolean restrictsToHome()                { return restrictsToHome; }

    public static final class Builder {
        private Mobility mobility = Mobility.GROUND;
        private Activity activity = Activity.CATHEMERAL;
        private Predicate<ItemStack> food = s -> false;
        private boolean requireOppositeSex = false;
        private boolean herd = false;
        private boolean skittish = false;
        private boolean fleesPredators = true;
        private Predicate<LivingEntity> extraThreat = e -> false;
        private int variantCount = 1;
        private final Map<Holder<Attribute>, Double> geneSpread = new LinkedHashMap<>();
        private double mutation = 0.02D;
        private final Map<PathType, Float> maluses = new LinkedHashMap<>();
        private int breedCooldownTicks = 6000;
        private int growUpTicks = 24000;
        private boolean restrictsToHome = true;

        public Builder mobility(Mobility m)  { this.mobility = m; return this; }
        public Builder activity(Activity a)  { this.activity = a; return this; }

        public Builder food(Predicate<ItemStack> p) { this.food = p; return this; }
        public Builder food(TagKey<Item> tag)       { this.food = s -> s.is(tag); return this; }
        public Builder food(ItemLike... items) {
            this.food = s -> Arrays.stream(items).anyMatch(i -> s.is(i.asItem()));
            return this;
        }

        /** Exige macho + femea para reproduzir. */
        public Builder requireOppositeSex(boolean v) { this.requireOppositeSex = v; return this; }
        /** Segue o lider do rebanho (AnimalHerdGoal). */
        public Builder herd(boolean v)               { this.herd = v; return this; }
        /** Foge de jogadores proximos. */
        public Builder skittish(boolean v)           { this.skittish = v; return this; }
        /** Foge de entidades na tag animallib:predators. */
        public Builder fleesPredators(boolean v)     { this.fleesPredators = v; return this; }
        /** Condicao extra de ameaca. */
        public Builder threat(Predicate<LivingEntity> p) { this.extraThreat = p; return this; }

        /** Numero de variantes (texturas _0, _1...). */
        public Builder variants(int n)               { this.variantCount = Math.max(1, n); return this; }

        /** Variacao individual +-spread no atributo (0.1 = +-10%). */
        public Builder gene(Holder<Attribute> attribute, double spread) {
            this.geneSpread.put(attribute, spread);
            return this;
        }
        public Builder mutation(double m)            { this.mutation = m; return this; }

        public Builder malus(PathType type, float malus) { this.maluses.put(type, malus); return this; }

        public Builder breedCooldownTicks(int t)     { this.breedCooldownTicks = t; return this; }
        public Builder growUpTicks(int t)            { this.growUpTicks = t; return this; }
        public Builder restrictsToHome(boolean v)    { this.restrictsToHome = v; return this; }

        public AnimalSpec build() { return new AnimalSpec(this); }
    }
}
