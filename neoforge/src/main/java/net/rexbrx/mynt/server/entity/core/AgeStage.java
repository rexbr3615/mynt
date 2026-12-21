package net.rexbrx.mynt.server.entity.core;

import java.util.Locale;

/** Fases de vida. O nome do arquivo de textura usa {@link #fileName()} ("adult", "elder"...). */
public enum AgeStage {
    HATCHLING("Hatchling"), JUVENILE("Juvenile"), SUBADULT("Sub Adult"), ADULT("Adult"), ELDER("Elder");

    private final String display;

    AgeStage(String display) { this.display = display; }

    public String fileName()    { return name().toLowerCase(Locale.ROOT); }
    public String displayName() { return display; }

    public static AgeStage byId(int id) {
        AgeStage[] v = values();
        return v[Math.floorMod(id, v.length)];
    }
}
