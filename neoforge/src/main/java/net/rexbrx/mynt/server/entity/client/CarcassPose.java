package net.rexbrx.mynt.server.entity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.rexbrx.mynt.server.entity.core.AnimalBase;

/** Somente CLIENT. Tomba o modelo de uma carcaca (mesma curva do vanilla: 90 graus em Z). */
public final class CarcassPose {
    private CarcassPose() {}

    /** Chame no applyRotations do seu renderer, DEPOIS de super.applyRotations(...). */
    public static void apply(PoseStack poseStack, AnimalBase animal, float partialTick) {
        if (!animal.isCarcass()) return;
        poseStack.mulPose(Axis.ZP.rotationDegrees(animal.getCarcassFallProgress(partialTick) * 90.0F));
    }
}
