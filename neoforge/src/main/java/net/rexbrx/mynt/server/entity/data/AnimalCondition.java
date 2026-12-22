package net.rexbrx.mynt.server.entity.data;

/**
 * Condicoes do animal (sincronizadas com o client como bitmask).
 * Automaticas (a lib mantem): HUNGRY, MALNOURISHED, STARVING, LOW_HEALTH, READY_TO_MATE, POISONED,
 * WITHER, FREEZING, SUFFOCATING, SLEEPING, FLEEING. As demais sao manuais (setCondition).
 * Nunca ultrapasse 31 valores (bitmask de 32 bits).
 */
public enum AnimalCondition {
    MALNOURISHED, HEALTH, COMATOSE, INFECTED, LOW_HEALTH, HUNGRY, OVERHEATING, POISONED, SEDATED,
    SUFFOCATING, TAMED, WITHER, READY_TO_MATE, THIRSTY, STARVING, DEHYDRATED, FREEZING, SLEEPING, FLEEING,
    // estados de postura/acao (animacoes sit/eat); novos valores SEMPRE no fim (bitmask)
    SITTING, EATING;

    /** Condicoes que nao devem ser salvas (estado de goal, recalculado). */
    public boolean isTransient() {
        return this == SLEEPING || this == FLEEING || this == EATING;
    }
}

