package net.rexbrx.mynt.server.entity.data;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Unidade de peso so para EXIBICAO ("450 kg", "992 lb"). Nao afeta nada no jogo. */
public enum WeightUnit {
    GRAMS("g", 0.001D),
    KILOGRAMS("kg", 1.0D),
    TONS("t", 1000.0D),
    OUNCES("oz", 0.028349523125D),
    POUNDS("lb", 0.45359237D),
    SHORT_TONS("sh tn", 907.18474D);

    private final String symbol;
    private final double kilograms;

    WeightUnit(String symbol, double kilograms) {
        this.symbol = symbol;
        this.kilograms = kilograms;
    }

    public String symbol() { return symbol; }

    public double toKilograms(double value) { return value * kilograms; }

    public double fromKilograms(double kg) { return kg / kilograms; }

    public double convert(double value, WeightUnit to) { return to.fromKilograms(toKilograms(value)); }

    /** "numero" + " " + simbolo. Casas conforme a grandeza: &gt;=100 inteiro, &gt;=10 uma casa, senao duas. */
    public String format(double value) {
        int scale = Math.abs(value) >= 100.0D ? 0 : Math.abs(value) >= 10.0D ? 1 : 2;
        String number = BigDecimal.valueOf(value).setScale(scale, RoundingMode.HALF_UP)
                .stripTrailingZeros().toPlainString();
        return number + " " + symbol;
    }
}
