package net.rexbrx.mynt.server.entity.debug;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.UUID;

import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * Leitura por reflexao dos campos de instancia (inclusive privados) de uma classe, formatados em texto.
 * Valores desconhecidos (ex.: Level, Entity) NAO sao expandidos: so o nome da classe.
 * Objetos da propria lib (dev.animallib.*) sao expandidos ate {@link #MAX_DEPTH} niveis.
 */
public final class FieldDumper {
    private static final int MAX_DEPTH = 3;
    private static final int MAX_ITEMS = 12;
    private static final int MAX_STRING = 200;

    private FieldDumper() {}

    /** Campos de instancia declarados EXATAMENTE em {@code declaring} (nao nas superclasses). */
    public static List<AnimalDataReader.Line> dump(Object target, Class<?> declaring) {
        List<AnimalDataReader.Line> out = new ArrayList<>();
        for (Field f : declaring.getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers()) || f.isSynthetic() || f.getName().startsWith("this$")) continue;
            String value;
            try {
                f.setAccessible(true);
                value = format(f.get(target), 0);
            } catch (Throwable t) {
                value = "<inacessivel: " + t.getClass().getSimpleName() + ">";
            }
            out.add(new AnimalDataReader.Line(f.getName() + " (" + f.getType().getSimpleName() + ")", value));
        }
        return out;
    }

    public static String format(Object v, int depth) {
        if (v == null) return "null";
        if (v instanceof Float f) return number(Float.toString(f), f.isNaN() || f.isInfinite());
        if (v instanceof Double d) return number(Double.toString(d), d.isNaN() || d.isInfinite());
        if (v instanceof Number || v instanceof Boolean || v instanceof Character || v instanceof Enum<?>
                || v instanceof ResourceLocation || v instanceof UUID || v instanceof Vec3i || v instanceof Vec3) {
            return String.valueOf(v);
        }
        if (v instanceof CharSequence s) return cut("\"" + s + "\"");
        if (v instanceof Holder<?> h) {
            return h.unwrapKey().map(k -> k.location().toString()).orElseGet(() -> "direct:" + h.value().getClass().getSimpleName());
        }
        if (v instanceof ResourceKey<?> k) return k.location().toString();
        if (v instanceof Tag t) return cut(t.toString());
        if (v instanceof Map<?, ?> m) {
            if (depth >= MAX_DEPTH) return "{" + m.size() + " entradas}";
            StringJoiner j = new StringJoiner(", ", "{" + m.size() + ": ", "}");
            int i = 0;
            for (Map.Entry<?, ?> e : m.entrySet()) {
                if (i++ >= MAX_ITEMS) { j.add("..."); break; }
                j.add(format(e.getKey(), depth + 1) + "=" + format(e.getValue(), depth + 1));
            }
            return cut(j.toString());
        }
        if (v instanceof Collection<?> c) {
            if (depth >= MAX_DEPTH) return "[" + c.size() + " itens]";
            StringJoiner j = new StringJoiner(", ", "[" + c.size() + ": ", "]");
            int i = 0;
            for (Object o : c) {
                if (i++ >= MAX_ITEMS) { j.add("..."); break; }
                j.add(format(o, depth + 1));
            }
            return cut(j.toString());
        }
        if (v.getClass().isArray()) {
            int n = Array.getLength(v);
            StringJoiner j = new StringJoiner(", ", "[" + n + ": ", "]");
            for (int i = 0; i < Math.min(n, MAX_ITEMS); i++) j.add(format(Array.get(v, i), depth + 1));
            if (n > MAX_ITEMS) j.add("...");
            return cut(j.toString());
        }
        if (v.getClass().getName().startsWith("dev.animallib.") && depth < MAX_DEPTH) {
            StringJoiner j = new StringJoiner(", ", v.getClass().getSimpleName() + "{", "}");
            for (Field f : v.getClass().getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) || f.isSynthetic()) continue;
                try {
                    f.setAccessible(true);
                    j.add(f.getName() + "=" + format(f.get(v), depth + 1));
                } catch (Throwable t) {
                    j.add(f.getName() + "=<?>");
                }
            }
            return cut(j.toString());
        }
        return "<" + v.getClass().getSimpleName() + ">";
    }

    /** Numero com ate 4 casas, sem zeros sobrando. */
    public static String number(double d) {
        return number(Double.toString(d), Double.isNaN(d) || Double.isInfinite(d));
    }

    private static String number(String raw, boolean special) {
        if (special) return raw;
        try {
            String s = new BigDecimal(raw).setScale(4, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
            return s;
        } catch (NumberFormatException e) {
            return raw;
        }
    }

    private static String cut(String s) {
        return s.length() <= MAX_STRING ? s : s.substring(0, MAX_STRING) + "...";
    }
}
