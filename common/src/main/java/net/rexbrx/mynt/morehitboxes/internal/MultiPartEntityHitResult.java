package net.rexbrx.mynt.morehitboxes.internal;

import net.rexbrx.mynt.morehitboxes.api.MultiPart;
import net.rexbrx.mynt.morehitboxes.api.MultiPartEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.EntityHitResult;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Mixin interface injected into {@link EntityHitResult}. Any call to
 * {@link net.minecraft.world.entity.projectile.ProjectileUtil#getEntityHitResult} will most likely return an instance of this
 * where {@link EntityHitResult#getEntity()} will be the actual mob
 */
@ApiStatus.NonExtendable
public interface MultiPartEntityHitResult<T extends Mob & MultiPartEntity<T>> {

    void moreHitboxes$setMultiPart(@NotNull MultiPart<T> part);

    /**
     * Returns the {@link MultiPart} that was originally the entity of the hit result
     *
     * @return the {@link MultiPart} targeted
     */
    @Nullable
    @Contract(pure = true)
    MultiPart<T> moreHitboxes$getMultiPart();
}
