package net.rexbrx.mynt.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;
import net.rexbrx.mynt.client.contribuitors.MyntList;
import net.rexbrx.mynt.client.contribuitors.OrbitShip;
import net.rexbrx.mynt.geckolib.renderer.GeoObjectRenderer;

public class OrbitShipLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final float RADIUS = 1.500f;
    private static final float HEIGHT = 0.912f;
    private static final float SPEED = 2.133f; // graus por tick

    private final GeoObjectRenderer<OrbitShip> renderer = new GeoObjectRenderer<>(new OrbitShipModel());

    public OrbitShipLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                       AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {

        if (player.isInvisible() || !MyntList.has(player.getGameProfile().getName())) return;

        poseStack.pushPose();

        // Volta para o espaço normal, com origem nos pés do jogador
        poseStack.translate(0, 1.501, 0);
        poseStack.scale(-1, -1, 1);
        float bodyYaw = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
        poseStack.mulPose(Axis.YP.rotationDegrees(bodyYaw - 180f));

        // Órbita
        double rad = Math.toRadians(ageInTicks * SPEED);
        double x = Math.cos(rad) * RADIUS;
        double z = Math.sin(rad) * RADIUS;
        double y = HEIGHT + Math.sin(ageInTicks * 0.08) * 0.08; // flutuação leve

        poseStack.translate(x, y, z);
        poseStack.scale(1.0f, 1.0f, 1.0f);

        poseStack.translate(-0.5, -0.51, -0.5);

        renderer.render(poseStack, OrbitShip.INSTANCE, buffer, null, null, packedLight, partialTick);

        poseStack.popPose();
    }
}
