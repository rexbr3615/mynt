package net.rexbrx.mynt.server.entity.client;

import net.minecraft.util.Mth;

/**
 * Piscada procedural, convertida do blink.json.
 * Retorna a escala Y do bone "eye" para um dado momento.
 */
public final class BlinkSolver {

    /** Nome do bone que será animado. */
    public static final String BONE_NAME = "eye";

    /** Escala Y do olho "fechado" (quando isDeath = true). */
    public static final float CLOSED_SCALE_Y = 0.2f;

    // Keyframes do blink.json (tempo em segundos -> escala Y)
    private static final float[] TIMES  = {0.0f, 0.375f, 0.4583f, 0.5f, 0.5417f, 0.625f, 1.0f};
    private static final float[] VALUES = {1.0f, 1.0f,   0.1f,    0.0f, 0.1f,    1.0f,   1.0f};
    private static final float CLIP_LENGTH = 1.0f; // animation_length do JSON

    private BlinkSolver() {}

    /**
     * @param timeSeconds     tempo atual em segundos (ex: tickCount / 20)
     * @param seed            valor único por entidade (ex: instanceId), dessincroniza as piscadas
     * @param intervalSeconds tempo total entre o início de uma piscada e a próxima (mínimo 1s)
     */
    public static float getScaleY(double timeSeconds, long seed, float intervalSeconds) {
        float interval = Math.max(intervalSeconds, CLIP_LENGTH);
        float offset = seedToUnit(seed) * interval;
        float local = (float) ((timeSeconds + offset) % interval);

        // Fora do trecho da animação o olho fica aberto
        if (local >= CLIP_LENGTH) return 1.0f;

        for (int i = 1; i < TIMES.length; i++) {
            if (local <= TIMES[i]) {
                float t = (local - TIMES[i - 1]) / (TIMES[i] - TIMES[i - 1]);
                return Mth.lerp(t, VALUES[i - 1], VALUES[i]);
            }
        }
        return 1.0f;
    }

    /** Embaralha a seed e devolve um valor entre 0 (inclusivo) e 1 (exclusivo). */
    private static float seedToUnit(long seed) {
        long h = seed * 0x9E3779B97F4A7C15L;
        h ^= (h >>> 32);
        h *= 0xBF58476D1CE4E5B9L;
        h ^= (h >>> 29);
        return (h & 0xFFFFFFL) / (float) 0x1000000;
    }
}

