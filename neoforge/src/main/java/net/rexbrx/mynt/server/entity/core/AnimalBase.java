package net.rexbrx.mynt.server.entity.core;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.FluidType;
import net.rexbrx.mynt.MyntConstants;
import net.rexbrx.mynt.server.entity.MyntEukaryaEntity;
import net.rexbrx.mynt.server.entity.attribute.AnimalAttributeHelper;
import net.rexbrx.mynt.server.entity.attribute.AnimalAttributeOverrides;
import net.rexbrx.mynt.server.entity.attribute.AnimalGenes;
import net.rexbrx.mynt.server.entity.attribute.AnimalLibAttributes;
import net.rexbrx.mynt.server.entity.control.AnimalBodyRotationControl;
import net.rexbrx.mynt.server.entity.control.AnimalLookControl;
import net.rexbrx.mynt.server.entity.control.AnimalMoveControl;
import net.rexbrx.mynt.server.entity.data.*;
import net.rexbrx.mynt.server.entity.multipart.MultiPartSupport;
import net.rexbrx.mynt.server.entity.pathing.*;
import net.rexbrx.mynt.resources.MyntIdentifier;
import net.rexbrx.mynt.server.entity.registry.AnimalEntry;
import net.rexbrx.mynt.server.entity.registry.AnimalLibTags;
import net.rexbrx.mynt.server.entity.core.AnimalSpec.Mobility;

/**
 * Base abstrata para animais.
 *
 * <p>Entrega: sexo, variantes, genetica individual, heranca, "casa", sono por ciclo (dia/noite/crepusculo),
 * fome sincronizada, condicoes (bitmask sincronizado), personalidade, pureza de DNA, dieta, carcaca
 * (o animal cai no chao e apodrece / e comido) e navegacao/controle conforme {@link Mobility}.
 *
 * <p>Subclasse minima: construtor + {@link #getSpec()} devolvendo um {@code static final}.
 */
public abstract class AnimalBase extends Animal {
    public static final int CARCASS_FALL_TICKS = 20;

