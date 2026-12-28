package net.rexbrx.mynt.server.entity.core;

/**
 * Piscada procedural do osso de olho (so no render GeckoLib). Se o modelo nao tiver o osso, e ignorado.
 *
 * @param enabled         liga/desliga
 * @param bone            nome do osso (padrao "eye"); a piscada escala o osso em Y, em torno do pivot
 * @param intervalSeconds tempo entre o inicio de uma piscada e a proxima (minimo 1 s); cada animal e dessincronizado
 */
public record BlinkSpec(boolean enabled, String bone, float intervalSeconds) {
    public static BlinkSpec defaults() { return new BlinkSpec(true, "eye", 6.0F); }
    public static BlinkSpec disabled() { return new BlinkSpec(false, "eye", 6.0F); }
}
