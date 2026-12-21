package net.rexbrx.mynt.server.entity.core;

public enum CarcassStage {
    /** Vivo (nao e carcaca). */
    NONE,
    /** Recem-morto: comestivel por carnivoros e detritivoros. */
    FRESH,
    /** Em decomposicao: so detritivoros comem. */
    DECAYING,
    /** Ossos: sem carne; ao ser destruido solta ossos. */
    BONES;

    public static CarcassStage byId(int id) {
        CarcassStage[] v = values();
        return v[Math.floorMod(id, v.length)];
    }
}
