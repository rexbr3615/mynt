package net.rexbrx.mynt.server.entity.pathing;

import java.util.EnumSet;

import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.rexbrx.mynt.server.entity.core.AnimalBase;
import net.rexbrx.mynt.server.entity.core.AnimalSpec;

/**
 * Dorme conforme o ciclo dia/noite da especie (Activity). Acorda ao tomar dano, ao entrar no cio
 * ou quando um jogador nao-agachado chega a 4 blocos.
 */
public class AnimalSleepGoal extends Goal {
    private final AnimalBase mob;
    private int checkTimer;

    public AnimalSleepGoal(AnimalBase mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (mob.getSpec().activity() == AnimalSpec.Activity.CATHEMERAL) return false;
        if (!mob.shouldSleepNow()) return false;
        if (!mob.onGround() || mob.isInWaterOrBubble() || mob.isVehicle()) return false;
        if (mob.isFleeing() || mob.getTarget() != null || mob.isInLove()) return false;
        if (mob.getRandom().nextInt(reducedTickDelay(60)) != 0) return false;
        return !disturbed();
    }

    @Override
    public boolean canContinueToUse() {
        return mob.isAnimalAsleep() && mob.shouldSleepNow() && !mob.isInLove();
    }

    @Override
    public void start() {
        mob.getNavigation().stop();
        mob.setAnimalAsleep(true);
        checkTimer = 0;
    }

    @Override
    public void tick() {
        if (++checkTimer % 10 == 0 && disturbed()) {
            mob.setAnimalAsleep(false);
        }
    }

    @Override
    public boolean isInterruptable() {
        return true;
    }

    @Override
    public void stop() {
        mob.setAnimalAsleep(false);
    }

    private boolean disturbed() {
        Player p = mob.level().getNearestPlayer(mob, 4.0D);
        return p != null && !p.isCrouching() && !p.isSpectator();
    }
}
