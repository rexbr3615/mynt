package net.rexbrx.mynt.dynamic_hitboxes;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class HitboxQuery {

    public static Optional<HitboxHit> raycast(Entity entity, HitboxSet set,
                                              Vec3 from, Vec3 to, Set<HitboxRole> roles) {
        HitboxPose[] poses = HitboxPoseStore.get(entity, 20);
        if (poses == null) return Optional.empty();   // sem pose = fallback vanilla

        HitboxHit best = null;
        List<Hitbox> list = set.hitboxes();
        for (int i = 0; i < list.size(); i++) {
            Hitbox hb = list.get(i);
            if (poses[i] == null || !roles.contains(hb.role())) continue;
            double t = rayObb(poses[i], hb.halfExtents(), from, to);
            if (t >= 0 && (best == null || t < best.t())) {
                best = new HitboxHit(hb, i, from.lerp(to, t), t);
            }
        }
        return Optional.ofNullable(best);
    }

    /** Retorna t em [0,1] ou -1. */
    private static double rayObb(HitboxPose pose, Vec3 half, Vec3 from, Vec3 to) {
        Quaternionf inv = new Quaternionf(pose.rotation()).conjugate();
        Vec3 c = pose.center();
        Vector3f o = inv.transform(new Vector3f(
                (float) (from.x - c.x), (float) (from.y - c.y), (float) (from.z - c.z)));
        Vector3f d = inv.transform(new Vector3f(
                (float) (to.x - from.x), (float) (to.y - from.y), (float) (to.z - from.z)));

        float[] oo = {o.x, o.y, o.z}, dd = {d.x, d.y, d.z};
        float[] h = {(float) half.x, (float) half.y, (float) half.z};
        float tMin = 0f, tMax = 1f;

        for (int k = 0; k < 3; k++) {
            if (Math.abs(dd[k]) < 1e-8f) {
                if (Math.abs(oo[k]) > h[k]) return -1;
            } else {
                float t1 = (-h[k] - oo[k]) / dd[k];
                float t2 = ( h[k] - oo[k]) / dd[k];
                if (t1 > t2) { float tmp = t1; t1 = t2; t2 = tmp; }
                tMin = Math.max(tMin, t1);
                tMax = Math.min(tMax, t2);
                if (tMin > tMax) return -1;
            }
        }
        return tMin;
    }
}
