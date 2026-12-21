package net.rexbrx.mynt.server.entity.geckolib;

import javax.annotation.Nullable;

/**
 * Nomes das animacoes (dentro do seu .animation.json) usadas pelo controlador padrao.
 * Qualquer nome {@code null}/vazio e ignorado (cai para idle/walk).
 */
public record GeoAnimalAnimations(String idle, @Nullable String walk, @Nullable String run,
                                  @Nullable String swim, @Nullable String fly,
                                  @Nullable String sleep, @Nullable String attack,
                                  @Nullable String carcass) {

    /** Convencao do GeckoLib: misc.idle, move.walk, move.run, move.swim, move.fly, misc.sleep, attack.bite. */
    public static final GeoAnimalAnimations DEFAULT = new GeoAnimalAnimations(
            "misc.idle", "move.walk", "move.run", "move.swim", "move.fly", "misc.sleep", "attack.bite", "misc.carcass");

    /** Convencao do Blockbench: {@code animation.<modelo>.idle}, {@code ...walk}, etc. */
    public static GeoAnimalAnimations prefixed(String prefix) {
        return new GeoAnimalAnimations(prefix + ".idle", prefix + ".walk", prefix + ".run", prefix + ".swim",
                prefix + ".fly", prefix + ".sleep", prefix + ".attack", prefix + ".carcass");
    }

    static boolean has(@Nullable String name) {
        return name != null && !name.isBlank();
    }
}
