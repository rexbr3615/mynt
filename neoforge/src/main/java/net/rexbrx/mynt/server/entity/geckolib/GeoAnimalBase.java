package net.rexbrx.mynt.server.entity.geckolib;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.rexbrx.mynt.server.entity.core.AnimalBase;
import net.rexbrx.mynt.server.entity.core.AnimalSpec.Mobility;
import net.rexbrx.mynt.geckolib.animatable.GeoEntity;
import net.rexbrx.mynt.geckolib.animatable.instance.AnimatableInstanceCache;
import net.rexbrx.mynt.geckolib.animation.*;
import net.rexbrx.mynt.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;

/**
 * {@link AnimalBase} + GeckoLib (oficial). Controladores (ordem = prioridade; os ultimos sobrescrevem os primeiros):
 * <ol>
 *   <li>{@code locomotion}: idle / walk / run (fugindo) / swim / swim_hover / fly / fly_hover;</li>
 *   <li>{@code posture}: carcass &gt; sleep &gt; sit &gt; eat, cada uma com {@code _in} e {@code _out} opcionais
 *       (a saida termina antes da proxima postura/locomocao comecar);</li>
 *   <li>{@code idle_extra}: sorteia um dos idle additives (aleatory, scratch, sniff) enquanto esta parado;</li>
 *   <li>{@code action}: attack (automatico em doHurtTarget) e roar ({@link #triggerRoar()}).</li>
 * </ol>
 * Estados vem de AnimalBase: {@code isAnimalAsleep/isAnimalSitting/isEating/isCarcass/isFleeing}.
 * Sobrescreva {@link #animations()} para trocar nomes e {@link #registerControllers} (chamando super) para somar.
 *
 * <p>IMPORTANTE: so carregue esta classe se o GeckoLib estiver presente.
 */
public abstract class GeoAnimalBase extends AnimalBase implements GeoEntity {
    public static final String LOCOMOTION = "locomotion";
    public static final String POSTURE = "posture";
    public static final String IDLE_EXTRA = "idle_extra";
    public static final String ACTION = "action";
    public static final String ATTACK_TRIGGER = "attack";
    public static final String ROAR_TRIGGER = "roar";

    private enum PosePhase { NONE, SLEEP, SIT, EAT, CARCASS }

    private static final Map<String, RawAnimation> LOOPS = new ConcurrentHashMap<>();
    /** Ticks ignorados ao checar "animacao terminou" logo apos iniciar uma (o controlador ainda nao processou). */
    private static final int FINISH_GRACE_TICKS = 2;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private GeoAnimalAnimations animationSet;

    // estado de animacao (cliente)
    private PosePhase shownPose = PosePhase.NONE;
    private boolean transitioning;
    private int transitionStartTick;
    @Nullable private String additivePlaying;
    private int additiveStartTick;
    private int additiveRollTick = -1;

    protected GeoAnimalBase(EntityType<? extends AnimalBase> type, Level level) {
        super(type, level);
    }

    /**
     * Nomes de animacao. Padrao: {@code GeoAnimalAnimations.basic("animation.<id do tipo>")}.
     * Chamado uma vez por entidade (cache).
     */
    protected GeoAnimalAnimations animations() {
        return GeoAnimalAnimations.basic("animation." + BuiltInRegistries.ENTITY_TYPE.getKey(getType()).getPath());
    }

    private GeoAnimalAnimations anims() {
        if (animationSet == null) animationSet = animations();
        return animationSet;
    }

    /** Ticks de mistura (transitionTick) entre animacoes nos controladores locomotion/posture/idle_extra. Padrao 11. */
    protected int transitionTicks() { return 11; }

    /**
     * Transicao (ticks) ao ENTRAR numa animacao: cada animacao tem a sua, padrao 11. Aplicada com
     * {@code AnimationController#transitionLength(int)} no momento da troca (o GeckoLib nao tem transicao por animacao,
     * so por controlador); o valor de construcao dos controladores ({@link #transitionTicks()}) continua o mesmo.
     * Sobrescreva para mudar por nome (ex.: {@code name.endsWith(".attack") ? 2 : 11}).
     */
    protected int animationTransitionLength(String animationName) { return 11; }

    private PlayState play(AnimationState<GeoAnimalBase> state, String animationName, RawAnimation raw) {
        state.getController().transitionLength(animationTransitionLength(animationName));
        return state.setAndContinue(raw);
    }

    /** Mistura do controlador de acoes (attack/roar). Padrao 0: o golpe nao pode ser "diluido". */
    protected int actionTransitionTicks() { return 0; }

    /** Media de ticks entre idle additives (1 em N chance por tick parado). */
    protected int idleAdditiveOdds() { return 300; }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        int blend = transitionTicks();
        controllers.add(new AnimationController<GeoAnimalBase>(this, LOCOMOTION, blend, this::locomotion));
        controllers.add(new AnimationController<GeoAnimalBase>(this, POSTURE, blend, this::posture));
        controllers.add(new AnimationController<GeoAnimalBase>(this, IDLE_EXTRA, blend, this::idleExtra));

