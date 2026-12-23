package net.rexbrx.mynt.server.entity.pathing;

import java.util.Comparator;
import java.util.EnumSet;

import javax.annotation.Nullable;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.rexbrx.mynt.server.entity.core.AnimalBase;

/**
 * Procura comida SOLTA no chao (ItemEntity) aceita pela dieta/{@code isFood} e come (adaptado do FindFoodGoal do Prelude).
 * Ao chegar: para, liga {@code EATING} (animacoes eat_in/eat/eat_out) por {@code eatTicks}, consome 1 item e chama
 * {@link AnimalBase#onFoodEaten} com {@link AnimalBase#getFoodNutrition}.
 * Adicionado sozinho pela {@code AnimalBase} quando a especie tem dieta e fome.
 */
public class AnimalFindFoodGoal extends Goal {
    public static final float DEFAULT_EAT_BELOW = 0.75F;
    public static final int DEFAULT_EAT_TICKS = 30;

    private final AnimalBase mob;
    private final double speed;
    private final double radius;
    private final float eatBelow;
    private final int eatTicks;

    @Nullable
    private ItemEntity target;
    private int eatTimer;
    private int repath;

    public AnimalFindFoodGoal(AnimalBase mob, double speed, double radius) {
        this(mob, speed, radius, DEFAULT_EAT_BELOW, DEFAULT_EAT_TICKS);
    }

    /** @param eatBelow so procura comida com a fome abaixo desta fracao (1.0 = sempre que nao estiver cheio, como no Prelude) */
    public AnimalFindFoodGoal(AnimalBase mob, double speed, double radius, float eatBelow, int eatTicks) {
        this.mob = mob;
        this.speed = speed;
        this.radius = radius;
        this.eatBelow = eatBelow;
        this.eatTicks = eatTicks;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean hungry() {
        return mob.getMaxHunger() > 0F && (mob.getHungerFraction() < eatBelow && mob.getHunger() < mob.getMaxHunger());
    }

    private boolean busy() {
        return mob.isCarcass() || mob.isAnimalAsleep() || mob.isAnimalSitting() || mob.isFleeing() || mob.isVehicle();
    }

    @Override
    public boolean canUse() {
        if (busy() || !hungry()) return false;
        if (mob.getRandom().nextInt(reducedTickDelay(10)) != 0) return false;
        target = findFood();
        return target != null;
    }

    @Override
    public boolean canContinueToUse() {
        return target != null && target.isAlive() && !busy() && hungry() && mob.isFood(target.getItem());
    }

    @Override
    public void start() {
        eatTimer = 0;
        repath = 0;
    }

    @Nullable
    private ItemEntity findFood() {
        return mob.level().getEntitiesOfClass(ItemEntity.class,
                        mob.getBoundingBox().inflate(radius, radius / 2.0D, radius),
                        e -> e.isAlive() && mob.isFood(e.getItem()))
                .stream()
                .min(Comparator.comparingDouble(mob::distanceToSqr))
                .orElse(null);
    }

    private boolean inReach() {
        double reach = mob.getBbWidth() * 0.5D + 1.0D;
        return mob.distanceToSqr(target) <= reach * reach;
    }

    @Override
    public void tick() {
        if (target == null || !target.isAlive()) return;
        mob.getLookControl().setLookAt(target, 30.0F, 30.0F);

        if (!inReach()) {
            eatTimer = 0;
            mob.setEating(false);
            if (--repath <= 0) {
                repath = adjustedTickDelay(10);
                mob.getNavigation().moveTo(target, speed);
            }
            return;
        }

        mob.getNavigation().stop();
        mob.setEating(true);
        if (++eatTimer >= eatTicks) eat();
    }

    private void eat() {
        ItemEntity entity = target;
        target = null;
        mob.setEating(false);
        if (entity == null || !entity.isAlive()) return;

        ItemStack stack = entity.getItem();
        if (!mob.isFood(stack)) return;

        ItemStack eaten = stack.copyWithCount(1);
        ItemStack remaining = stack.copy();
        remaining.shrink(1);
        if (remaining.isEmpty()) entity.discard();
        else entity.setItem(remaining);                 // setItem sincroniza com os clientes

        mob.playSound(SoundEvents.GENERIC_EAT, 1.0F, 1.0F);
        mob.onFoodEaten(eaten, mob.getFoodNutrition(eaten));
    }

    @Override
    public void stop() {
        mob.setEating(false);
        target = null;
        mob.getNavigation().stop();
    }
}
