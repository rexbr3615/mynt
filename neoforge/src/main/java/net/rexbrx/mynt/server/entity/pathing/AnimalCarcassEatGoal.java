package net.rexbrx.mynt.server.entity.pathing;

import java.util.Comparator;
import java.util.EnumSet;

import javax.annotation.Nullable;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.goal.Goal;
import net.rexbrx.mynt.server.entity.core.AnimalBase;

/**
 * Come carcacas proximas quando o animal esta com fome. A dieta decide o que pode comer:
 * carne fresca (CARNIVORE/PISCIVORE/OMNIVORE/DETRITIVORE) ou carcaca em decomposicao (so detritivoros).
 * Cada mordida tira {@code spec.carcassBite()} de carne e chama {@link AnimalBase#onCarcassEaten}.
 */
public class AnimalCarcassEatGoal extends Goal {
    /** Come ate este nivel de fome (fracao do estomago). */
    private static final float STOP_AT = 0.95F;
    /** So procura carcaca abaixo deste nivel de fome. */
    private static final float START_AT = 0.75F;
    private static final int BITE_INTERVAL = 30;

    private final AnimalBase mob;
    private final double speed;
    private final double radius;
    @Nullable
    private AnimalBase target;
    private int biteTimer;
    private int repath;

    public AnimalCarcassEatGoal(AnimalBase mob, double speed, double radius) {
        this.mob = mob;
        this.speed = speed;
        this.radius = radius;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (mob.isCarcass() || mob.isBaby() || mob.isAnimalAsleep() || mob.isVehicle()) return false;
        if (mob.getMaxHunger() <= 0F || mob.getHungerFraction() >= START_AT) return false;
        if (mob.getRandom().nextInt(reducedTickDelay(20)) != 0) return false;

        target = mob.level().getEntitiesOfClass(AnimalBase.class, mob.getBoundingBox().inflate(radius, 8.0D, radius),
                        c -> c.canBeEatenBy(mob))
                .stream()
                .min(Comparator.comparingDouble(mob::distanceToSqr))
                .orElse(null);
        return target != null;
    }

    @Override
    public boolean canContinueToUse() {
        return target != null && target.canBeEatenBy(mob) && mob.getHungerFraction() < STOP_AT && !mob.isFleeing();
    }

    @Override
    public void start() {
        biteTimer = 0;
        repath = 0;
    }

    private boolean inReach() {
        double reach = mob.getBbWidth() * 0.5D + target.getBbWidth() * 0.5D + 1.0D;
        return mob.distanceToSqr(target) <= reach * reach;
    }

    @Override
    public void tick() {
        if (target == null) return;
        mob.getLookControl().setLookAt(target, 30.0F, 30.0F);

        if (!inReach()) {
            mob.setEating(false);
            if (--repath <= 0) {
                repath = adjustedTickDelay(10);
                mob.getNavigation().moveTo(target, speed);
            }
            return;
        }

        mob.getNavigation().stop();
        mob.setEating(true);
        if (++biteTimer < BITE_INTERVAL) return;
        biteTimer = 0;

        float eaten = target.biteCarcass(mob.getSpec().carcassBite());
        if (eaten > 0F) {
            mob.playSound(SoundEvents.GENERIC_EAT, 1.0F, 0.8F + mob.getRandom().nextFloat() * 0.4F);
            mob.onCarcassEaten(eaten);
        }
    }

    @Override
    public void stop() {
        mob.setEating(false);
        target = null;
        mob.getNavigation().stop();
    }
}
