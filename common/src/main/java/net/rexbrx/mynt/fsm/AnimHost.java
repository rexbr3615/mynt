package net.rexbrx.mynt.fsm;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.rexbrx.mynt.geckolib.animatable.GeoAnimatable;
import net.rexbrx.mynt.geckolib.animation.AnimatableManager;
import net.rexbrx.mynt.geckolib.animation.AnimationController;

import java.util.ArrayList;
import java.util.List;

public final class AnimHost<T extends Entity & GeoAnimatable> {
    private final T owner;
    private final EntityDataAccessor<Long> data;
    private final List<AnimLayer<T>> layers;
    private final List<AnimMachine<T>> machines = new ArrayList<>();

    public AnimHost(T owner, EntityDataAccessor<Long> data, List<AnimLayer<T>> layers) {
        this.owner = owner; this.data = data; this.layers = layers;
        for (var l : layers) machines.add(new AnimMachine<>(l));
    }

    public void defineData(SynchedEntityData.Builder b) { b.define(data, 0L); }

    /** chamar no tick() da entidade */
    public void tick() {
        if (owner.level().isClientSide) return;
        long packed = 0;
        for (int i = 0; i < machines.size(); i++)
            packed |= ((long) machines.get(i).tick(owner) & 0xFF) << (8 * i);
        if (owner.getEntityData().get(data) != packed) owner.getEntityData().set(data, packed);
    }

    public void registerControllers(AnimatableManager.ControllerRegistrar c) {
        for (int i = 0; i < layers.size(); i++) {
            final int shift = 8 * i; final var layer = layers.get(i);
            c.add(new AnimationController<>(owner, layer.name, layer.blend, s -> {
                int idx = (int) ((owner.getEntityData().get(data) >> shift) & 0xFF);
                return s.setAndContinue(layer.states.get(idx).anim());
            }));
        }
    }
}
