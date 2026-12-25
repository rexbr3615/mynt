package net.rexbrx.mynt.server.entity.pathing;

import java.util.Comparator;
import java.util.EnumSet;

import javax.annotation.Nullable;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.rexbrx.mynt.server.entity.attribute.AnimalAttributeHelper;
import net.rexbrx.mynt.server.entity.attribute.AnimalLibAttributes;
import net.rexbrx.mynt.server.entity.core.AnimalBase;
import net.rexbrx.mynt.server.entity.core.AnimalSpec;
import net.rexbrx.mynt.server.entity.data.AnimalPersonality;
import net.rexbrx.mynt.server.entity.registry.AnimalLibTags;

/**
 * Fuga: reage a (a) dano/fogo/gelo recente, (b) predadores (tag animallib:predators),
 * (c) jogadores, se a especie for "skittish", (d) ameacas extras da {@link AnimalSpec}.
 * A velocidade vem do atributo PANIC_SPEED e o raio de percepcao de SIGHT_RANGE.
 */
public class AnimalFleeGoal extends Goal {
    private static final int MAX_FLEE_TICKS = 200;

    private final AnimalBase mob;
    @Nullable
    private LivingEntity threat;
    @Nullable
    private Vec3 destination;
    private int runningTicks;
    private int scanCooldown;

    public AnimalFleeGoal(AnimalBase mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    private double sight() {
        double base = AnimalAttributeHelper.value(mob, AnimalLibAttributes.SIGHT_RANGE, 12.0D);
        return mob.getPersonality() == AnimalPersonality.SHY ? base * 1.25D : base;
    }

    private boolean recentlyHurt() {
        LivingEntity attacker = mob.getLastHurtByMob();
        boolean byAttacker = attacker != null && mob.tickCount - mob.getLastHurtByMobTimestamp() < 100;
        return byAttacker || mob.isOnFire() || mob.isFreezing();
    }

    @Override
    public boolean canUse() {
        if (mob.isVehicle() || mob.isCarcass()) return false;
        if (mob.getPersonality() == AnimalPersonality.AGGRESSIVE || mob.getSpec().combatant()) return false;

        boolean hurt = recentlyHurt();
        if (hurt) {
            threat = mob.getLastHurtByMob();
        } else {
            if (scanCooldown-- > 0) return false;
            scanCooldown = 10;
            threat = findThreat();
            if (threat == null) return false;
        }
        return planFlight();
    }

    @Nullable
    private LivingEntity findThreat() {
        double range = sight();
        return mob.level().getEntitiesOfClass(LivingEntity.class,
                        mob.getBoundingBox().inflate(range, range / 2.0D, range), this::isThreat)
                .stream()
                .min(Comparator.comparingDouble(mob::distanceToSqr))
                .orElse(null);
    }

    private boolean isThreat(LivingEntity e) {
        if (e == mob || !e.isAlive() || e.getType() == mob.getType()) return false;
        double range = sight();
        if (mob.distanceToSqr(e) > range * range) return false;

        AnimalSpec spec = mob.getSpec();
        if (spec.fleesPredators() && e.getType().is(AnimalLibTags.PREDATORS)) return mob.hasLineOfSight(e);
        if ((spec.skittish() || mob.getPersonality() == AnimalPersonality.SHY) && e instanceof Player p && !p.isCreative() && !p.isSpectator()) {
            // agachado = menos ameacador (so assusta de perto)
            boolean close = mob.distanceToSqr(p) < 16.0D;
            return (!p.isCrouching() || close) && mob.hasLineOfSight(p);
        }
        return spec.extraThreat().test(e) && mob.hasLineOfSight(e);
    }

    private boolean planFlight() {
        Vec3 from = threat != null ? threat.position() : mob.position();
        Vec3 pos = AnimalPathing.findPosAwayFrom(mob, from, 16, 7);
        if (pos == null) return false;
        if (threat != null && threat.distanceToSqr(pos.x, pos.y, pos.z) <= threat.distanceToSqr(mob)) return false;
        destination = pos;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (runningTicks >= MAX_FLEE_TICKS) return false;
        if (!mob.getNavigation().isDone()) return true;
        double near = sight() * 0.6D;
        return threat != null && threat.isAlive() && mob.distanceToSqr(threat) < near * near;
    }

    @Override
    public void start() {
        runningTicks = 0;
        mob.setFleeing(true);
        moveToDestination();
    }

    @Override
    public void tick() {
        runningTicks++;
        if (mob.getNavigation().isDone() && threat != null && threat.isAlive() && planFlight()) {
            moveToDestination();
        }
    }

    private void moveToDestination() {
        if (destination == null) return;
        double speed = AnimalAttributeHelper.value(mob, AnimalLibAttributes.PANIC_SPEED, 1.5D);
        AnimalPathing.moveTo(mob, destination, speed);
    }

    @Override
    public void stop() {
        mob.setFleeing(false);
        mob.getNavigation().stop();
        threat = null;
        destination = null;
    }
}
