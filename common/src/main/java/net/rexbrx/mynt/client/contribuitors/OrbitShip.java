package net.rexbrx.mynt.client.contribuitors;

import net.rexbrx.mynt.geckolib.animatable.GeoAnimatable;
import net.rexbrx.mynt.geckolib.animatable.instance.AnimatableInstanceCache;
import net.rexbrx.mynt.geckolib.animation.*;
import net.rexbrx.mynt.geckolib.util.GeckoLibUtil;
import net.rexbrx.mynt.geckolib.util.RenderUtil;

public class OrbitShip implements GeoAnimatable {
    public static final OrbitShip INSTANCE = new OrbitShip();
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // opcional: remova se não tiver animação
        controllers.add(new AnimationController<>(this, "idle", 0,
                state -> state.setAndContinue(RawAnimation.begin().thenLoop("idle"))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public double getTick(Object object) {
        return RenderUtil.getCurrentTick();
    }
}
