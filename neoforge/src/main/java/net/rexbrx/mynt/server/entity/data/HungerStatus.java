package net.rexbrx.mynt.server.entity.data;

/**
 * Estado de fome DERIVADO da fração de fome (nunca guardado -> sem NPE nem dessincronia).
 * Limiares equivalentes aos antigos 250/175/100 sobre um estomago de 760.
 */
public enum HungerStatus {
    NONE, FULL, HUNGRY, MALNOURISHED, STARVING;

    public static final float FULL_AT = 250F / 760F;
    public static final float HUNGRY_AT = 175F / 760F;
    public static final float MALNOURISHED_AT = 100F / 760F;

    public static HungerStatus of(float fraction) {
        if (fraction >= FULL_AT) return FULL;
        if (fraction >= HUNGRY_AT) return HUNGRY;
        if (fraction >= MALNOURISHED_AT) return MALNOURISHED;
        return STARVING;
    }
}
