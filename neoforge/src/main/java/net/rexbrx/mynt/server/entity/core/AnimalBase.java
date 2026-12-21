package net.rexbrx.mynt.server.entity.core;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.FluidType;
import net.rexbrx.mynt.server.entity.MyntEukaryaEntity;
import net.rexbrx.mynt.server.entity.attribute.AnimalAttributeHelper;
import net.rexbrx.mynt.server.entity.attribute.AnimalGenes;
import net.rexbrx.mynt.server.entity.attribute.AnimalLibAttributes;
import net.rexbrx.mynt.server.entity.pathing.AnimalFleeGoal;
import net.rexbrx.mynt.server.entity.pathing.AnimalHerdGoal;
import net.rexbrx.mynt.server.entity.pathing.AnimalSleepGoal;
import net.rexbrx.mynt.server.entity.pathing.AnimalWanderGoal;
import net.rexbrx.mynt.resources.MyntIdentifier;

/**
 * Base abstrata para animais.
 *
 * <p>Entrega de graca: sexo, variantes, genetica individual (atributos), heranca no cruzamento,
 * navegacao/controle de movimento conforme {@link AnimalSpec.Mobility}, "casa" (restricao de area),
 * sono por ciclo dia/noite, estado de fuga, modificadores temporarios e de filhote.
 *
 * <p>Subclasses so precisam de: construtor, {@link #getSpec()} (retornando um {@code static final}) e,
 * se quiser, sons/goals extras (chame {@code super.registerGoals()} e adicione os seus).
 */
