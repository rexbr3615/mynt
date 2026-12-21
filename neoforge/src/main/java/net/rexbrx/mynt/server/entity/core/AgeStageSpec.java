package net.rexbrx.mynt.server.entity.core;

import java.util.EnumSet;
import java.util.Set;

/**
 * Configuracao das fases de vida.
 *
 * @param textureStages fases que possuem textura PROPRIA. Padrao: so ADULT. Fases fora do conjunto
 *                      usam a textura adulta. (ADULT e sempre o fallback.)
 * @param juvenileAt    progresso de crescimento (0..1) em que HATCHLING vira JUVENILE
 * @param subadultAt    idem JUVENILE -> SUBADULT
 * @param adultAt       idem SUBADULT -> ADULT
 * @param elderAfterTicks ticks vivido como adulto COMPLETO ate virar ELDER (0 = nunca)
 *
 * Padroes (iguais ao CalcAge do Prelude): 0.30 / 0.67 / 0.80.
 */
public record AgeStageSpec(Set<AgeStage> textureStages, float juvenileAt, float subadultAt, float adultAt,
                           int elderAfterTicks) {

    public AgeStageSpec {
        EnumSet<AgeStage> set = EnumSet.of(AgeStage.ADULT);
        set.addAll(textureStages);
        textureStages = Set.copyOf(set);
    }

    public static AgeStageSpec defaults() {
        return new AgeStageSpec(EnumSet.of(AgeStage.ADULT), 0.30F, 0.67F, 0.80F, 0);
    }

    public boolean hasOwnTexture(AgeStage stage) {
        return stage == AgeStage.ADULT || textureStages.contains(stage);
    }

    public AgeStageSpec withTextures(AgeStage... stages) {
        EnumSet<AgeStage> set = EnumSet.of(AgeStage.ADULT);
        set.addAll(java.util.Arrays.asList(stages));
        return new AgeStageSpec(set, juvenileAt, subadultAt, adultAt, elderAfterTicks);
    }

    public AgeStageSpec withThresholds(float juvenileAt, float subadultAt, float adultAt) {
        return new AgeStageSpec(textureStages, juvenileAt, subadultAt, adultAt, elderAfterTicks);
    }

    public AgeStageSpec withElderAfter(int ticks) {
        return new AgeStageSpec(textureStages, juvenileAt, subadultAt, adultAt, ticks);
    }
}
