package net.rexbrx.mynt.morehitboxes.api;


import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Static information hitboxes loaded at resource reload.
 *
 * @param name             the name of the hitbox cube
 * @param pos              the local position of the hitbox cube
 * @param width            the x and z width of the hitbox. For a {@code rotatable} hitbox this is the x size
 * @param height           the height of the hitbox
 * @param ref              the name of the GeckoLib bone this should be attached to or "" if none
 * @param isAttackBox      whether the mob can use this hitbox to hit players
 * @param isAnchor         an anchor is a hitbox with 0 width and height
 * @param depth            the z size of the hitbox. Only differs from {@code width} for {@code rotatable} hitboxes
 * @param rotatable        if {@code true} the hitbox is an oriented box that is centered on the pivot of the bone
 *                         referenced by {@code ref} and rotates together with it
 * @param offset           only used by {@code rotatable} hitboxes: shifts the center of the box, expressed in the
 *                         (rotated) space of the bone
 * @param role             a free form tag describing what this part is (see {@link HitboxRoles}) or "" if none
 * @param damageMultiplier the factor applied to all damage dealt to this part. {@code 1} is the default and
 *                         {@code 0} makes the part ignore all damage
 */
@ParametersAreNonnullByDefault
public record HitboxData(String name, Vec3 pos, float width, float height, String ref, boolean isAttackBox,
                         boolean isAnchor, float depth, boolean rotatable, Vec3 offset, String role,
                         float damageMultiplier) {

    /**
     * Creates a plain hitbox without rotation, role or damage multiplier. Kept for source compatibility
     */
    public HitboxData(String name, Vec3 pos, float width, float height, String ref, boolean isAttackBox,
                      boolean isAnchor) {
        this(name, pos, width, height, ref, isAttackBox, isAnchor, width, false, Vec3.ZERO, "", 1.0f);
    }

    @ApiStatus.Internal
    public float getFrustumWidthRadius() {
        if (rotatable) {
            //The box can point in any direction so use the worst case
            return (float) (Math.max(Math.abs(pos.x), Math.abs(pos.z)) + diagonal() / 2);
        }
        return (float) Math.max(Math.abs(pos.x) + width / 2, Math.abs(pos.z) + width / 2);
    }

    @ApiStatus.Internal
    public float getFrustumHeight() {
        if (rotatable) {
            return (float) (pos.y + diagonal());
        }
        return (float) pos.y + height;
    }

    private double diagonal() {
        return Math.sqrt(width * width + height * height + depth * depth);
    }

    @ApiStatus.Internal
    @NotNull
    public static HitboxData readBuf(FriendlyByteBuf buf) {
        return new HitboxData(buf.readUtf(), new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()), buf.readFloat(), buf.readFloat(), buf.readUtf(), buf.readBoolean(), buf.readBoolean(),
                buf.readFloat(), buf.readBoolean(), new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()), buf.readUtf(), buf.readFloat());
    }

    @ApiStatus.Internal
    public static void writeBuf(FriendlyByteBuf buf, HitboxData hitbox) {
        buf.writeUtf(hitbox.name);
        buf.writeDouble(hitbox.pos.x);
        buf.writeDouble(hitbox.pos.y);
        buf.writeDouble(hitbox.pos.z);
        buf.writeFloat(hitbox.width);
        buf.writeFloat(hitbox.height);
        buf.writeUtf(hitbox.ref);
        buf.writeBoolean(hitbox.isAttackBox);
        buf.writeBoolean(hitbox.isAnchor);
        buf.writeFloat(hitbox.depth);
        buf.writeBoolean(hitbox.rotatable);
        buf.writeDouble(hitbox.offset.x);
        buf.writeDouble(hitbox.offset.y);
        buf.writeDouble(hitbox.offset.z);
        buf.writeUtf(hitbox.role);
        buf.writeFloat(hitbox.damageMultiplier);
    }
}