public abstract class AnimalBase extends MyntEukaryaEntity {
    private static final EntityDataAccessor<Byte> DATA_SEX =
            SynchedEntityData.defineId(AnimalBase.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> DATA_VARIANT =
            SynchedEntityData.defineId(AnimalBase.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_ASLEEP =
            SynchedEntityData.defineId(AnimalBase.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_FLEEING =
            SynchedEntityData.defineId(AnimalBase.class, EntityDataSerializers.BOOLEAN);

    private static final ResourceLocation BABY_HEALTH = MyntIdentifier.fromMyntNamespaceAndPath("baby_health");
    private static final ResourceLocation BABY_SPEED = MyntIdentifier.fromMyntNamespaceAndPath("baby_speed");

    private AnimalGenes genes = new AnimalGenes();
    private boolean traitsRolled;
    private boolean wasBaby;
    private final List<TimedModifier> timedModifiers = new ArrayList<>();

    protected AnimalBase(EntityType<? extends AnimalBase> type, Level level) {
        super(type, level);
        AnimalSpec spec = getSpec();
        spec.maluses().forEach(this::setPathfindingMalus);
        this.moveControl = createMoveControl(spec);
        if (spec.mobility() == AnimalSpec.Mobility.WATER) {
            this.lookControl = new SmoothSwimmingLookControl(this, 10);
        }
    }

    /** DEVE devolver uma constante estatica (e chamado durante o construtor de Mob). */
    public abstract AnimalSpec getSpec();

    // ------------------------------------------------------------------ dados sincronizados

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SEX, (byte) 0);
        builder.define(DATA_VARIANT, 0);
        builder.define(DATA_ASLEEP, false);
        builder.define(DATA_FLEEING, false);
    }

    public AnimalSex getSex()            { return AnimalSex.byId(entityData.get(DATA_SEX)); }
    public void setSex(AnimalSex sex)    { entityData.set(DATA_SEX, (byte) sex.ordinal()); }
    public int getVariant()              { return entityData.get(DATA_VARIANT); }
    public void setVariant(int variant)  { entityData.set(DATA_VARIANT, Math.max(0, variant)); }

    /** (Nao use isSleeping(): e o sono em cama do LivingEntity.) */
    public boolean isAnimalAsleep()      { return entityData.get(DATA_ASLEEP); }
    public void setAnimalAsleep(boolean v) { entityData.set(DATA_ASLEEP, v); }
    public boolean isFleeing()           { return entityData.get(DATA_FLEEING); }
    public void setFleeing(boolean v)    { entityData.set(DATA_FLEEING, v); }

    public AnimalGenes getGenes()        { return genes; }

    /** True se, pelo ciclo dia/noite, esta na hora de dormir. */
    public boolean shouldSleepNow() {
        return switch (getSpec().activity()) {
            case CATHEMERAL -> false;
            case DIURNAL -> !level().isDay();
            case NOCTURNAL -> level().isDay();
        };
    }

    // ------------------------------------------------------------------ navegacao / movimento

    @Override
    protected PathNavigation createNavigation(Level level) {
        return switch (getSpec().mobility()) {
            case GROUND -> {
                GroundPathNavigation nav = new GroundPathNavigation(this, level);
                nav.setCanFloat(true);
                yield nav;
            }
            case CLIMBER -> new WallClimberNavigation(this, level);
            case WATER -> new WaterBoundPathNavigation(this, level);
            case AMPHIBIOUS -> new AmphibiousPathNavigation(this, level);
            case FLYING -> {
                FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
                nav.setCanOpenDoors(false);
                nav.setCanFloat(true);
                nav.setCanPassDoors(true);
                yield nav;
            }
        };
    }

    /** Sobrescreva para um MoveControl proprio (nao acesse campos da subclasse aqui). */
    protected MoveControl createMoveControl(AnimalSpec spec) {
        return switch (spec.mobility()) {
            case FLYING -> new FlyingMoveControl(this, 20, true);
            case WATER -> new SmoothSwimmingMoveControl(this, 85, 10, 0.02F, 0.1F, true);
            default -> new MoveControl(this);
        };
    }

    @Override
    public void travel(Vec3 input) {
        AnimalSpec.Mobility m = getSpec().mobility();
        if ((m == AnimalSpec.Mobility.WATER || m == AnimalSpec.Mobility.AMPHIBIOUS) && isEffectiveAi() && isInWater()) {
            moveRelative(getSpeed(), input);
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.9D));
            if (getTarget() == null) {
                setDeltaMovement(getDeltaMovement().add(0.0D, -0.005D, 0.0D));
            }
        } else {
            super.travel(input);
        }
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return switch (getSpec().mobility()) {
            case GROUND, CLIMBER, AMPHIBIOUS -> super.getWalkTargetValue(pos, level);
            case WATER -> level.getFluidState(pos).is(FluidTags.WATER) ? 10.0F : -1.0F;
            case FLYING -> 0.0F;
        };
    }

    /** True para espécies que respiram debaixo d'água (WATER e AMPHIBIOUS). */
    public boolean breathesUnderwater() {
        AnimalSpec.Mobility m = getSpec().mobility();
        return m == AnimalSpec.Mobility.WATER || m == AnimalSpec.Mobility.AMPHIBIOUS;
    }

    // canBreatheUnderwater() é deprecated no NeoForge: o gancho atual é canDrownInFluidType.
    @Override
    public boolean canDrownInFluidType(FluidType type) {
        if (type == NeoForgeMod.WATER_TYPE.value() && breathesUnderwater()) {
            return false;
        }
        return super.canDrownInFluidType(type);
    }

    @Override
    public boolean isPushedByFluid() {
        return getSpec().mobility() != AnimalSpec.Mobility.WATER && super.isPushedByFluid();
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return getSpec().mobility() != AnimalSpec.Mobility.FLYING && super.causeFallDamage(distance, multiplier, source);
    }

    @Override
    public void baseTick() {
        int previousAir = getAirSupply();
        super.baseTick();
        if (getSpec().mobility() == AnimalSpec.Mobility.WATER && !isNoAi()) {
            handleAquaticAir(previousAir);
        }
    }

    /** Animais puramente aquaticos sufocam fora da agua (mesma regra do WaterAnimal). */
    protected void handleAquaticAir(int previousAir) {
        if (isAlive() && !isInWaterOrBubble()) {
            setAirSupply(previousAir - 1);
            if (getAirSupply() == -20) {
                setAirSupply(0);
                hurt(damageSources().dryOut(), 2.0F);
            }
        } else {
            setAirSupply(300);
        }
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isAnimalAsleep();
    }

    // ------------------------------------------------------------------ goals

    @Override
    protected void registerGoals() {
        AnimalSpec spec = getSpec();
        if (spec.mobility() == AnimalSpec.Mobility.GROUND || spec.mobility() == AnimalSpec.Mobility.CLIMBER) {
            goalSelector.addGoal(0, new FloatGoal(this));
        }
        goalSelector.addGoal(1, new AnimalFleeGoal(this));
        goalSelector.addGoal(2, new AnimalSleepGoal(this));
        goalSelector.addGoal(3, new BreedGoal(this, 1.0D));
        goalSelector.addGoal(4, new TemptGoal(this, 1.1D, this::isFood, false));
        goalSelector.addGoal(5, new FollowParentGoal(this, 1.1D));
        if (spec.herd()) {
            goalSelector.addGoal(6, new AnimalHerdGoal(this, 1.0D));
        }
        goalSelector.addGoal(7, new AnimalWanderGoal(this, 1.0D));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    // ------------------------------------------------------------------ reproducao

    @Override
    public boolean isFood(ItemStack stack) {
        return getSpec().isFood(stack);
    }

    @Override
    public boolean canMate(Animal other) {
        if (!super.canMate(other)) return false;
        if (getSpec().requireOppositeSex()) {
            return other instanceof AnimalBase o && o.getSex() != getSex();
        }
        return true;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        AnimalBase child = createChild(level, otherParent);
        if (child != null && otherParent instanceof AnimalBase other) {
            child.inheritFrom(this, other);
        }
        return child;
    }

    /** Cria o filhote. Padrao: mesmo EntityType do pai. */
    @Nullable
    protected AnimalBase createChild(ServerLevel level, AgeableMob otherParent) {
        Entity entity = getType().create(level);
        return entity instanceof AnimalBase animal ? animal : null;
    }

    @Override
    public void spawnChildFromBreeding(ServerLevel level, Animal mate) {
        super.spawnChildFromBreeding(level, mate);
        int cooldown = getSpec().breedCooldownTicks();
        setAge(cooldown);
        mate.setAge(cooldown);
    }

    @Override
    public void setBaby(boolean baby) {
        setAge(baby ? -getSpec().growUpTicks() : 0);
    }

    // ------------------------------------------------------------------ spawn / tracos

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        groupData = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        if (!traitsRolled) {
            rollInitialTraits(level, spawnType);
        }
        return groupData;
    }

    protected void rollInitialTraits(ServerLevelAccessor level, MobSpawnType spawnType) {
        AnimalSpec spec = getSpec();
        RandomSource random = getRandom();
        setSex(random.nextBoolean() ? AnimalSex.MALE : AnimalSex.FEMALE);
        setVariant(rollVariant(level, random));
        genes = AnimalGenes.roll(spec, random);
        genes.apply(this, spec);
        setHealth(getMaxHealth());
        if (spec.restrictsToHome()) {
            restrictTo(blockPosition(), homeRadius());
        }
        traitsRolled = true;
    }

    /** Sobrescreva para escolher variante por bioma, etc. */
    protected int rollVariant(ServerLevelAccessor level, RandomSource random) {
        int n = getSpec().variantCount();
        return n <= 1 ? 0 : random.nextInt(n);
    }

    protected void inheritFrom(AnimalBase a, AnimalBase b) {
        AnimalSpec spec = getSpec();
        RandomSource random = getRandom();
        setSex(random.nextBoolean() ? AnimalSex.MALE : AnimalSex.FEMALE);
        int n = spec.variantCount();
        if (n > 1) {
            setVariant(random.nextFloat() < 0.02F ? random.nextInt(n)
                    : (random.nextBoolean() ? a : b).getVariant());
        }
        genes = AnimalGenes.inherit(spec, a.genes, b.genes, random);
        genes.apply(this, spec);
        setHealth(getMaxHealth());
        if (spec.restrictsToHome() && a.hasRestriction()) {
            restrictTo(a.getRestrictCenter(), Math.round(a.getRestrictRadius()));
        }
        traitsRolled = true;
    }

    private int homeRadius() {
        return (int) AnimalAttributeHelper.value(this, AnimalLibAttributes.WANDER_RADIUS, 16.0D);
    }

    // ------------------------------------------------------------------ tick / modificadores

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!timedModifiers.isEmpty()) {
            timedModifiers.removeIf(t -> {
                if (--t.remaining > 0) return false;
                AnimalAttributeHelper.removeModifier(this, t.attribute, t.id);
                return true;
            });
        }
        if (isBaby() != wasBaby) {
            wasBaby = isBaby();
            applyBabyModifiers(wasBaby);
        }
    }

    /** Filhotes: -50% vida, -10% velocidade (sobrescreva para mudar). */
    protected void applyBabyModifiers(boolean baby) {
        if (baby) {
            AnimalAttributeHelper.setModifier(this, Attributes.MAX_HEALTH, BABY_HEALTH, -0.5D,
                    Operation.ADD_MULTIPLIED_BASE, true);
            AnimalAttributeHelper.setModifier(this, Attributes.MOVEMENT_SPEED, BABY_SPEED, -0.1D,
                    Operation.ADD_MULTIPLIED_BASE, true);
        } else {
            AnimalAttributeHelper.removeModifier(this, Attributes.MAX_HEALTH, BABY_HEALTH);
            AnimalAttributeHelper.removeModifier(this, Attributes.MOVEMENT_SPEED, BABY_SPEED);
        }
    }

    /** Modificador temporario (some sozinho apos {@code ticks}; nao e salvo). */
    public void addTimedModifier(Holder<Attribute> attribute, ResourceLocation id, double amount,
                                 Operation operation, int ticks) {
        AnimalAttributeHelper.setModifier(this, attribute, id, amount, operation, false);
        timedModifiers.removeIf(t -> t.id.equals(id) && t.attribute.equals(attribute));
        timedModifiers.add(new TimedModifier(attribute, id, ticks));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && isAnimalAsleep()) {
            setAnimalAsleep(false);
        }
        return super.hurt(source, amount);
    }

    // ------------------------------------------------------------------ NBT

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("AnimalSex", (byte) getSex().ordinal());
        tag.putInt("AnimalVariant", getVariant());
        tag.putBoolean("AnimalTraitsRolled", traitsRolled);
        tag.put("AnimalGenes", genes.save());
        if (hasRestriction()) {
            BlockPos c = getRestrictCenter();
            tag.putIntArray("AnimalHome", new int[] {c.getX(), c.getY(), c.getZ(), Math.round(getRestrictRadius())});
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setSex(AnimalSex.byId(tag.getByte("AnimalSex")));
        setVariant(tag.getInt("AnimalVariant"));
        traitsRolled = tag.getBoolean("AnimalTraitsRolled");
        genes = AnimalGenes.load(tag.getCompound("AnimalGenes"));
        if (tag.contains("AnimalHome", Tag.TAG_INT_ARRAY)) {
            int[] h = tag.getIntArray("AnimalHome");
            if (h.length == 4) restrictTo(new BlockPos(h[0], h[1], h[2]), h[3]);
        }
    }

    private static final class TimedModifier {
        final Holder<Attribute> attribute;
        final ResourceLocation id;
        int remaining;

        TimedModifier(Holder<Attribute> attribute, ResourceLocation id, int remaining) {
            this.attribute = attribute;
            this.id = id;
            this.remaining = remaining;
        }
    }
}
