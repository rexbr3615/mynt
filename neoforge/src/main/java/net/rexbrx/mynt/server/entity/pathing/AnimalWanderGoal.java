package net.rexbrx.mynt.server.entity.pathing;

import java.util.EnumSet;

import javax.annotation.Nullable;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import net.rexbrx.mynt.server.entity.attribute.AnimalAttributeHelper;
import net.rexbrx.mynt.server.entity.attribute.AnimalLibAttributes;
import net.rexbrx.mynt.server.entity.core.AnimalBase;

/**
 * Passeio aleatorio ciente de mobilidade e de "casa": se o animal se afastou demais, volta para ela.
 * Raio de cada passeio e derivado do atributo WANDER_RADIUS.
 */
public class AnimalWanderGoal extends Goal {
    private final AnimalBase mob;
    private final double speed;
    private final int interval;
    @Nullable
    private Vec3 target;

    public AnimalWanderGoal(AnimalBase mob, double speed) {
        this(mob, speed, 120);
    }

    public AnimalWanderGoal(AnimalBase mob, double speed, int interval) {
        this.mob = mob;
        this.speed = speed;
        this.interval = interval;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (mob.isVehicle() || mob.isAnimalAsleep() || mob.getNoActionTime() >= 100) return false;
        if (mob.getRandom().nextInt(reducedTickDelay(interval)) != 0) return false;
        target = pickTarget();
        return target != null;
    }

    @Nullable
    private Vec3 pickTarget() {
        double radius = AnimalAttributeHelper.value(mob, AnimalLibAttributes.WANDER_RADIUS, 16.0D);
        int step = Mth.clamp((int) (radius / 2.0D), 4, 12);
        int vertical = Math.min(step, 7);

        if (mob.hasRestriction()) {
            Vec3 home = Vec3.atBottomCenterOf(mob.getRestrictCenter());
            double limit = mob.getRestrictRadius() * 0.75D;
            if (mob.position().distanceToSqr(home) > limit * limit) {
                Vec3 back = AnimalPathing.findPosTowards(mob, home, step, vertical);
                if (back != null) return back;
            }
        }
        return AnimalPathing.findWanderPos(mob, step, vertical);
    }

    @Override
    public boolean canContinueToUse() {
        return !mob.getNavigation().isDone() && !mob.isVehicle() && !mob.isAnimalAsleep();
    }

    @Override
    public void start() {
        if (target != null) AnimalPathing.moveTo(mob, target, speed);
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
        target = null;
    }
}
