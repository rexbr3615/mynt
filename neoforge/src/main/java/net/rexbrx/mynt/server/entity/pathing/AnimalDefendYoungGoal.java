package net.rexbrx.mynt.server.entity.pathing;

import java.util.Comparator;
import java.util.EnumSet;

import javax.annotation.Nullable;

import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.rexbrx.mynt.server.entity.core.AnimalBase;

/** PROTECTIVE: adulto ataca quem feriu (ha ate 5 s) um filhote da mesma especie num raio de 16 blocos. Implementacao basica. */
public class AnimalDefendYoungGoal extends Goal {
    private static final double RADIUS = 16.0D;

    private final AnimalBase mob;
    @Nullable
    private LivingEntity attacker;

    public AnimalDefendYoungGoal(AnimalBase mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        if (mob.isBaby() || mob.isCarcass() || mob.getTarget() != null) return false;
        if (mob.getRandom().nextInt(reducedTickDelay(10)) != 0) return false;

        attacker = mob.level().getEntitiesOfClass(AnimalBase.class, mob.getBoundingBox().inflate(RADIUS),
                        b -> b != mob && b.getType() == mob.getType() && b.isBaby() && b.isAlive()
                                && b.getLastHurtByMob() != null && b.tickCount - b.getLastHurtByMobTimestamp() < 100)
                .stream()
                .min(Comparator.comparingDouble(mob::distanceToSqr))
                .map(AnimalBase::getLastHurtByMob)
                .filter(a -> a != mob && a.getType() != mob.getType() && a.isAlive()
                        && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(a))
                .orElse(null);
        return attacker != null;
    }

    @Override
    public void start() {
        mob.setTarget(attacker);
    }

    @Override
    public boolean canContinueToUse() {
        return false;     // so define o alvo; o resto e com o MeleeAttackGoal
    }
}
