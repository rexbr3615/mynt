package net.rexbrx.mynt.server.entity.core;

import net.minecraft.util.Mth;

/**
 * Estado procedural de UM animal (cliente). Portado de ProceduralTurnAnimation (Fossils &amp; Archeology), sem a parte de
 * montaria/voo com jogador. Matematica pura (so {@link Mth}); o modelo aplica o resultado nos ossos.
 * Criado e ticado pela {@code AnimalBase} no cliente quando a spec tem cauda procedural ou inclinacao de corpo.
 *
 * <p>A cauda e uma corrente de segmentos onde cada um se atrasa em relacao ao pai; o segmento 0 segue o corpo.
 * Os ossos reais recebem fatias dessa curva ({@link #getTailYRot}/{@link #getTailXRot}).
 */
public final class ProceduralTurn {
    private static final float PITCH_LAG = 0.45F;
    private static final float PITCH_MAX_SEGMENT_ANGLE = 12.0F;

    private final AnimalBase mob;
    private final ProceduralSpec spec;
    private final LaggingChain tailYRot;
    private final LaggingChain tailXRot;
    private float bodyXRot;
    private float bodyXRotO;
    private boolean initialized;

    public ProceduralTurn(AnimalBase mob, ProceduralSpec spec) {
        this.mob = mob;
        this.spec = spec;
        this.tailYRot = new LaggingChain(spec.segments(), spec.tailLag(), spec.tailMaxSegmentAngle());
        this.tailXRot = new LaggingChain(spec.segments(), PITCH_LAG, PITCH_MAX_SEGMENT_ANGLE);
    }

    /** Chamar uma vez por tick no cliente, depois do super.tick(). */
    public void tick() {
        float target = mob.getProceduralBodyXRot();
        if (!initialized) {
            initialized = true;
            bodyXRot = target;
            bodyXRotO = target;
            tailYRot.reset(mob.yBodyRot);
            tailXRot.reset(bodyXRot);
            return;
        }
        tailYRot.tick(mob.yBodyRot);
        bodyXRotO = bodyXRot;
        bodyXRot = Mth.approach(bodyXRot, target, spec.pitchSpeed());
        tailXRot.tick(bodyXRot);
    }

    /** @return inclinacao do corpo inteiro em graus (positivo = olhando para baixo) */
    public float getBodyXRot(float partialTick) {
        return Mth.lerp(partialTick, bodyXRotO, bodyXRot);
    }

    /** @param position 0 (base) .. 1 (ponta); @return yaw da cauda nesse ponto, relativo ao corpo, em graus */
    public float getTailYRot(float position, float partialTick) {
        return tailYRot.get(position, partialTick) * spec.tailIntensity();
    }

    /** @param position 0 (base) .. 1 (ponta); @return pitch da cauda nesse ponto, relativo ao corpo, em graus */
    public float getTailXRot(float position, float partialTick) {
        return tailXRot.get(position, partialTick) * spec.tailIntensity();
    }

    /** Corrente de segmentos onde cada um se atrasa em relacao ao pai. */
    private static final class LaggingChain {
        private final int segments;
        private final float lagFactor;
        private final float maxSegmentAngle;
        private final float[] worldRot;
        private final float[] offset;
        private final float[] offsetPrev;

        private LaggingChain(int segments, float lagFactor, float maxSegmentAngle) {
            this.segments = segments;
            this.lagFactor = lagFactor;
            this.maxSegmentAngle = maxSegmentAngle;
            this.worldRot = new float[segments];
            this.offset = new float[segments];
            this.offsetPrev = new float[segments];
        }

        private void reset(float bodyRot) {
            for (int i = 0; i < segments; i++) {
                worldRot[i] = bodyRot;
                offset[i] = 0;
                offsetPrev[i] = 0;
            }
        }

        private void tick(float bodyRot) {
            float parentRot = bodyRot;
            for (int i = 0; i < segments; i++) {
                offsetPrev[i] = offset[i];
                float lag = Mth.degreesDifference(worldRot[i], parentRot) * lagFactor;
                float rot = worldRot[i] + lag;
                float relative = Mth.clamp(Mth.degreesDifference(parentRot, rot), -maxSegmentAngle, maxSegmentAngle);
                worldRot[i] = Mth.wrapDegrees(parentRot + relative);
                offset[i] = Mth.degreesDifference(bodyRot, worldRot[i]);
                parentRot = worldRot[i];
            }
        }

        /** position 2.4 esta entre os segmentos 2 e 3: [1] + 0.4 * ([2] - [1]). */
        private float get(float position, float partialTick) {
            float pos = Mth.clamp(position, 0, 1) * segments;
            int index = Mth.floor(pos);
            float start = index == 0 ? 0 : lerpOffset(index - 1, partialTick);
            if (index >= segments) return start;
            return Mth.lerp(pos - index, start, lerpOffset(index, partialTick));
        }

        private float lerpOffset(int index, float partialTick) {
            return Mth.lerp(partialTick, offsetPrev[index], offset[index]);
        }
    }
}
