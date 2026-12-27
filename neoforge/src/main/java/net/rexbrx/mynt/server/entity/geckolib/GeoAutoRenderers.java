package net.rexbrx.mynt.server.entity.geckolib;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.rexbrx.mynt.server.entity.registry.AnimalEntry;

/**
 * Registra sozinho um {@link GeoAnimalRenderer} para cada animal registrado pelo {@code AnimalRegistrar}
 * (chamado por {@code AnimalRegistrarClient} no mod-bus do mod consumidor; ele NAO precisa assinar evento nenhum).
 * A chave de tudo e o id de registro do animal:
 * <pre>
 *   assets/&lt;ns&gt;/geometry/entity/&lt;path&gt;.geo.json
 *   assets/&lt;ns&gt;/animations/entity/&lt;path&gt;.animation.json   (nomes: animation.&lt;path&gt;.idle ...)
 *   assets/&lt;ns&gt;/textures/entity/&lt;path&gt;/&lt;age&gt;_&lt;path&gt;_&lt;gender&gt;[_&lt;variante&gt;].png
 * </pre>
 * Opt-out por animal: {@code .noAutoRenderer()} no builder. Exige que a entidade seja {@link GeoAnimalBase}
 * (ou {@code AnimalBase & GeoEntity}).
 */
public final class GeoAutoRenderers {
    private GeoAutoRenderers() {}

    /** Registra o GeoAnimalRenderer de UM animal (chamado por AnimalRegistrarClient). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void registerOne(EntityRenderersEvent.RegisterRenderers event, AnimalEntry<?> entry) {
        ResourceLocation assetPath = entry.id();
        float shadow = entry.shadowRadius();
        EntityType type = entry.get();
        EntityRendererProvider provider =
                ctx -> new GeoAnimalRenderer((EntityRendererProvider.Context) ctx, assetPath).withShadow(shadow);
        event.registerEntityRenderer(type, provider);
    }
}
