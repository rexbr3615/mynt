package net.rexbrx.mynt.server.entity.geckolib;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.rexbrx.mynt.server.entity.core.AnimalBase;
import net.rexbrx.mynt.server.entity.registry.AnimalEntry;
import net.rexbrx.mynt.geckolib.animatable.GeoEntity;

/** Helper de registro de renderer (CLIENT). */
public final class GeoAnimalClient {
    private GeoAnimalClient() {}

    /**
     * Uso (evento do mod bus, somente client):
     * <pre>{@code
     * @SubscribeEvent
     * static void onRenderers(EntityRenderersEvent.RegisterRenderers e) {
     *     GeoAnimalClient.register(e, ModEntities.DEER, ResourceLocation.fromNamespaceAndPath("mymod", "deer"));
     * }
     * }</pre>
     */
    public static <T extends AnimalBase & GeoEntity> void register(EntityRenderersEvent.RegisterRenderers event,
                                                                   AnimalEntry<T> entry, ResourceLocation assetPath) {
        event.registerEntityRenderer(entry.get(), ctx -> new GeoAnimalRenderer<>(ctx, assetPath));
    }
}
