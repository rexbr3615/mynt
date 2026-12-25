package net.rexbrx.mynt.server.entity.data;

/**
 * Comportamentos BASICOS, opcionais por especie ({@code AnimalSpec.Builder#behaviors}). Implementacao simples de
 * proposito: servem de ponto de partida; para algo mais fino, sobrescreva {@code registerGoals()} na sua entidade.
 *
 * <ul>
 *   <li>{@link #HUNTER}: caca animais da tag {@code animallib:prey} quando a fome cai abaixo de {@code huntBelow}
 *       (padrao 50%; sem fome ligada, caca sempre). Ataca corpo a corpo.</li>
 *   <li>{@link #PROTECTIVE}: se um filhote da mesma especie por perto for ferido, ataca o agressor.</li>
 *   <li>{@link #TERRITORIAL}: ataca jogadores que entram no territorio (raio em torno da "casa"; padrao 12).</li>
 *   <li>{@link #HERD_ALARM}: foge junto quando um da mesma especie por perto esta fugindo (contagio de panico).</li>
 * </ul>
 * HUNTER, PROTECTIVE e TERRITORIAL tornam o animal um "combatente": ele revida ({@code HurtByTargetGoal}),
 * ataca em corpo a corpo e NAO foge (como a personalidade AGGRESSIVE).
 */
public enum AnimalBehavior {
    HUNTER, PROTECTIVE, TERRITORIAL, HERD_ALARM;

    public boolean isCombat() {
        return this == HUNTER || this == PROTECTIVE || this == TERRITORIAL;
    }
}
