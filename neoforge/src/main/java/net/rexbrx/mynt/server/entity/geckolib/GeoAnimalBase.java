package net.rexbrx.mynt.server.entity.geckolib;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.rexbrx.mynt.server.entity.core.AnimalBase;
import net.rexbrx.mynt.server.entity.core.AnimalSpec;
import net.rexbrx.mynt.geckolib.animatable.GeoEntity;
import net.rexbrx.mynt.geckolib.animatable.instance.AnimatableInstanceCache;
import net.rexbrx.mynt.geckolib.animation.*;
import net.rexbrx.mynt.geckolib.util.GeckoLibUtil;

/**
 * {@link AnimalBase} + GeckoLib. Registra dois controladores prontos:
 * <ul>
 *   <li>{@code locomotion}: dormir > nadar > voar > correr (fugindo) > andar > idle;</li>
 *   <li>{@code action}: animacao "attack" disparada em {@code doHurtTarget} (ou {@link #triggerAttack()}).</li>
 * </ul>
 * Sobrescreva {@link #animations()} para trocar nomes e {@link #registerControllers} (chamando super)
 * para adicionar controladores.
 *
 * <p>IMPORTANTE: so carregue esta classe se o GeckoLib estiver presente.
 */
public abstract class GeoAnimalBase extends AnimalBase implements GeoEntity {
    public static final String LOCOMOTION = "locomotion";
    public static final String ACTION = "action";
    public static final String ATTACK_TRIGGER = "attack";

    private static final Map<String, RawAnimation> LOOPS = new ConcurrentHashMap<>();

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    protected GeoAnimalBase(EntityType<? extends AnimalBase> type, Level level) {
        super(type, level);
    }

    /** Nomes de animacao. Deve ser barato e estavel (chamado todo tick de render). */
    protected GeoAnimalAnimations animations() {
        return GeoAnimalAnimations.DEFAULT;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<GeoAnimalBase>(this, LOCOMOTION, 4, this::locomotion));

        AnimationController<GeoAnimalBase> action =
                new AnimationController<GeoAnimalBase>(this, ACTION, 0, state -> PlayState.STOP);
        String attack = animations().attack();
        if (GeoAnimalAnimations.has(attack)) {
            action.triggerableAnim(ATTACK_TRIGGER, RawAnimation.begin().then(attack, Animation.LoopType.PLAY_ONCE));
        }
        controllers.add(action);
    }

    protected PlayState locomotion(AnimationState<GeoAnimalBase> state) {
        GeoAnimalAnimations a = animations();

        if (isCarcass()) {
            return GeoAnimalAnimations.has(a.carcass())
                    ? state.setAndContinue(loop(a.carcass()))
                    : PlayState.STOP;
        }

        if (isAnimalAsleep() && GeoAnimalAnimations.has(a.sleep())) {
            return state.setAndContinue(loop(a.sleep()));
        }

        boolean flying = getSpec().mobility() == AnimalSpec.Mobility.FLYING && !onGround();
        if (flying && GeoAnimalAnimations.has(a.fly())) {
            return state.setAndContinue(loop(a.fly()));
        }

        if (state.isMoving()) {
            if (isInWaterOrBubble() && GeoAnimalAnimations.has(a.swim())) {
                return state.setAndContinue(loop(a.swim()));
            }
            if (isFleeing() && GeoAnimalAnimations.has(a.run())) {
                return state.setAndContinue(loop(a.run()));
            }
            if (GeoAnimalAnimations.has(a.walk())) {
                return state.setAndContinue(loop(a.walk()));
            }
        }
        return state.setAndContinue(loop(a.idle()));
    }

    /** Dispara a animacao de ataque (server-side; sincroniza com os clientes). */
    public void triggerAttack() {
        if (!level().isClientSide) triggerAnim(ACTION, ATTACK_TRIGGER);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) triggerAttack();
        return hit;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    private static RawAnimation loop(String name) {
        return LOOPS.computeIfAbsent(name, n -> RawAnimation.begin().thenLoop(n));
    }
}
