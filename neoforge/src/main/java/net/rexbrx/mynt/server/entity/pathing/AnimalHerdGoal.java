package net.rexbrx.mynt.server.entity.pathing;

import java.util.Comparator;
import java.util.EnumSet;

import javax.annotation.Nullable;

import net.minecraft.world.entity.ai.goal.Goal;
import net.rexbrx.mynt.server.entity.attribute.AnimalAttributeHelper;
import net.rexbrx.mynt.server.entity.attribute.AnimalLibAttributes;
import net.rexbrx.mynt.server.entity.core.AnimalBase;

/**
 * Rebanho: o lider e o adulto vivo da mesma especie com menor ID de entidade (eleicao deterministica,
 * sem estado salvo). Os demais se aproximam ate HERD_SPACING do lider.
 */
public class AnimalHerdGoal extends Goal {
    private static final double SEARCH_RANGE = 24.0D;

    private final AnimalBase mob;
    private final double speed;
    @Nullable
    private AnimalBase leader;
    private int recalc;

    public AnimalHerdGoal(AnimalBase mob, double speed) {
        this.mob = mob;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    private double spacing() {
        return AnimalAttributeHelper.value(mob, AnimalLibAttributes.HERD_SPACING, 6.0D);
    }

    @Override
    public boolean canUse() {
        if (mob.isBaby() || mob.isAnimalAsleep() || mob.isVehicle()) return false;
        if (mob.getRandom().nextInt(reducedTickDelay(20)) != 0) return false;

        AnimalBase elected = mob.level().getEntitiesOfClass(AnimalBase.class,
                        mob.getBoundingBox().inflate(SEARCH_RANGE),
                        e -> e.getType() == mob.getType() && e.isAlive() && !e.isBaby())
                .stream()
                .min(Comparator.comparingInt(AnimalBase::getId))
                .orElse(null);

        if (elected == null || elected == mob) return false;
        double spacing = spacing();
        if (mob.distanceToSqr(elected) < spacing * spacing) return false;
        leader = elected;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (leader == null || !leader.isAlive() || mob.isAnimalAsleep()) return false;
        double stop = spacing() * 0.5D;
        return mob.distanceToSqr(leader) > stop * stop;
    }

    @Override
    public void start() {
        recalc = 0;
    }

    @Override
    public void tick() {
        if (leader != null && --recalc <= 0) {
            recalc = adjustedTickDelay(10);
            mob.getNavigation().moveTo(leader, speed);
        }
    }

    @Override
    public void stop() {
        leader = null;
        mob.getNavigation().stop();
    }
}