        AnimationController<GeoAnimalBase> action =
                new AnimationController<GeoAnimalBase>(this, ACTION, actionTransitionTicks(), state -> PlayState.STOP);
        GeoAnimalAnimations a = anims();
        if (GeoAnimalAnimations.has(a.attack())) {
            action.triggerableAnim(ATTACK_TRIGGER, RawAnimation.begin().then(a.attack(), Animation.LoopType.PLAY_ONCE));
        }
        if (GeoAnimalAnimations.has(a.roar())) {
            action.triggerableAnim(ROAR_TRIGGER, RawAnimation.begin().then(a.roar(), Animation.LoopType.PLAY_ONCE));
        }
        controllers.add(action);
    }

    // ------------------------------------------------------------------ locomocao

    protected PlayState locomotion(AnimationState<GeoAnimalBase> state) {
        GeoAnimalAnimations a = anims();
        boolean moving = isMovingVisually();      // nao o state.isMoving(): filhotes lentos nao o alcancam
        boolean airborne = getSpec().mobility() == Mobility.FLYING && !onGround();

        String name;
        if (airborne) {
            name = moving ? GeoAnimalAnimations.first(a.fly(), a.walk())
                    : GeoAnimalAnimations.first(a.flyHover(), a.fly());
        } else if (isInWaterOrBubble()) {
            name = moving ? GeoAnimalAnimations.first(a.swim(), a.walk())
                    : GeoAnimalAnimations.first(a.swimHover(), a.swim());
        } else if (moving) {
            name = isFleeing() ? GeoAnimalAnimations.first(a.run(), a.walk()) : a.walk();
        } else {
            name = null;
        }
        String chosen = GeoAnimalAnimations.has(name) ? name : a.idle();
        return play(state, chosen, loop(chosen));
    }

    // ------------------------------------------------------------------ posturas

    private PosePhase wantedPose() {
        if (isCarcass()) return PosePhase.CARCASS;
        if (isAnimalAsleep()) return PosePhase.SLEEP;
        if (isAnimalSitting()) return PosePhase.SIT;
        if (isEating()) return PosePhase.EAT;
        return PosePhase.NONE;
    }

    @Nullable
    private String loopOf(PosePhase p) {
        GeoAnimalAnimations a = anims();
        return switch (p) {
            case SLEEP -> a.sleep();
            case SIT -> a.sit();
            case EAT -> a.eat();
            case CARCASS -> a.carcass();
            default -> null;
        };
    }

    @Nullable
    private String inOf(PosePhase p) {
        GeoAnimalAnimations a = anims();
        return switch (p) {
            case SLEEP -> a.sleepIn();
            case SIT -> a.sitIn();
            case EAT -> a.eatIn();
            default -> null;
        };
    }

    @Nullable
    private String outOf(PosePhase p) {
        GeoAnimalAnimations a = anims();
        return switch (p) {
            case SLEEP -> a.sleepOut();
            case SIT -> a.sitOut();
            case EAT -> a.eatOut();
            default -> null;
        };
    }

    protected PlayState posture(AnimationState<GeoAnimalBase> state) {
        AnimationController<GeoAnimalBase> controller = state.getController();

        if (transitioning) {      // tocando uma animacao _out: espera terminar
            if (tickCount - transitionStartTick > FINISH_GRACE_TICKS && controller.hasAnimationFinished()) {
                transitioning = false;
            } else {
                return PlayState.CONTINUE;
            }
        }

        PosePhase want = wantedPose();
        if (want == shownPose) {
            String loop = loopOf(want);
            if (want == PosePhase.NONE || !GeoAnimalAnimations.has(loop)) return PlayState.STOP;
            return play(state, loop, loop(loop));
        }

        String out = outOf(shownPose);                 // saindo da postura atual
        if (shownPose != PosePhase.NONE && GeoAnimalAnimations.has(out)) {
            shownPose = PosePhase.NONE;
            transitioning = true;
            transitionStartTick = tickCount;
            return play(state, out, RawAnimation.begin().then(out, Animation.LoopType.PLAY_ONCE));
        }

        shownPose = want;                              // entrando na nova postura
        String loop = loopOf(want);
        if (want == PosePhase.NONE || !GeoAnimalAnimations.has(loop)) return PlayState.STOP;
        String in = inOf(want);
        if (GeoAnimalAnimations.has(in)) {
            return play(state, in, RawAnimation.begin().then(in, Animation.LoopType.PLAY_ONCE).thenLoop(loop));
        }
        return play(state, loop, loop(loop));
    }

    // ------------------------------------------------------------------ idle additives

    protected PlayState idleExtra(AnimationState<GeoAnimalBase> state) {
        List<String> extras = anims().idleAdditives();
        if (extras.isEmpty()) return PlayState.STOP;

        boolean calm = !isMovingVisually() && shownPose == PosePhase.NONE && !transitioning && !isFleeing()
                && onGround() && !isInWaterOrBubble() && !isCarcass();

        if (additivePlaying != null) {
            boolean done = tickCount - additiveStartTick > FINISH_GRACE_TICKS
                    && state.getController().hasAnimationFinished();
            if (!calm || done) {
                additivePlaying = null;
                return PlayState.STOP;
            }
            return PlayState.CONTINUE;
        }
        if (!calm || tickCount == additiveRollTick) return PlayState.STOP;

        additiveRollTick = tickCount;                  // 1 sorteio por tick (o predicate roda por frame)
        if (getRandom().nextInt(Math.max(1, idleAdditiveOdds())) != 0) return PlayState.STOP;

        String pick = extras.get(getRandom().nextInt(extras.size()));
        additivePlaying = pick;
        additiveStartTick = tickCount;
        return play(state, pick, RawAnimation.begin().then(pick, Animation.LoopType.PLAY_ONCE));
    }

    // ------------------------------------------------------------------ acoes

    /** Dispara a animacao de ataque (server-side; sincroniza com os clientes). */
    public void triggerAttack() {
        if (!level().isClientSide) triggerAnim(ACTION, ATTACK_TRIGGER);
    }

    /** Dispara a animacao de rugido (server-side). Use a vontade: ao avistar um alvo, ao ser ferido... */
    public void triggerRoar() {
        if (!level().isClientSide) triggerAnim(ACTION, ROAR_TRIGGER);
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
