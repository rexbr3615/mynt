package net.rexbrx.mynt.server.entity.registry;

/**
 * Fabrica de renderer para {@code AnimalEntryBuilder#renderer}. Os tipos sao "Object" de proposito: este arquivo e
 * COMUM (cliente + servidor dedicado) e as classes de render so existem no cliente. A lambda so roda no cliente.
 *
 * <pre>{@code
 * .renderer(ctx -> new MeuRenderer((EntityRendererProvider.Context) ctx))
 * }</pre>
 * O resultado deve ser um {@code EntityRenderer} (ex.: {@code GeoEntityRenderer} do seu fork).
 */
@FunctionalInterface
public interface AnimalRendererFactory {
    /** @param context um {@code EntityRendererProvider.Context}; devolve um {@code EntityRenderer<?>} */
    Object create(Object context);
}
