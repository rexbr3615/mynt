package net.rexbrx.mynt.neoforge;

import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.rexbrx.mynt.Mynt;
import net.rexbrx.mynt.athena.impl.client.DefaultModels;
import net.rexbrx.mynt.server.entity.attribute.AnimalAttributeOverrides;
import net.rexbrx.mynt.server.entity.attribute.AnimalLibAttributes;
import net.rexbrx.mynt.geckolib.GeckoLibConstants;
import net.rexbrx.mynt.geckolib.network.GeckoLibNetworkingNeoForge;
import net.rexbrx.mynt.morehitboxes.MoreHitboxesMod;
import net.rexbrx.mynt.morehitboxes.internal.GeckoLibEvents;
import net.rexbrx.mynt.morehitboxes.network.NetworkRegistry;
import net.rexbrx.mynt.neoforge.client.MyntNeoForgeClient;
import org.jetbrains.annotations.ApiStatus;
import net.rexbrx.mynt.server.entity.registry.AnimalRegistrar;
/**
 * Entrada do mod da biblioteca. Registra apenas o que e global (atributos customizados).
 * Tudo o mais e registrado pelo mod consumidor via {@link AnimalRegistrar}.
 */
@ApiStatus.Internal
@Mod(Mynt.ID)
public final class MyntNeoForge {
    public static final DeferredRegister.DataComponents DATA_COMPONENTS_REGISTER =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Mynt.ID);

    public MyntNeoForge(IEventBus modEventBus) {
        // --- GeckoLib (antigo construtor de GeckoLib) ---
        GeckoLibNetworkingNeoForge.init(modEventBus);
        DATA_COMPONENTS_REGISTER.register(modEventBus);
        GeckoLibConstants.init();

        // --- change the way that shit is initialized later ;) ---
        AnimalLibAttributes.REGISTER.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(AnimalAttributeOverrides::onAddReloadListeners);

        // --- Mynt ---
        if (FMLLoader.getDist().isClient()) {
            DefaultModels.init();
            Mynt.init();
            MoreHitboxesMod.init();
            MyntNeoForgeClient.init(modEventBus);

            NeoForge.EVENT_BUS.addListener(GeckoLibEvents::incrementCurrentRenderTick);
        }
        modEventBus.addListener(NetworkRegistry::init);
        NeoForge.EVENT_BUS.addListener(NetworkRegistry::onDatapackSync);
    }

}
