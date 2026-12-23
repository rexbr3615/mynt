package net.rexbrx.mynt.server.entity.control;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.rexbrx.mynt.server.entity.core.AnimalBase;

/**
 * Rotacao do corpo/cabeca (ex-PreludeRotationControl e PreludeAquaticRotationControl, que eram IDENTICOS:
 * viraram uma classe so). Em movimento o corpo acompanha a direcao com {@code followSpeed}; parado, a cabeca
 * fica estavel por 10 ticks e depois o corpo vai ate ela. Dormindo ou carcaca: nao gira.
 */
public class AnimalBodyRotationControl extends BodyRotationControl {
    private static final int HEAD_STABLE_TICKS = 10;

    private final AnimalBase animal;
    private int headStableTime;

    public AnimalBodyRotationControl(AnimalBase animal) {
        super(animal);
        this.animal = animal;
    }

    @Override
    public void clientTick() {
        if (!animal.customRotationEnabled()) {
            super.clientTick();
            return;
        }
        if (animal.isAnimalAsleep() || animal.isCarcass()) return;

        if (isMoving()) {
            animal.yBodyRot = lerpRotation(animal.yBodyRot, animal.getYRot(), animal.getFollowSpd());
            rotateHeadIfNecessary();
            headStableTime = 0;
        } else {
            headStableTime++;
            if (headStableTime > HEAD_STABLE_TICKS) rotateBodyTowardsHeadSmooth();
        }
    }

    /** Velocidade de giro; filhotes (escala &lt; 1) giram ate 2x mais rapido. */
    protected float getTurnSpeed() {
        float turn = animal.getTurnSpd();
        double scale = animal.getScale();
        if (scale < 1.0D) turn *= (float) Mth.lerp(scale, 2.0D, 1.0D);
        return turn;
    }

    private void rotateHeadIfNecessary() {
        float maxRotation = animal.getMaxHeadYRot();
        animal.yHeadRot = smoothRotate(animal.yHeadRot, animal.yBodyRot, maxRotation, getTurnSpeed());
    }

    private void rotateBodyTowardsHeadSmooth() {
        float progress = Mth.clamp((headStableTime - HEAD_STABLE_TICKS) / 10.0F, 0.0F, 1.0F);
        float maxRotation = animal.getMaxHeadYRot() * (1.0F - progress);
        animal.yBodyRot = smoothRotate(animal.yBodyRot, animal.yHeadRot, maxRotation, getTurnSpeed());
    }

    private boolean isMoving() {
        double dx = animal.getX() - animal.xo;
        double dz = animal.getZ() - animal.zo;
        return dx * dx + dz * dz > 2.5E-7D;
    }

    private static float lerpRotation(float current, float target, float speed) {
        return current + Mth.wrapDegrees(target - current) * speed;
    }

    private static float smoothRotate(float current, float target, float maxRotation, float speed) {
        float diff = Mth.clamp(Mth.wrapDegrees(target - current), -maxRotation, maxRotation);
        return lerpRotation(current, current + diff, speed);
    }
}