    private static final EntityDataAccessor<Byte> DATA_SEX =
            SynchedEntityData.defineId(AnimalBase.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> DATA_VARIANT =
            SynchedEntityData.defineId(AnimalBase.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_CONDITIONS =
            SynchedEntityData.defineId(AnimalBase.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_HUNGER =
            SynchedEntityData.defineId(AnimalBase.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Byte> DATA_PERSONALITY =
            SynchedEntityData.defineId(AnimalBase.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_PURITY =
            SynchedEntityData.defineId(AnimalBase.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_CARCASS =
            SynchedEntityData.defineId(AnimalBase.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> DATA_SIZE =
            SynchedEntityData.defineId(AnimalBase.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Byte> DATA_AGE_STAGE =
            SynchedEntityData.defineId(AnimalBase.class, EntityDataSerializers.BYTE);

    /** Intervalo entre passos de crescimento (ticks), como no Prelude. */
    private static final int GROWTH_INTERVAL_TICKS = 20;

    private static final ResourceLocation BABY_HEALTH = MyntIdentifier.fromMyntNamespaceAndPath("baby_health");
    private static final ResourceLocation BABY_SPEED = MyntIdentifier.fromMyntNamespaceAndPath("baby_speed");

    private AnimalGenes genes = new AnimalGenes();
    private boolean traitsRolled;
    private boolean wasBaby;
    private int hungerTimer;
    private int carcassAge;
    private float carcassMeat;
    private int carcassClientTicks;
    private int appliedOverrides = -1;
    @Nullable private ProceduralTurn procedural;
    private float appliedGrowthProgress = -1F;
    private int adultTicks;
    private final List<TimedModifier> timedModifiers = new ArrayList<>();

    protected AnimalBase(EntityType<? extends AnimalBase> type, Level level) {
        super(type, level);
        AnimalSpec spec = getSpec();
        spec.maluses().forEach(this::setPathfindingMalus);
        if (spec.mobility() == Mobility.SEMI_AQUATIC) {      // semi-aquatico nao evita a agua (salvo malus explicito)
            if (!spec.maluses().containsKey(PathType.WATER)) setPathfindingMalus(PathType.WATER, 0.0F);
            if (!spec.maluses().containsKey(PathType.WATER_BORDER)) setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
        }
        this.moveControl = createMoveControl(spec);
        this.lookControl = createLookControl(spec);
        if (spec.mobility() == Mobility.FLYING) setNoGravity(true);   // paira desde o spawn (o FlyingMoveControl so liga ao mover)
        setPersistenceRequired();                             // animais da lib NUNCA despawnam
    }

    /** DEVE devolver uma constante estatica (e chamado durante o construtor de Mob). */
    public abstract AnimalSpec getSpec();

    // ================================================================== dados sincronizados

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        AnimalSpec spec = getSpec();
        builder.define(DATA_SEX, (byte) 0);
        builder.define(DATA_VARIANT, 0);
        builder.define(DATA_CONDITIONS, 0);
        builder.define(DATA_HUNGER, spec.maxHunger());
        builder.define(DATA_PERSONALITY, (byte) spec.personality().ordinal());
        builder.define(DATA_PURITY, (byte) spec.purity().ordinal());
        builder.define(DATA_CARCASS, (byte) 0);
        builder.define(DATA_SIZE, spec.finalSize());
        builder.define(DATA_AGE_STAGE, (byte) AgeStage.ADULT.ordinal());
    }

    public AnimalSex getSex()            { return AnimalSex.byId(entityData.get(DATA_SEX)); }
    public void setSex(AnimalSex sex)    { entityData.set(DATA_SEX, (byte) sex.ordinal()); }
    public int getVariant()              { return entityData.get(DATA_VARIANT); }
    public void setVariant(int variant)  { entityData.set(DATA_VARIANT, Math.max(0, variant)); }

    /** "" para a variante padrao (a textura normal nao tem sufixo); senao o nome (ex.: "albino"). */
    public String getVariantName() {
        int v = getVariant();
        List<String> names = getSpec().variantNames();
        return v <= 0 || v > names.size() ? "" : names.get(v - 1);
    }

    public AnimalPersonality getPersonality() { return AnimalPersonality.byId(entityData.get(DATA_PERSONALITY)); }
    public void setPersonality(AnimalPersonality p) { entityData.set(DATA_PERSONALITY, (byte) p.ordinal()); }
    public AnimalDnaPurity getPurity()   { return AnimalDnaPurity.byId(entityData.get(DATA_PURITY)); }
    public void setPurity(AnimalDnaPurity p) { entityData.set(DATA_PURITY, (byte) p.ordinal()); }

    public AnimalGenes getGenes()        { return genes; }

    // ================================================================== condicoes

    public boolean hasCondition(AnimalCondition c) {
        return (entityData.get(DATA_CONDITIONS) & (1 << c.ordinal())) != 0;
    }

    public void setCondition(AnimalCondition c, boolean on) {
        int bits = entityData.get(DATA_CONDITIONS);
        int mask = 1 << c.ordinal();
        int next = on ? (bits | mask) : (bits & ~mask);
        if (next != bits) entityData.set(DATA_CONDITIONS, next);
    }

    public EnumSet<AnimalCondition> getConditions() {
        EnumSet<AnimalCondition> set = EnumSet.noneOf(AnimalCondition.class);
        for (AnimalCondition c : AnimalCondition.values()) {
            if (hasCondition(c)) set.add(c);
        }
        return set;
    }

    /** (Nao use isSleeping(): e o sono em cama do LivingEntity.) */
    public boolean isAnimalAsleep()        { return hasCondition(AnimalCondition.SLEEPING); }
    public void setAnimalAsleep(boolean v) { setCondition(AnimalCondition.SLEEPING, v); }
    public boolean isFleeing()             { return hasCondition(AnimalCondition.FLEEING); }

    /** Sentado (animacoes sit_in/sit/sit_out). Persistente; AnimalSitGoal impede o animal de andar. */
    public boolean isAnimalSitting()        { return hasCondition(AnimalCondition.SITTING); }
    public void setAnimalSitting(boolean v) { setCondition(AnimalCondition.SITTING, v); }
    /** Comendo (animacoes eat_in/eat/eat_out). A lib liga ao comer carcacas; ligue voce mesmo em outras comidas. */
    public boolean isEating()               { return hasCondition(AnimalCondition.EATING); }
    public void setEating(boolean v)        { setCondition(AnimalCondition.EATING, v); }
    public void setFleeing(boolean v)      { setCondition(AnimalCondition.FLEEING, v); }

    /** True se, pelo ciclo dia/noite, esta na hora de dormir. */
    public boolean shouldSleepNow() {
        return switch (getSpec().activity()) {
            case CATHEMERAL -> false;
            case DIURNAL -> !level().isDay();
            case NOCTURNAL -> level().isDay();
            case CREPUSCULAR -> {
                long t = level().getDayTime() % 24000L;
                boolean active = t >= 22000L || t < 1500L || (t >= 11000L && t < 14000L);
                yield !active;
            }
        };
    }

    // ================================================================== crescimento / fases de vida
    // (portado do PreludeEntity: o tamanho sincronizado e a unica fonte da verdade; dele derivam
    //  getScale() -> hitbox/olhos/render, getGrowthProgress() -> atributos e getAgeStage() -> textura)

    public boolean isGrowthEnabled() { return getSpec().growth() != null; }

    /** Tamanho adulto (tambem a escala do modelo no render). Padrao 1.0; ver AnimalSpec.Builder#finalSize. */
    public float getFinalSize() {
        return getSpec().finalSize();
    }

    /** Tamanho ao nascer (padrao final/8, como no Prelude). Igual ao final se nao ha crescimento. */
    public float getInitialSize() {
        GrowthSpec g = getSpec().growth();
        if (g == null) return getFinalSize();
        return g.initialSize() > 0F ? Math.min(g.initialSize(), getFinalSize()) : getFinalSize() / 8F;
    }

    public float getSyncedSize() {
        float size = entityData.get(DATA_SIZE);
        return size < 0F ? getFinalSize() : size;   // sentinela -1 => adulto
    }

    /** Passo de crescimento por 100 ticks (compat. com o Prelude). */
    public float growth() {
        GrowthSpec g = getSpec().growth();
        return g == null ? 0F : (getFinalSize() - getInitialSize()) / (Math.max(1, g.growthTicks()) / 100F);
    }

    /** 0.0 = recem-nascido, 1.0 = adulto completo (sem crescimento: sempre 1). */
    public float getGrowthProgress() {
        float range = getFinalSize() - getInitialSize();
        if (!isGrowthEnabled() || range <= 0F) return 1F;
        return Mth.clamp((getSyncedSize() - getInitialSize()) / range, 0F, 1F);
    }

    /** Unico ponto de escrita do tamanho (servidor). O resto reage em onSyncedDataUpdated. */
    public void setGrowthSize(float size) {
        if (!isGrowthEnabled()) return;
        entityData.set(DATA_SIZE, Mth.clamp(size, getInitialSize(), getFinalSize()));
    }

    /** Escala do MODELO (= tamanho final, padrao 1.0). O renderer da lib multiplica por isto. */
    public float getModelScale() {
        return getFinalSize();
    }

    /** Hook: ex. 0.5F com fome, 0F para pausar o crescimento. */
    protected float getGrowthSpeedMultiplier() { return 1.0F; }

    /** Atributos que crescem junto. Sobrescreva para mudar por especie/instancia. */
    protected List<GrowthSpec.Stat> getGrowthStats() {
        GrowthSpec g = getSpec().growth();
        return g == null ? List.of() : g.stats();
    }

    /**
     * Escala (hitbox, altura dos olhos, render) = tamanhoAtual / tamanhoFinal x atributo SCALE
     * (/attribute scale continua funcionando).
     */
    @Override
    public float getScale() {
        if (getSpec().growth() == null || getFinalSize() <= 0F) return super.getScale();
        float ratio = Math.max(getSyncedSize() / getFinalSize(), 0.01F);
        return ratio * (float) getAttributeValue(Attributes.SCALE);
    }

    /** Hitbox: tipo (adulto) x escala; deitada se for carcaca. */
    @Override
    public EntityDimensions getDimensions(Pose pose) {
        EntityDimensions dims = getType().getDimensions().scale(getScale());
        return isCarcass() ? carcassDimensions(dims) : dims;
    }

    /**
     * Hook: as dimensoes mudaram (tamanho ou carcaca) - roda nos DOIS lados. O padrao ja recalcula as partes do
     * More Hitboxes (API original); sobrescreva (chamando super) para outra API/fork. ATENCAO: pode rodar durante o super(); proteja campos da subclasse contra null:
     * <pre>{@code
     * if (hitboxData != null)
     *     for (MultiPart<?> part : getEntityHitboxData().getCustomParts()) part.getEntity().refreshDimensions();
     * }</pre>
     */
    protected void onDimensionsChanged() {
        MultiPartSupport.refreshParts(this);   // More Hitboxes (se a entidade for multipart): atualiza todas as partes
    }

    public AgeStage getAgeStage() { return AgeStage.byId(entityData.get(DATA_AGE_STAGE)); }

    /** Fase atual calculada pelo servidor (sincronizada). Equivale ao CalcAge() do Prelude. */
    protected AgeStage computeAgeStage() {
        AgeStageSpec a = getSpec().ageStages();
        AgeStage stage;
        if (!isGrowthEnabled()) {
            stage = super.isBaby() ? AgeStage.JUVENILE : AgeStage.ADULT;
        } else {
            float p = getGrowthProgress();
            stage = p < a.juvenileAt() ? AgeStage.HATCHLING
                    : p < a.subadultAt() ? AgeStage.JUVENILE
                      : p < a.adultAt() ? AgeStage.SUBADULT : AgeStage.ADULT;
        }
        if (stage == AgeStage.ADULT && a.elderAfterTicks() > 0 && adultTicks >= a.elderAfterTicks()) {
            stage = AgeStage.ELDER;
        }
        return stage;
    }

    private void refreshAgeStage() {
        AgeStage next = computeAgeStage();
        if (next != getAgeStage()) entityData.set(DATA_AGE_STAGE, (byte) next.ordinal());
    }

    /** Com crescimento ligado, "filhote" = HATCHLING ou JUVENILE (vanilla usava a idade). */
    @Override
    public boolean isBaby() {
        if (!isGrowthEnabled()) return super.isBaby();
        AgeStage stage = getAgeStage();
        return stage == AgeStage.HATCHLING || stage == AgeStage.JUVENILE;
    }

    @Override
    public void setBaby(boolean baby) {
        if (isGrowthEnabled()) {
            setGrowthSize(baby ? getInitialSize() : getFinalSize());
            refreshAgeStage();
        } else {
            setAge(baby ? -getSpec().growUpTicks() : 0);
        }
    }

    private void tickGrowth() {
        GrowthSpec g = getSpec().growth();
        if (g == null) return;
        if (tickCount == 1) applyGrowthStats(true);
        if (tickCount % GROWTH_INTERVAL_TICKS != 0) return;

        float current = getSyncedSize();
        if (current >= getFinalSize()) return;
        float step = (getFinalSize() - getInitialSize()) * GROWTH_INTERVAL_TICKS
                / Math.max(1, g.growthTicks()) * getGrowthSpeedMultiplier();
        setGrowthSize(current + step);
    }

    /** Aplica os modificadores de atributo conforme o progresso. So servidor; o vanilla sincroniza. */
    protected void applyGrowthStats(boolean force) {
        if (level().isClientSide || !isGrowthEnabled()) return;

        float progress = getGrowthProgress();
        if (!force && Math.abs(progress - appliedGrowthProgress) < 0.005F && progress < 1F) return;
        appliedGrowthProgress = progress;

        float healthRatio = getMaxHealth() > 0F ? getHealth() / getMaxHealth() : 1F;
        for (GrowthSpec.Stat stat : getGrowthStats()) {
            AttributeInstance instance = getAttribute(stat.attribute());
            if (instance == null) continue;   // a especie nao tem esse atributo
            double multiplier = Mth.lerp(progress, stat.atBirth(), 1F);
            instance.addOrUpdateTransientModifier(new AttributeModifier(
                    stat.id(), multiplier - 1.0D, Operation.ADD_MULTIPLIED_TOTAL));
        }
        if (isAlive() && !isCarcass()) {          // mantem a mesma % de vida ao mudar a vida maxima
            setHealth(Mth.clamp(healthRatio * getMaxHealth(), 0.5F, getMaxHealth()));
        }
    }

    // ================================================================== fome

    /** Sobrescreva para desligar a fome em runtime (ex.: ovos). */
    protected boolean hungerEnabled()          { return getSpec().maxHunger() > 0F; }
    /** Sobrescreva para ligar/desligar dano por fome via config. */
    protected boolean starvationEnabled()      { return getSpec().starves(); }
    /** Ex.: 0.25F quando sentado. */
    protected float hungerDecayMultiplier()    { return 1.0F; }
    protected float starvationDamageMultiplier() { return 1.0F; }

    public float getHunger()       { return entityData.get(DATA_HUNGER); }
    public float getMaxHunger()    { return getSpec().maxHunger(); }

    public float getHungerFraction() {
        float max = getMaxHunger();
        return max <= 0F ? 1F : Mth.clamp(getHunger() / max, 0F, 1F);
    }

    public void setHunger(float value) {
        entityData.set(DATA_HUNGER, Mth.clamp(value, 0F, Math.max(getMaxHunger(), 0F)));
    }
    public void addHunger(float amount)    { setHunger(getHunger() + amount); }
    public void removeHunger(float amount) { setHunger(getHunger() - amount); }

    public HungerStatus getHungerStatus() {
        return hungerEnabled() ? HungerStatus.of(getHungerFraction()) : HungerStatus.NONE;
    }

    private void tickHunger() {
        if (!hungerEnabled()) return;
        AnimalSpec spec = getSpec();
        if (++hungerTimer < spec.hungerInterval()) return;
        hungerTimer = 0;
        float sleeping = isAnimalAsleep() ? spec.sleepHungerMultiplier() : 1.0F;   // dormindo: fome mais lenta (padrao x0.5)
        removeHunger(spec.hungerPerInterval() * hungerDecayMultiplier() * sleeping);
        if (starvationEnabled() && getHunger() <= 0F) {
            hurt(damageSources().starve(), spec.starvationDamage() * starvationDamageMultiplier());
        }
    }

    private void refreshConditions() {
        HungerStatus hs = getHungerStatus();
        setCondition(AnimalCondition.HUNGRY, hs == HungerStatus.HUNGRY);
        setCondition(AnimalCondition.MALNOURISHED, hs == HungerStatus.MALNOURISHED);
        setCondition(AnimalCondition.STARVING, hs == HungerStatus.STARVING);
        setCondition(AnimalCondition.LOW_HEALTH, getHealth() < getMaxHealth() * 0.3F);
        setCondition(AnimalCondition.READY_TO_MATE, isInLove());
        setCondition(AnimalCondition.POISONED, hasEffect(MobEffects.POISON));
        setCondition(AnimalCondition.WITHER, hasEffect(MobEffects.WITHER));
        setCondition(AnimalCondition.FREEZING, isFullyFrozen());
        setCondition(AnimalCondition.SUFFOCATING, getAirSupply() <= 0);
    }

    // ================================================================== navegacao / movimento

    @Override
    protected PathNavigation createNavigation(Level level) {
        return switch (getSpec().mobility()) {
            case GROUND, SEMI_AQUATIC -> {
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

    /** Sobrescreva para um MoveControl proprio. NAO acesse campos da subclasse (roda no super()). */
    protected MoveControl createMoveControl(AnimalSpec spec) {
        return switch (spec.mobility()) {
            case FLYING -> new FlyingMoveControl(this, 20, true);
            case WATER -> new SmoothSwimmingMoveControl(this, 85, 10, 0.02F, 0.1F, true);
            default -> spec.rotation().custom() ? new AnimalMoveControl(this) : new MoveControl(this);
        };
    }

    /** Idem: sobrescreva para um LookControl proprio. */
    protected LookControl createLookControl(AnimalSpec spec) {
        if (spec.mobility() == Mobility.WATER) return new SmoothSwimmingLookControl(this, 10);
        return spec.rotation().custom() ? new AnimalLookControl(this) : new LookControl(this);
    }

    /** 0..1 - use nos seus controles de rotacao no lugar de VOLATILEDATA.getIsleTurnLikeSpeed(). */
    public float getTurnSpeed() {
        return Mth.clamp(getSpec().turnSpeed(), 0F, 1F);
    }

    // ------------------------------------------------------------------ rotacao customizada (ex-PreludeEntity)

    /**
     * Rotacao customizada ligada? Padrao: {@code spec.rotation().custom()}. Sobrescreva para ligar a uma config
     * em tempo de execucao (ex.: {@code return super.customRotationEnabled() && Config.eer;}). Quando false, os
     * controles se comportam como os do vanilla.
     */
    public boolean customRotationEnabled() {
        return getSpec().rotation().custom();
    }

    /** Velocidade de giro 0..1: {@code turnSpeed}, multiplicada correndo/fugindo. 1.0 com a rotacao desligada. */
    public float getTurnSpd() {
        if (!customRotationEnabled()) return 1.0F;
        float base = getTurnSpeed();
        return isSprinting() || isFleeing() ? base * getSpec().rotation().sprintMultiplier() : base;
    }

    /** Quanto do giro o corpo acompanha por tick (spec.rotation().followSpeed(), padrao 0.3). */
    public float getFollowSpd() {
        return getSpec().rotation().followSpeed();
    }

    /** Giro maximo por tick em graus: {@code max(minMaxYaw, turnSpd x 180)}. */
    public float getMaxYaw() {
        return Math.max(getSpec().rotation().minMaxYaw(), getTurnSpd() * 180.0F);
    }

    /** Corpo/cabeca customizados (so se a spec ligar; chamado no super() do Mob, por isso usa so a spec). */
    @Override
    protected BodyRotationControl createBodyControl() {
        return getSpec().rotation().custom() ? new AnimalBodyRotationControl(this) : super.createBodyControl();
    }

    @Override
    public void travel(Vec3 input) {
        Mobility m = getSpec().mobility();
        if ((m == Mobility.WATER || m == Mobility.AMPHIBIOUS) && isEffectiveAi() && isInWater()) {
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
            case GROUND, CLIMBER, AMPHIBIOUS, SEMI_AQUATIC -> super.getWalkTargetValue(pos, level);
            case WATER -> level.getFluidState(pos).is(FluidTags.WATER) ? 10.0F : -1.0F;
            case FLYING -> 0.0F;
        };
    }

    /** True para espécies que respiram debaixo d'água (WATER e AMPHIBIOUS). */
    public boolean breathesUnderwater() {
        Mobility m = getSpec().mobility();
        return m == Mobility.WATER || m == Mobility.AMPHIBIOUS;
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
        return getSpec().mobility() != Mobility.WATER && super.isPushedByFluid();
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return getSpec().mobility() != Mobility.FLYING && super.causeFallDamage(distance, multiplier, source);
    }

    @Override
    public void baseTick() {
        int previousAir = getAirSupply();
        super.baseTick();
        if (getSpec().mobility() == Mobility.WATER && !isNoAi() && !isCarcass()) {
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

    /**
     * Carcaca nao tem IA. (O sono NAO usa isto: o vanilla nao executa goals de mob imovel,
     * entao o goal de sono nunca conseguiria acordar o animal.)
     */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isCarcass();
    }

    // ================================================================== goals

    @Override
    protected void registerGoals() {
        AnimalSpec spec = getSpec();
        if (spec.mobility() == Mobility.GROUND || spec.mobility() == Mobility.CLIMBER
                || spec.mobility() == Mobility.SEMI_AQUATIC) {
            goalSelector.addGoal(0, new FloatGoal(this));
        }
        goalSelector.addGoal(0, new AnimalSitGoal(this));
        goalSelector.addGoal(1, new AnimalFleeGoal(this));
        goalSelector.addGoal(2, new AnimalSleepGoal(this));
        goalSelector.addGoal(3, new BreedGoal(this, 1.0D));
        goalSelector.addGoal(4, new TemptGoal(this, 1.1D, this::isFood, false));
        goalSelector.addGoal(5, new FollowParentGoal(this, 1.1D));
        if (spec.diet() != AnimalDiet.NONE && spec.maxHunger() > 0F) {
            goalSelector.addGoal(5, new AnimalFindFoodGoal(this, 1.1D, 16.0D));
        }
        if (spec.diet().eatsFreshCarcass()) {
            goalSelector.addGoal(5, new AnimalCarcassEatGoal(this, 1.2D, 24.0D));
        }
        if (spec.herd()) {
            goalSelector.addGoal(6, new AnimalHerdGoal(this, 1.0D));
        }
        // ---- comportamentos basicos (AnimalSpec.behaviors) ----
        if (spec.combatant()) {
            goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.3D, true));
            targetSelector.addGoal(1, new HurtByTargetGoal(this));
        }
        if (spec.has(AnimalBehavior.PROTECTIVE)) {
            targetSelector.addGoal(2, new AnimalDefendYoungGoal(this));
        }
        if (spec.has(AnimalBehavior.HUNTER)) {
            targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, this::isPrey));
        }
        if (spec.has(AnimalBehavior.TERRITORIAL)) {
            targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, this::isIntruder));
        }
        if (spec.has(AnimalBehavior.HERD_ALARM)) {
            goalSelector.addGoal(1, new AnimalHerdAlarmGoal(this));
        }
        goalSelector.addGoal(7, new AnimalWanderGoal(this, 1.0D));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    // ================================================================== reproducao

    @Override
    public boolean isFood(ItemStack stack) {
        return !isCarcass() && getSpec().isFood(stack);
    }

    @Override
    public boolean canFallInLove() {
        return !isCarcass() && !isBaby() && super.canFallInLove();
    }

    @Override
    public boolean canMate(Animal other) {
        if (isCarcass() || !super.canMate(other)) return false;
        if (getSpec().requireOppositeSex()) {
            return other instanceof AnimalBase o && !o.isCarcass() && o.getSex() != getSex();
        }
        return true;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        if (getSpec().birthType() == BirthType.EGG) {
            if (otherParent instanceof AnimalBase mate) onEggBirth(level, mate);
            return null;                                      // sem filhote vivo: o ovo e Etapa 7
        }
        AnimalBase child = createChild(level, otherParent);
        if (child != null && otherParent instanceof AnimalBase other) {
            child.inheritFrom(this, other);
        }
        return child;
    }

    /**
     * Gancho de {@link BirthType#EGG}: chamado no lugar do nascimento do filhote (no animal que executa o BreedGoal;
     * decida voce quem poe, ex.: a femea). Vazio ate a Etapa 7 (entidade de ovo).
     */
    protected void onEggBirth(ServerLevel level, AnimalBase mate) {}

    public BirthType getBirthType() { return getSpec().birthType(); }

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

    // ================================================================== spawn / tracos

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        groupData = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        setPersistenceRequired();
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
        setPersonality(spec.personality());
        setPurity(spec.purity());
        genes = AnimalGenes.roll(spec, random);
        genes.apply(this, spec);
        setHealth(getMaxHealth());
        setHunger(getMaxHunger());
        if (isGrowthEnabled()) {          // spawn natural = adulto (como no Prelude); sem filhote vanilla por idade
            setAge(0);
            setGrowthSize(getFinalSize());
            applyGrowthStats(true);
        }
        refreshAgeStage();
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
        setPersonality(random.nextBoolean() ? a.getPersonality() : b.getPersonality());
        setPurity(inheritPurity(a, b));
        genes = AnimalGenes.inherit(spec, a.genes, b.genes, random);
        genes.apply(this, spec);
        setHealth(getMaxHealth());
        setHunger(getMaxHunger());
        refreshAgeStage();
        if (spec.restrictsToHome() && a.hasRestriction()) {
            restrictTo(a.getRestrictCenter(), Math.round(a.getRestrictRadius()));
        }
        traitsRolled = true;
    }

    /** PURE+PURE da mesma especie = PURE; especies diferentes = HYBRID; resto = INPURE. */
    protected AnimalDnaPurity inheritPurity(AnimalBase a, AnimalBase b) {
        if (a.getType() != b.getType()) return AnimalDnaPurity.HYBRID;
        if (a.getPurity() == AnimalDnaPurity.PURE && b.getPurity() == AnimalDnaPurity.PURE) return AnimalDnaPurity.PURE;
        return a.getPurity() == AnimalDnaPurity.NONE && b.getPurity() == AnimalDnaPurity.NONE
                ? AnimalDnaPurity.NONE : AnimalDnaPurity.INPURE;
    }

    private int homeRadius() {
        return (int) AnimalAttributeHelper.value(this, AnimalLibAttributes.WANDER_RADIUS, 16.0D);
    }

    // ================================================================== visual procedural (cliente)

    /** Tem algo procedural para ticar? (cauda com ossos ou inclinacao do corpo) */
    public boolean hasProceduralVisuals() {
        AnimalSpec spec = getSpec();
        return spec.procedural().hasTail() || spec.bodyPitchEnabled();
    }

    /** Estado procedural deste animal (so no cliente; null antes do 1o tick ou se nao houver). */
    @Nullable
    public ProceduralTurn getProcedural() { return procedural; }

    /**
     * Inclinacao-alvo do corpo em graus (positivo = olhando para baixo): so enquanto nada (dentro d'agua) ou voa
     * (fora do chao); 0 dormindo/carcaca. Usa o xRot que o MoveControl (SmoothSwimming/Flying) ja escreve.
     */
    public float getProceduralBodyXRot() {
        AnimalSpec spec = getSpec();
        if (!spec.bodyPitchEnabled() || isCarcass() || isAnimalAsleep()) return 0.0F;
        boolean active = spec.mobility() == Mobility.FLYING ? !onGround() : isInWater();
        float max = spec.procedural().maxBodyPitch();
        return active ? Mth.clamp(getXRot(), -max, max) : 0.0F;
    }

    /**
     * Esta se movendo, para fins de ANIMACAO? Compara a posicao com a do tick anterior (limiar baixo), entao filhotes
     * lentos tambem andam (o isMoving() do GeckoLib exige walkAnimation.speed &gt; 0.15, que filhotes nao alcancam).
     * Voando/nadando conta o movimento vertical tambem.
     */
    public boolean isMovingVisually() {
        if (isCarcass()) return false;
        double dx = getX() - xo;
        double dy = getY() - yo;
        double dz = getZ() - zo;
        boolean vertical = getSpec().mobility() == Mobility.FLYING || getSpec().mobility() == Mobility.WATER || isInWater();
        return dx * dx + dz * dz + (vertical ? dy * dy : 0.0D) > 2.5E-7D;
    }

    // ================================================================== comportamentos basicos

    /** HUNTER: o alvo e presa? (tag animallib:prey, adulto, outra especie, e com fome suficiente). */
    public boolean isPrey(LivingEntity target) {
        if (isBaby() || isCarcass() || target == this || !target.isAlive()) return false;
        if (target.getType() == getType() || !target.getType().is(AnimalLibTags.PREY)) return false;
        return getMaxHunger() <= 0F || getHungerFraction() < getSpec().huntBelow();
    }

    /** TERRITORIAL: o alvo e um intruso? (jogador fora do criativo dentro do raio da casa). */
    public boolean isIntruder(LivingEntity target) {
        if (isBaby() || isCarcass() || !(target instanceof Player p) || p.isCreative() || p.isSpectator()) return false;
        Vec3 center = hasRestriction() ? Vec3.atCenterOf(getRestrictCenter()) : position();
        double r = getSpec().territoryRadius();
        return p.distanceToSqr(center) <= r * r;
    }

    // ================================================================== peso (so exibicao)

    public boolean hasWeight() { return getSpec().weight() > 0F; }

    /** Peso ADULTO da spec, na unidade da spec. */
    public double getAdultWeight() { return getSpec().weight(); }

    /** Peso atual na unidade da spec: adulto x escala^3 (filhote mais leve; /attribute scale conta). Nao afeta o jogo. */
    public double getWeight() {
        double scale = getScale();
        return getSpec().weight() * scale * scale * scale;
    }

    public double getWeight(WeightUnit unit) {
        return getSpec().weightUnit().convert(getWeight(), unit);
    }

    /** "numero + tipo do peso", ex.: "450 kg" ou "992 lb"; vazio se a especie nao tem peso. */
    public String getWeightText() {
        return hasWeight() ? getSpec().weightUnit().format(getWeight()) : "";
    }

    public String getWeightText(WeightUnit unit) {
        return hasWeight() ? unit.format(getWeight(unit)) : "";
    }

    // ================================================================== comida do chao / persistencia

    /** Fome recuperada ao comer 1 unidade deste item do chao (padrao: spec.foodNutrition(), 20). */
    public float getFoodNutrition(ItemStack food) {
        return getSpec().foodNutrition();
    }

    /** Chamado apos comer comida do chao (AnimalFindFoodGoal). Padrao: soma a fome. Sobrescreva para somar sons/animacoes. */
    public void onFoodEaten(ItemStack eaten, float nutrition) {
        addHunger(nutrition);
        heal(getFoodHeal(eaten));
    }

    /** Vida recuperada ao comer este item (padrao: spec.foodHeal(), 1). */
    public float getFoodHeal(ItemStack food) {
        return getSpec().foodHeal();
    }

    /** Animais da lib sao sempre persistentes: nunca despawnam por distancia. */
    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    // ================================================================== tick

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (isCarcass() && carcassClientTicks < CARCASS_FALL_TICKS) carcassClientTicks++;
            if (hasProceduralVisuals()) {
                if (procedural == null) procedural = new ProceduralTurn(this, getSpec().procedural());
                procedural.tick();
            }
            return;
        }
        if (appliedOverrides != AnimalAttributeOverrides.version()) {
            appliedOverrides = AnimalAttributeOverrides.version();
            AnimalAttributeOverrides.apply(this);
        }
        if (isCarcass()) {
            tickCarcass();
            return;
        }
        tickGrowth();
        tickHunger();
        if (tickCount % 20 == 0) {
            if (getSpec().ageStages().elderAfterTicks() > 0 && getGrowthProgress() >= 1F && !super.isBaby()) {
                adultTicks += 20;
            }
            refreshAgeStage();
            refreshConditions();
        }
    }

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
        if (!isGrowthEnabled() && isBaby() != wasBaby) {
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

    // ================================================================== CARCACA

    public CarcassStage getCarcassStage() { return CarcassStage.byId(entityData.get(DATA_CARCASS)); }
    public boolean isCarcass()            { return entityData.get(DATA_CARCASS) != 0; }
    public float getCarcassMeat()         { return carcassMeat; }

    private void setCarcassStage(CarcassStage stage) {
        entityData.set(DATA_CARCASS, (byte) stage.ordinal());
    }

    /** Decide se esta morte vira carcaca. /kill e void nunca viram (BYPASSES_INVULNERABILITY). */
    protected boolean canBecomeCarcass(DamageSource source) {
        return getSpec().carcass() != null && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    /**
     * Morte -> carcaca. Na 1a morte o animal NAO morre de verdade: volta a ter vida (a "vida da carcaca"),
     * perde a IA, cai no chao e passa a apodrecer. Quando a vida da carcaca zera (jogador/animal destroi),
     * a morte real acontece: solta o loot normal e some com fumaca.
     */
    @Override
    public void die(DamageSource source) {
        if (level().isClientSide) {
            super.die(source);
            return;
        }
        if (!isCarcass() && canBecomeCarcass(source)) {
            becomeCarcass(source);
            return;
        }
        if (isCarcass() && getCarcassStage() == CarcassStage.BONES) {
            // ossos: sem loot normal, so ossos + remains da especie (se registrado)
            spawnAtLocation(getBonesDrop());
            ItemStack remains = getRemainsDrop();
            if (!remains.isEmpty()) spawnAtLocation(remains);
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
            return;
        }
        super.die(source);
        if (isCarcass()) {
            // ja esta deitada: pula a animacao vanilla de queda (evitaria girar 180 graus)
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    protected void becomeCarcass(DamageSource source) {
        CarcassSpec c = getSpec().carcass();
        if (c == null) return;

        LivingEntity killer = getKillCredit();
        if (killer != null) killer.awardKillScore(this, deathScore, source);
        gameEvent(GameEvent.ENTITY_DIE);

        setHealth(Math.max(1.0F, getMaxHealth() * c.healthFraction()));
        setTarget(null);
        getNavigation().stop();
        stopRiding();
        ejectPassengers();
        if (isLeashed()) dropLeash(true, true);
        removeAllEffects();
        clearFire();
        setAnimalAsleep(false);
        setFleeing(false);
        setAnimalSitting(false);
        setEating(false);
        setNoGravity(false);                                  // voador morto CAI no chao
        resetLove();

        carcassAge = 0;
        carcassMeat = c.meat();
        setCarcassStage(CarcassStage.FRESH);
        onBecameCarcass(source);
    }

    /** Gancho: ex. setSitting(false), tocar som, soltar item da mao... */
    protected void onBecameCarcass(DamageSource source) {}

    /** Gancho: a carcaca sumiu (apodreceu por completo). */
    protected void onCarcassRemoved() {}

    private void tickCarcass() {
        CarcassSpec c = getSpec().carcass();
        if (c == null) {
            discard();
            return;
        }
        carcassAge++;
        int decayStart = c.freshTicks();
        int bonesStart = decayStart + c.decayTicks();
        CarcassStage target = carcassAge < decayStart ? CarcassStage.FRESH
                : carcassAge < bonesStart ? CarcassStage.DECAYING : CarcassStage.BONES;
        if (target.ordinal() > getCarcassStage().ordinal()) {
            setCarcassStage(target);
        }
        if (carcassAge >= bonesStart + c.bonesTicks()) {
            onCarcassRemoved();
            discard();
        }
    }

    /** Pode {@code eater} comer esta carcaca? Padrao: dieta compativel com o estagio e outra especie. */
    public boolean canBeEatenBy(AnimalBase eater) {
        if (!isCarcass() || carcassMeat <= 0F || eater == this || eater.isCarcass()) return false;
        if (eater.getType() == getType() && !eater.getSpec().cannibal()) return false;   // canibalismo: opcional por especie
        return switch (getCarcassStage()) {
            case FRESH -> eater.getSpec().diet().eatsFreshCarcass();
            case DECAYING -> eater.getSpec().diet().eatsRottenCarcass();
            default -> false;
        };
    }

    /** Arranca ate {@code amount} de carne (servidor). Devolve quanto foi realmente consumido. */
    public float biteCarcass(float amount) {
        if (level().isClientSide || !isCarcass() || carcassMeat <= 0F) return 0F;
        float eaten = Math.min(amount, carcassMeat);
        carcassMeat -= eaten;
        if (carcassMeat <= 0F && getCarcassStage() != CarcassStage.BONES) {
            CarcassSpec c = getSpec().carcass();
            if (c != null) carcassAge = c.freshTicks() + c.decayTicks();
            setCarcassStage(CarcassStage.BONES);
        }
        return eaten;
    }

    /** Chamado no COMEDOR apos cada mordida. Padrao: vira fome. */
    public void onCarcassEaten(float amount) {
        addHunger(amount);
        float bite = getSpec().carcassBite();                       // mordida cheia = foodHeal; menor = proporcional
        if (bite > 0F) heal(getSpec().foodHeal() * Math.min(1.0F, amount / bite));
    }

    /** Remains da especie ({@code <nome>_remains}) soltos junto com os ossos; vazio se a especie nao tem. */
    protected ItemStack getRemainsDrop() {
        AnimalEntry<?> entry = AnimalEntry.find(getType());
        return entry != null && entry.remains() != null ? new ItemStack(entry.remains().get()) : ItemStack.EMPTY;
    }

    /** Ossos soltos quando a carcaca em estagio BONES e destruida. */
    protected ItemStack getBonesDrop() {
        return new ItemStack(Items.BONE, 1 + getRandom().nextInt(3));
    }

    /** Hitbox deitada. Sobrescreva para ajustar por especie. */
    protected EntityDimensions carcassDimensions(EntityDimensions base) {
        return EntityDimensions.scalable(
                Math.max(base.width(), base.height() * 0.7F),
                Math.max(0.3F, base.width() * 0.6F));
    }

    /** 0..1: quanto o corpo ja tombou (client). Use no renderer: {@code progress * 90} graus em Z. */
    public float getCarcassFallProgress(float partialTick) {
        float t = (carcassClientTicks + partialTick) / (float) CARCASS_FALL_TICKS * 1.6F;
        return Math.min(1.0F, Mth.sqrt(Math.max(0F, t)));
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_SIZE.equals(key)) {
            refreshDimensions();                       // roda no servidor E no cliente
            onDimensionsChanged();
            if (!level().isClientSide) {
                applyGrowthStats(false);
                refreshAgeStage();
            }
        } else if (DATA_CARCASS.equals(key)) {
            refreshDimensions();
            onDimensionsChanged();
            if (level().isClientSide) {
                // entidade que acabou de entrar na tela ja caida: sem animacao; transicao ao vivo: anima
                carcassClientTicks = tickCount <= 1 ? CARCASS_FALL_TICKS : 0;
            }
        }
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return !isCarcass() && super.canBeSeenAsEnemy();
    }

    @Override
    public boolean isPushable() {
        return !isCarcass() && super.isPushable();
    }

    @Override
    public void playAmbientSound() {
        if (!isCarcass()) super.playAmbientSound();
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (isCarcass()) return InteractionResult.PASS;

        ItemStack stack = player.getItemInHand(hand);
        if (canPlayerFeed(stack)) {
            if (!level().isClientSide) feedFromPlayer(player, stack);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);                 // cheio: o vanilla usa a comida para cruzar
    }

    /**
     * Alimentacao manual: comida aceita + fome ligada + estomago NAO cheio. Com o estomago cheio a interacao cai
     * no vanilla (entrar no cio / acelerar filhote).
     */
    public boolean canPlayerFeed(ItemStack stack) {
        return getSpec().playerFeeding() && getMaxHunger() > 0F && getHunger() < getMaxHunger() && isFood(stack);
    }

    /** Consome 1 item (exceto no criativo) e aplica o mesmo valor do goal: fome ({@code getFoodNutrition}) + vida. */
    protected void feedFromPlayer(Player player, ItemStack stack) {
        ItemStack eaten = stack.copyWithCount(1);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        playSound(SoundEvents.GENERIC_EAT, 1.0F, 1.0F);
        onFoodEaten(eaten, getFoodNutrition(eaten));
    }

    // ================================================================== NBT

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("AnimalSex", (byte) getSex().ordinal());
        tag.putInt("AnimalVariant", getVariant());
        tag.putBoolean("AnimalTraitsRolled", traitsRolled);
        tag.put("AnimalGenes", genes.save());
        tag.putFloat("AnimalHunger", getHunger());
        tag.putString("AnimalPersonality", getPersonality().name());
        tag.putString("AnimalPurity", getPurity().name());
        ListTag conditions = new ListTag();
        for (AnimalCondition c : getConditions()) {
            if (!c.isTransient()) conditions.add(StringTag.valueOf(c.name()));
        }
        tag.put("AnimalConditions", conditions);
        tag.putByte("CarcassStage", (byte) getCarcassStage().ordinal());
        tag.putInt("CarcassAge", carcassAge);
        tag.putFloat("CarcassMeat", carcassMeat);
        tag.putFloat("AnimalSize", getSyncedSize());
        tag.putInt("AnimalAdultTicks", adultTicks);
        if (hasRestriction()) {
            BlockPos c = getRestrictCenter();
            tag.putIntArray("AnimalHome", new int[] {c.getX(), c.getY(), c.getZ(), Math.round(getRestrictRadius())});
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setPersistenceRequired();                         // mundos antigos (PersistenceRequired=false) tambem
        setSex(AnimalSex.byId(tag.getByte("AnimalSex")));
        setVariant(tag.getInt("AnimalVariant"));
        traitsRolled = tag.getBoolean("AnimalTraitsRolled");
        genes = AnimalGenes.load(tag.getCompound("AnimalGenes"));
        if (tag.contains("AnimalHunger")) setHunger(tag.getFloat("AnimalHunger"));
        if (tag.contains("AnimalPersonality")) {
            try { setPersonality(AnimalPersonality.valueOf(tag.getString("AnimalPersonality"))); }
            catch (IllegalArgumentException ignored) { }
        }
        if (tag.contains("AnimalPurity")) {
            try { setPurity(AnimalDnaPurity.valueOf(tag.getString("AnimalPurity"))); }
            catch (IllegalArgumentException ignored) { }
        }
        entityData.set(DATA_CONDITIONS, 0);
        for (Tag t : tag.getList("AnimalConditions", Tag.TAG_STRING)) {
            try { setCondition(AnimalCondition.valueOf(t.getAsString()), true); }
            catch (IllegalArgumentException ignored) { }
        }
        adultTicks = tag.getInt("AnimalAdultTicks");
        if (isGrowthEnabled()) {
            if (tag.contains("AnimalSize")) setGrowthSize(tag.getFloat("AnimalSize"));
            else if (tag.contains("CurrentSize")) setGrowthSize(tag.getFloat("CurrentSize"));   // mundos do Prelude
        }
        carcassAge = tag.getInt("CarcassAge");
        carcassMeat = tag.getFloat("CarcassMeat");
        setCarcassStage(CarcassStage.byId(tag.getByte("CarcassStage")));
        if (!level().isClientSide) refreshAgeStage();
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
