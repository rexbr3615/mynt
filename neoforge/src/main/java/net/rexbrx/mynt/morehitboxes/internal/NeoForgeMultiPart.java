package net.rexbrx.mynt.morehitboxes.internal;

import net.rexbrx.mynt.morehitboxes.api.AnimationOverride;
import net.rexbrx.mynt.morehitboxes.api.HitboxData;
import net.rexbrx.mynt.morehitboxes.api.MultiPart;
import net.rexbrx.mynt.morehitboxes.api.MultiPartEntity;
import com.google.auto.service.AutoService;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@ApiStatus.Internal
public class NeoForgeMultiPart<T extends Mob & MultiPartEntity<T>> extends PartEntity<T> implements MultiPart<T> {
    private final EntityDimensions size;
    private final Vec3 offset;
    private final String partName;
    private final String role;
    private final float damageMultiplier;
    private final boolean oriented;
    private final float depth;
    private final Vec3 orientedOffset;
    @Nullable
    private AnimationOverride animationOverride;

    public NeoForgeMultiPart(@NotNull T parent, @NotNull HitboxData hitboxData) {
        super(parent);
        this.size = EntityDimensions.scalable(hitboxData.width(), hitboxData.height());
        this.offset = hitboxData.pos();
        this.partName = hitboxData.name();
        this.role = hitboxData.role();
        this.damageMultiplier = hitboxData.damageMultiplier();
        this.oriented = hitboxData.rotatable();
        this.depth = hitboxData.depth();
        this.orientedOffset = hitboxData.offset();
        this.noPhysics = true;
        this.refreshDimensions();
    }

    @Override
    public @NotNull InteractionResult interact(@NotNull Player player, @NotNull InteractionHand hand) {
        return getParent().interact(player, hand);
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean hurt(@NotNull DamageSource source, float amount) {
        if (isInvulnerableTo(source)) {
            return false;
        }
        if (damageMultiplier <= 0) {
            return false;
        }
        return getParent().partHurt(this, source, amount * damageMultiplier);
    }

    @Override
    public void remove(@NotNull RemovalReason reason) {
        setRemoved(reason);
    }

    @Override
    public boolean is(@NotNull Entity entity) {
        return this == entity || getParent() == entity;
    }

    @Override
    public @NotNull EntityDimensions getDimensions(@NotNull Pose pose) {
        if (animationOverride != null) {
            return size.scale(getParent().getScale()).scale(animationOverride.scaleW(), animationOverride.scaleH());
        }
        return size.scale(getParent().getScale());
    }

    @Override
    public @NotNull Entity getRootVehicle() {
        return getParent().getRootVehicle();
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public @NotNull String getPartName() {
        return partName;
    }

    @Override
    public @NotNull Entity getEntity() {
        return this;
    }

    @Override
    public @NotNull Vec3 getOffset() {
        return offset;
    }

    @Override
    public void setOverride(@NotNull AnimationOverride newOverride) {
        if (oriented) {
            //The oriented box is rebuilt from the override in makeBoundingBox() so no dimension refresh is needed
            animationOverride = newOverride;
            return;
        }
        if (animationOverride != null && (animationOverride.scaleH() != newOverride.scaleH() || animationOverride.scaleW() != newOverride.scaleW())) {
            animationOverride = newOverride;
            refreshDimensions();
        } else {
            animationOverride = newOverride;
        }
    }

    @Override
    public @Nullable AnimationOverride getOverride() {
        return animationOverride;
    }

    @Override
    public String getRole() {
        return role;
    }

    @Override
    public float getDamageMultiplier() {
        return damageMultiplier;
    }

    @Override
    public boolean isOriented() {
        return oriented;
    }

    /**
     * Oriented parts are centered on their position (the bone pivot) instead of having it at the bottom center
     */
    @Override
    public void updatePosition() {
        if (!oriented) {
            MultiPart.super.updatePosition();
            return;
        }
        xo = getX();
        yo = getY();
        zo = getZ();
        xOld = xo;
        yOld = yo;
        zOld = zo;
        T parent = getParent();
        float scale = parent.getScale();
        Vec3 newPos;
        AnimationOverride override = animationOverride;
        if (override != null) {
            Vec3 shift = orientedOffset;
            if (override.rotation() != null) {
                Vector3f v = override.rotation().transform(new Vector3f((float) shift.x, (float) shift.y, (float) shift.z));
                shift = new Vec3(v.x, v.y, v.z);
            } else {
                shift = shift.yRot(-parent.yBodyRot * Mth.DEG_TO_RAD);
            }
            newPos = parent.position().add(override.localPos()).add(shift.scale(scale));
        } else {
            //No animation (yet or at all): the static position is the bottom center so move it up to the center
            Vec3 base = parent.position().add(offset.yRot(-parent.yBodyRot * Mth.DEG_TO_RAD).scale(scale));
            newPos = base.add(0, size.height() * 0.5 * scale, 0);
        }
        setPos(newPos);
    }

    @Override
    protected @NotNull AABB makeBoundingBox() {
        //oriented is still false when the Entity constructor calls this, so none of the other fields are needed yet
        if (!oriented) {
            return super.makeBoundingBox();
        }
        T parent = getParent();
        float scale = parent.getScale();
        AnimationOverride override = animationOverride;
        double scaleW = override != null ? override.scaleW() : 1;
        double scaleH = override != null ? override.scaleH() : 1;
        double hx = size.width() * 0.5 * scale * scaleW;
        double hy = size.height() * 0.5 * scale * scaleH;
        double hz = depth * 0.5 * scale * scaleW;
        Quaternionf rotation;
        if (override != null && override.rotation() != null) {
            rotation = override.rotation();
        } else {
            rotation = new Quaternionf().rotationY(-parent.yBodyRot * Mth.DEG_TO_RAD);
        }
        return new OrientedAABB(position(), rotation, hx, hy, hz);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {

    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag compound) {

    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag compound) {

    }

    @ApiStatus.Internal
    @AutoService(MultiPart.Factory.class)
    public static class NeoForgeMultiPartFactory implements MultiPart.Factory {

        @Override
        public <T extends Mob & MultiPartEntity<T>> MultiPart<T> create(@NotNull T parent, @NotNull HitboxData hitboxData) {
            return new NeoForgeMultiPart<>(parent, hitboxData);
        }
    }
}
