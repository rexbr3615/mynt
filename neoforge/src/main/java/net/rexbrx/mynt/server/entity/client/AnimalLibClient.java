package net.rexbrx.mynt.server.entity.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.rexbrx.mynt.Mynt;
import net.rexbrx.mynt.MyntConstants;
import net.rexbrx.mynt.server.entity.geckolib.GeoAutoRenderers;
import net.rexbrx.mynt.server.entity.registry.AnimalEntry;

/** Somente CLIENT: tinge os itens de DNA e remains com a cor definida em cada AnimalEntry. */
@EventBusSubscriber(modid = MyntConstants.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AnimalLibClient {
    private AnimalLibClient() {}

    /** Registra os renderers GeckoLib de todos os animais (so se o GeckoLib estiver presente). */
    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        if (ModList.get().isLoaded("geckolib")) {
            GeoAutoRenderers.register(event);
        }
    }

    @SubscribeEvent
    public static void onItemColors(RegisterColorHandlersEvent.Item event) {
        for (AnimalEntry<?> entry : AnimalEntry.all()) {
            if (entry.dna() != null) {
                int color = 0xFF000000 | entry.dnaColor();
                event.register((stack, tintIndex) -> tintIndex == 0 ? color : -1, entry.dna().get());
            }
            if (entry.remains() != null) {
                int color = 0xFF000000 | entry.remainsColor();
                event.register((stack, tintIndex) -> tintIndex == 0 ? color : -1, entry.remains().get());
            }
        }
    }
}
