package net.rexbrx.mynt.server.entity.pathing;

import java.util.Comparator;
import java.util.EnumSet;

import javax.annotation.Nullable;

import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import net.rexbrx.mynt.server.entity.attribute.AnimalAttributeHelper;
import net.rexbrx.mynt.server.entity.attribute.AnimalLibAttributes;
import net.rexbrx.mynt.server.entity.core.AnimalBase;

/** HERD_ALARM: foge junto (para longe de quem esta fugindo) quando um da mesma especie a 14 blocos esta em fuga. Basico. */
public class AnimalHerdAlarmGoal extends Goal {
    private static final double RADIUS = 14.0D;
    private static final int MAX_TICKS = 100;

    private final AnimalBase mob;
    @Nullable
    private Vec3 destination;
    private int ticks;

    public AnimalHerdAlarmGoal(AnimalBase mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (mob.isFleeing() || mob.isCarcass() || mob.isAnimalSitting() || mob.isVehicle()) return false;
        if (mob.getRandom().nextInt(reducedTickDelay(5)) != 0) return false;

        AnimalBase alarmed = mob.level().getEntitiesOfClass(AnimalBase.class, mob.getBoundingBox().inflate(RADIUS),
                        o -> o != mob && o.getType() == mob.getType() && o.isFleeing() && !o.isCarcass())
                .stream()
                .min(Comparator.comparingDouble(mob::distanceToSqr))
                .orElse(null);
        if (alarmed == null) return false;

        destination = AnimalPathing.findPosAwayFrom(mob, alarmed.position(), 16, 7);
        return destination != null;
    }

    @Override
    public void start() {
        ticks = 0;
        mob.setAnimalAsleep(false);
        mob.setFleeing(true);
        double speed = AnimalAttributeHelper.value(mob, AnimalLibAttributes.PANIC_SPEED, 1.5D);
        AnimalPathing.moveTo(mob, destination, speed);
    }

    @Override
    public boolean canContinueToUse() {
        return ++ticks < MAX_TICKS && !mob.getNavigation().isDone();
    }

    @Override
    public void stop() {
        mob.setFleeing(false);
        mob.getNavigation().stop();
        destination = null;
    }
}
