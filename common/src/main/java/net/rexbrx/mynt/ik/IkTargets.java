package net.rexbrx.mynt.ik;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.function.BiFunction;

public final class IkTargets {

    /** Pés em terreno irregular. Pula o frame se a entidade não está no chão ou não acha chão no alcance. */
    public static <T extends Entity> IkTarget<T> ground(float maxStepUp, float maxStepDown) {
        return (entity, pt, effector, dest) -> {
            if (!entity.onGround())
                return false;

            Vec3 pos = entity.getPosition(pt);
            float yaw = bodyYaw(entity, pt);

            // espaço de render -> mundo (só X e Z precisam de rotação)
            Vector3f w = new Vector3f(effector.x / 16f, 0, effector.z / 16f)
                    .rotateY((float) Math.toRadians(180f - yaw));

            double fx = pos.x + w.x;
            double fz = pos.z + w.z;
            double footY = pos.y + effector.y / 16.0;

            Vec3 from = new Vec3(fx, footY + maxStepUp, fz);
            Vec3 to = new Vec3(fx, footY - maxStepDown, fz);
            BlockHitResult hit = entity.level().clip(
                    new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));

            if (hit.getType() == HitResult.Type.MISS)
                return false;

            // diferença entre o chão sob o pé e o chão onde a entidade está
            double delta = hit.getLocation().y - pos.y;

            dest.set(effector).add(0, (float) (delta * 16.0), 0);
            return true;
        };
    }

    /** Qualquer posição do mundo (ponto de apoio, degrau...). Retorne null para pular. */
    public static <T extends Entity> IkTarget<T> world(BiFunction<T, Float, Vec3> supplier) {
        return (entity, pt, effector, dest) -> {
            Vec3 p = supplier.apply(entity, pt);

            if (p == null)
                return false;

            Vec3 pos = entity.getPosition(pt);
            float yaw = bodyYaw(entity, pt);
            Vector3f local = new Vector3f((float) (p.x - pos.x), (float) (p.y - pos.y), (float) (p.z - pos.z))
                    .rotateY((float) Math.toRadians(-(180f - yaw)))
                    .mul(16f);

            dest.set(local);
            return true;
        };
    }

    static float bodyYaw(Entity e, float pt) {
        return e instanceof LivingEntity le
                ? Mth.rotLerp(pt, le.yBodyRotO, le.yBodyRot)
                : Mth.rotLerp(pt, e.yRotO, e.getYRot());
    }
}
