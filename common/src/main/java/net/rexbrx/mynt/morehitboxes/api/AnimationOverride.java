package net.rexbrx.mynt.morehitboxes.api;

import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

/**
 * This record stores the position, scale and rotation that is calculated by the currently running GeckoLib animation.
 * <p>
 * For this to work well, I would recommend adding an empty bone to the model and using its pivot point as the starting
 * position of the hitbox. This position will be the bottom center of the hitbox entity. Hitboxes marked as
 * {@link HitboxData#rotatable()} are the exception: their center is the pivot point of the bone
 * <p>
 * A Blockbench plugin to help with adding and saving hitboxes is available on the GitHub page
 *
 * @param localPos the local position of the GeckoLib bone referenced by {@link HitboxData#ref()}
 * @param scaleW   the x scale of the bone
 * @param scaleH   the y scale of the bone
 * @param rotation the world space orientation of the bone (including the rotation of all parent bones and the mob
 *                 itself) or {@code null} if the hitbox is not {@link HitboxData#rotatable()}
 */
public record AnimationOverride(@NotNull Vec3 localPos, float scaleW, float scaleH, @Nullable Quaternionf rotation) {

    public AnimationOverride(@NotNull Vec3 localPos, float scaleW, float scaleH) {
        this(localPos, scaleW, scaleH, null);
    }
}
