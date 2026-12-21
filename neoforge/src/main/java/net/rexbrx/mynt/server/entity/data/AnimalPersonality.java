package net.rexbrx.mynt.server.entity.data;

/**
 * Personalidade. Efeitos implementados: SHY (sempre foge de jogadores, +25% de percepcao) e
 * AGGRESSIVE (nunca foge). NEUTRAL/TERRITORIAL ficam disponiveis para os seus goals.
 */
public enum AnimalPersonality {
    NONE, SHY, NEUTRAL, AGGRESSIVE, TERRITORIAL;

    public static AnimalPersonality byId(int id) {
        AnimalPersonality[] v = values();
        return v[Math.floorMod(id, v.length)];
    }
}
