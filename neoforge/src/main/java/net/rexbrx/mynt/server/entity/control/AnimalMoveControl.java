package net.rexbrx.mynt.server.entity.control;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.rexbrx.mynt.server.entity.core.AnimalBase;

/** MoveControl que limita o giro (yaw) por tick a {@link AnimalBase#getMaxYaw()} (ex-PreludeCustomMoveControl). */
public class AnimalMoveControl extends MoveControl {
    private final AnimalBase animal;

    public AnimalMoveControl(AnimalBase animal) {
        super(animal);
        this.animal = animal;
    }

    @Override
    public void tick() {
        if (!animal.customRotationEnabled()) {
            super.tick();
            return;
        }
        float before = animal.getYRot();
        super.tick();
        float max = animal.getMaxYaw();
        float delta = Mth.wrapDegrees(animal.getYRot() - before);
        if (Math.abs(delta) > max) {
            animal.setYRot(Mth.wrapDegrees(before + Math.signum(delta) * max));
        }
    }
}
