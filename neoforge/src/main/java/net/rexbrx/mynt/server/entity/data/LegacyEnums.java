package net.rexbrx.mynt.server.entity.data;


public final class LegacyEnums {
    private LegacyEnums() {}

    public static <E extends Enum<E>> E map(Class<E> target, Enum<?> legacy, E fallback) {
        if (legacy == null) return fallback;
        String name = switch (legacy.name()) {
            case "NULL" -> "NONE";
            case "AGRESSIVE" -> "AGGRESSIVE";
            default -> legacy.name();
        };
        try {
            return Enum.valueOf(target, name);
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    /** Lib -> legado (inverso). */
    public static <E extends Enum<E>> E unmap(Class<E> legacyType, Enum<?> value, E fallback) {
        if (value == null) return fallback;
        String name = switch (value.name()) {
            case "NONE" -> "NULL";
            case "AGGRESSIVE" -> "AGRESSIVE";
            default -> value.name();
        };
        try {
            return Enum.valueOf(legacyType, name);
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
