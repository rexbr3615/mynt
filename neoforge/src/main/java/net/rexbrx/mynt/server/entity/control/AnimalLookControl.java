package net.rexbrx.mynt.server.entity.control;

import net.minecraft.world.entity.ai.control.LookControl;
import net.rexbrx.mynt.server.entity.core.AnimalBase;

/** LookControl que nao zera a inclinacao (xRot) e volta a cabeca para o corpo (ex-PreludeCustomLookControl). */
public class AnimalLookControl extends LookControl {
    private final AnimalBase animal;

    public AnimalLookControl(AnimalBase animal) {
        super(animal);
        this.animal = animal;
    }

    @Override
    protected boolean resetXRotOnTick() {
        return !animal.customRotationEnabled() && super.resetXRotOnTick();
    }

    @Override
    public void tick() {
        if (!animal.customRotationEnabled()) {
            super.tick();
            return;
        }
        if (this.lookAtCooldown > 0) {
            this.lookAtCooldown--;
            getYRotD().ifPresent(yRot -> animal.yHeadRot = rotateTowards(animal.yHeadRot, yRot, this.yMaxRotSpeed));
            getXRotD().ifPresent(xRot -> animal.setXRot(rotateTowards(animal.getXRot(), xRot, this.xMaxRotAngle)));
        } else {
            animal.yHeadRot = rotateTowards(animal.yHeadRot, animal.yBodyRot, 10.0F);
        }
        clampHeadRotationToBody();
    }
}
