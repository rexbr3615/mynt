package net.rexbrx.mynt.mixins.hitbox;

import net.rexbrx.mynt.morehitboxes.api.EntityHitboxData;
import net.rexbrx.mynt.morehitboxes.api.HitboxData;
import net.rexbrx.mynt.morehitboxes.api.MultiPart;
import net.rexbrx.mynt.morehitboxes.api.MultiPartEntity;
import net.rexbrx.mynt.morehitboxes.internal.OrientedAABB;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

/**
 * Used for debugging multiple hitboxes
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {

    @Inject(method = "renderHitbox", at = @At(value = "INVOKE", shift = At.Shift.AFTER, ordinal = 0, target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLineBox(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/world/phys/AABB;FFFF)V"))
    private static void renderMultipartHitbox(PoseStack poseStack, VertexConsumer buffer, Entity entity, float partialTicks, float red, float green, float blue, CallbackInfo ci) {
        if (entity instanceof Mob mob && mob instanceof MultiPartEntity<?> multiPartEntity) {
            double d = -Mth.lerp(partialTicks, entity.xOld, entity.getX());
            double e = -Mth.lerp(partialTicks, entity.yOld, entity.getY());
            double f = -Mth.lerp(partialTicks, entity.zOld, entity.getZ());
            EntityHitboxData<?> hitboxData = multiPartEntity.getEntityHitboxData();
            AABB aABB = entity.getBoundingBoxForCulling().move(-entity.getX(), -entity.getY(), -entity.getZ());
            LevelRenderer.renderLineBox(poseStack, buffer, aABB, 1, 0, 1, 1);
            aABB = hitboxData.getAttackBounds().move(-entity.getX(), -entity.getY(), -entity.getZ());
            LevelRenderer.renderLineBox(poseStack, buffer, aABB, 0, 0, 1, 1);
            for (Map.Entry<HitboxData, Vec3> entry : hitboxData.getAttackBoxData().getActiveBoxes().entrySet()) {
                Vec3 pos = entry.getValue();
                HitboxData hitbox = entry.getKey();
                EntityDimensions size = EntityDimensions.scalable(hitbox.width(), hitbox.height()).scale(mob.getScale());
                AABB aabb = size.makeBoundingBox(pos);
                poseStack.pushPose();
                double g = d + pos.x;
                double h = e + pos.y;
                double i = f + pos.z;
                poseStack.translate(g, h, i);
                if (Minecraft.getInstance().player.getBoundingBox().intersects(aabb)) {
                    LevelRenderer.renderLineBox(poseStack, buffer, aabb.move(-pos.x, -pos.y, -pos.z), 1, 0, 0, 1);
                } else {
                    LevelRenderer.renderLineBox(poseStack, buffer, aabb.move(-pos.x, -pos.y, -pos.z), 0, 0, 1, 1);
                }
                poseStack.popPose();
            }
            for (MultiPart<?> multiPart : hitboxData.getCustomParts()) {
                Entity part = multiPart.getEntity();
                poseStack.pushPose();
                double g = d + Mth.lerp(partialTicks, part.xOld, part.getX());
                double h = e + Mth.lerp(partialTicks, part.yOld, part.getY());
                double i = f + Mth.lerp(partialTicks, part.zOld, part.getZ());
                poseStack.translate(g, h, i);
                if (part.getBoundingBox() instanceof OrientedAABB oriented) {
                    moreHitboxes$renderOrientedBox(poseStack, buffer, oriented);
                } else {
                    LevelRenderer.renderLineBox(poseStack, buffer, part.getBoundingBox().move(-part.getX(), -part.getY(), -part.getZ()), 0, 1, 0, 1);
                }
                poseStack.popPose();
            }
        }
    }

    /**
     * Draws the rotated box in yellow. The pose stack is expected to be translated to the center of the box
     */
    @Unique
    private static void moreHitboxes$renderOrientedBox(PoseStack poseStack, VertexConsumer buffer, OrientedAABB box) {
        PoseStack.Pose pose = poseStack.last();
        for (int axis = 0; axis < 3; axis++) {
            for (int a = -1; a <= 1; a += 2) {
                for (int b = -1; b <= 1; b += 2) {
                    //Every edge runs along one axis. The other two signs pick which of the 4 edges that is
                    int[] from = new int[3];
                    int[] to = new int[3];
                    int[] others = axis == 0 ? new int[]{1, 2} : axis == 1 ? new int[]{0, 2} : new int[]{0, 1};
                    from[axis] = -1;
                    to[axis] = 1;
                    from[others[0]] = a;
                    to[others[0]] = a;
                    from[others[1]] = b;
                    to[others[1]] = b;
                    Vec3 start = box.cornerOffset(from[0], from[1], from[2]);
                    Vec3 end = box.cornerOffset(to[0], to[1], to[2]);
                    Vec3 normal = end.subtract(start).normalize();
                    buffer.addVertex(pose, (float) start.x, (float) start.y, (float) start.z).setColor(1f, 1f, 0f, 1f).setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
                    buffer.addVertex(pose, (float) end.x, (float) end.y, (float) end.z).setColor(1f, 1f, 0f, 1f).setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
                }
            }
        }
    }
}
