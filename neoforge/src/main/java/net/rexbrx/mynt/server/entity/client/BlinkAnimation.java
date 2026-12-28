package net.rexbrx.mynt.server.entity.client;

import net.minecraft.util.Mth;

/**
 * Piscada procedural (convertida do blink.json): escala Y do osso do olho num dado momento.
 * Matematica pura. Fechado (dormindo/carcaca): {@link #CLOSED_SCALE_Y}.
 */
public final class BlinkAnimation {
    /** Escala Y do olho "fechado". */
    public static final float CLOSED_SCALE_Y = 0.2F;

    private static final float[] TIMES  = {0.0F, 0.375F, 0.4583F, 0.5F, 0.5417F, 0.625F, 1.0F};
    private static final float[] VALUES = {1.0F, 1.0F,   0.1F,    0.0F, 0.1F,    1.0F,   1.0F};
    private static final float CLIP_LENGTH = 1.0F;

    private BlinkAnimation() {}

    /**
     * @param timeSeconds     tempo em segundos (ex.: (tickCount + partialTick) / 20)
     * @param seed            valor unico por entidade (dessincroniza as piscadas)
     * @param intervalSeconds tempo entre piscadas (minimo 1 s)
     */
    public static float getScaleY(double timeSeconds, long seed, float intervalSeconds) {
        float interval = Math.max(intervalSeconds, CLIP_LENGTH);
        float offset = seedToUnit(seed) * interval;
        float local = (float) ((timeSeconds + offset) % interval);
        if (local >= CLIP_LENGTH) return 1.0F;
        for (int i = 1; i < TIMES.length; i++) {
            if (local <= TIMES[i]) {
                float t = (local - TIMES[i - 1]) / (TIMES[i] - TIMES[i - 1]);
                return Mth.lerp(t, VALUES[i - 1], VALUES[i]);
            }
        }
        return 1.0F;
    }

    private static float seedToUnit(long seed) {
        long h = seed * 0x9E3779B97F4A7C15L;
        h ^= (h >>> 32);
        h *= 0xBF58476D1CE4E5B9L;
        h ^= (h >>> 29);
        return (h & 0xFFFFFFL) / (float) 0x1000000;
    }
}
