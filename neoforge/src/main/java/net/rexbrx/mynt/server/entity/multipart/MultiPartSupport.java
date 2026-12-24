package net.rexbrx.mynt.server.entity.multipart;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.entity.Entity;
import net.rexbrx.mynt.morehitboxes.api.EntityHitboxData;
import net.rexbrx.mynt.morehitboxes.api.MultiPart;
import net.rexbrx.mynt.morehitboxes.api.MultiPartEntity;

/**
 * Ponte SEGURA com o More Hitboxes (DarkPred): so toca na API se o mod estiver carregado, entao a
 * AnimalBase (que chama isto) continua funcionando sem ele.
 *
 * <p>As classes da API so aparecem dentro de {@link Impl}, que so e carregada quando {@link #PRESENT}.
 */
public final class MultiPartSupport {
    /** True se o More Hitboxes (API original, com.github.darkpred.morehitboxes) esta no classpath. */
    public static final boolean PRESENT = detect();

    private MultiPartSupport() {}

    private static boolean detect() {
        try {
            Class.forName("net.rexbrx.mynt.morehitboxes.api.MultiPartEntity", false,
                    MultiPartSupport.class.getClassLoader());
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * Recalcula as dimensoes de TODAS as partes de uma entidade multipart (equivale a
     * {@code for (MultiPart<?> part : getEntityHitboxData().getCustomParts()) part.getEntity().refreshDimensions();}).
     * Seguro para entidades que nao sao multipart e para quando o {@code hitboxData} ainda e null (dentro do super()).
     */
    public static void refreshParts(Entity entity) {
        if (PRESENT) Impl.refresh(entity);
    }

    /** Linhas descrevendo as partes (para o Analyzer); vazio se nao for multipart. */
    public static List<String> describe(Entity entity) {
        return PRESENT ? Impl.describe(entity) : List.of();
    }

    private static final class Impl {
        static void refresh(Entity entity) {
            if (!(entity instanceof MultiPartEntity<?> multi)) return;
            EntityHitboxData<?> data = multi.getEntityHitboxData();
            if (data == null) return;
            for (MultiPart<?> part : data.getCustomParts()) {
                part.getEntity().refreshDimensions();
            }
        }

        static List<String> describe(Entity entity) {
            List<String> out = new ArrayList<>();
            if (!(entity instanceof MultiPartEntity<?> multi)) return out;
            EntityHitboxData<?> data = multi.getEntityHitboxData();
            if (data == null) {
                out.add("hitboxData = null (ainda nao criado)");
                return out;
            }
            int i = 0;
            for (MultiPart<?> part : data.getCustomParts()) {
                Entity pe = part.getEntity();
                out.add("parte " + i++ + ": " + String.format("%.3f x %.3f", pe.getBbWidth(), pe.getBbHeight())
                        + " @ " + String.format("%.2f, %.2f, %.2f", pe.getX(), pe.getY(), pe.getZ()));
            }
            if (i == 0) out.add("(nenhuma parte: confira data/<modid>/hitboxes/<entidade>.json)");
            return out;
        }
    }
}
