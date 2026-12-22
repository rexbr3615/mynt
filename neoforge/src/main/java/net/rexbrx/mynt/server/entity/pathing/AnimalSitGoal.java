package net.rexbrx.mynt.server.entity.pathing;

import net.minecraft.world.entity.ai.goal.Goal;
import net.rexbrx.mynt.server.entity.core.AnimalBase;

import java.util.EnumSet;

/**
 * Animal sentado nao anda (nem foge, nem dorme em outro lugar). Controlado por
 * {@code AnimalBase#setAnimalSitting}. Prioridade 0, so flag MOVE (nao briga com o FloatGoal).
 */
public class AnimalSitGoal extends Goal {
    private final AnimalBase mob;

    public AnimalSitGoal(AnimalBase mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return mob.isAnimalSitting() && !mob.isCarcass() && !mob.isInWaterOrBubble();
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void start() {
        mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (!mob.getNavigation().isDone()) mob.getNavigation().stop();
    }
}
