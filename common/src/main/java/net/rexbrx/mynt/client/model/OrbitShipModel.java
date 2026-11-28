package net.rexbrx.mynt.client.model;

import net.minecraft.resources.ResourceLocation;
import net.rexbrx.mynt.client.contribuitors.OrbitShip;
import net.rexbrx.mynt.geckolib.animation.AnimationState;
import net.rexbrx.mynt.geckolib.model.GeoModel;
import net.rexbrx.mynt.geckolib.util.RenderUtil;

public class OrbitShipModel extends GeoModel<OrbitShip> {
    private static final String MODID = "mynt";

    private static final float BONE_SPEED = 0.033f;

    @Override
    public ResourceLocation getModelResource(OrbitShip a) {
        return ResourceLocation.fromNamespaceAndPath(MODID, "mynt/abs/geometry/iron_star.myntmodel");
    }

    @Override
    public ResourceLocation getTextureResource(OrbitShip a) {
        return ResourceLocation.fromNamespaceAndPath(MODID, "textures/other/iron_star.png");
    }

    @Override
    public ResourceLocation getAnimationResource(OrbitShip a) {
        return ResourceLocation.fromNamespaceAndPath(MODID, "mynt/abs/animations/iron_star.animation.json");
    }

    @Override
    public void setCustomAnimations(OrbitShip animatable, long instanceId, AnimationState<OrbitShip> state) {
        var bone = getAnimationProcessor().getBone("group_gr1");
        if (bone != null) {
            // getCurrentTick() é baseado em tempo real, então a rotação é suave
            float rot = (float) (RenderUtil.getCurrentTick() * BONE_SPEED);
            bone.setRotY(rot*3);   // troque por setRotX / setRotZ conforme o eixo desejado
            bone.setRotX(rot*2);
            bone.setRotZ(rot);
        }
    }

}
