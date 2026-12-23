package net.rexbrx.mynt.server.entity.data;

/**
 * Como a especie se reproduz.
 * <ul>
 *   <li>{@link #LIVE_BIRTH}: nasce um filhote (comportamento padrao do vanilla / da lib).</li>
 *   <li>{@link #EGG}: poe ovo. A entidade de ovo vem na Etapa 7: por enquanto o cruzamento NAO gera filhote e
 *       chama o gancho {@code AnimalBase#onEggBirth(level, mate)} (vazio por padrao) para voce implementar.</li>
 * </ul>
 */
public enum BirthType {
    LIVE_BIRTH, EGG
}
