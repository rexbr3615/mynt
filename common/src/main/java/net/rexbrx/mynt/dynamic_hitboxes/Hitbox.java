package net.rexbrx.mynt.dynamic_hitboxes;

import net.minecraft.world.phys.Vec3;

/** size/offset em pixels do Blockbench (1 bloco = 16 px). */
public record Hitbox(String id, String bone, HitboxRole role,
                     Vec3 size, Vec3 offset, float inflate, float damageMultiplier) {

    public static Hitbox combat(String id, String bone, double sx, double sy, double sz) {
        return new Hitbox(id, bone, HitboxRole.COMBAT, new Vec3(sx, sy, sz), Vec3.ZERO, 0f, 1f);
    }

    public Hitbox withMultiplier(float m) {
        return new Hitbox(id, bone, role, size, offset, inflate, m);
    }

    public Hitbox withOffset(double x, double y, double z) {
        return new Hitbox(id, bone, role, size, new Vec3(x, y, z), inflate, damageMultiplier);
    }

    /** Meia-extensão em blocos. */
    public Vec3 halfExtents() {
        double i = inflate / 16.0;
        return new Vec3(size.x / 32.0 + i, size.y / 32.0 + i, size.z / 32.0 + i);
    }
}
