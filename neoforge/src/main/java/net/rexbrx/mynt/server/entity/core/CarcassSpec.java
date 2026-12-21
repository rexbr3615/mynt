package net.rexbrx.mynt.server.entity.core;

/**
 * Configuracao da carcaca de uma especie.
 *
 * @param freshTicks     duracao do estagio FRESH
 * @param decayTicks     duracao do estagio DECAYING
 * @param bonesTicks     duracao do estagio BONES (depois some)
 * @param meat           "carne" total (mesma unidade da fome do animal que come)
 * @param healthFraction vida da carcaca como fracao da vida maxima (atacar a carcaca ate 0 a "abate":
 *                       solta o loot normal da entidade)
 */
public record CarcassSpec(int freshTicks, int decayTicks, int bonesTicks, float meat, float healthFraction) {

    public static CarcassSpec defaults() {
        return minutes(5, 5, 10, 200F);
    }

    public static CarcassSpec minutes(int fresh, int decay, int bones, float meat) {
        return new CarcassSpec(fresh * 1200, decay * 1200, bones * 1200, meat, 0.5F);
    }

    public CarcassSpec withHealthFraction(float fraction) {
        return new CarcassSpec(freshTicks, decayTicks, bonesTicks, meat, fraction);
    }
}
