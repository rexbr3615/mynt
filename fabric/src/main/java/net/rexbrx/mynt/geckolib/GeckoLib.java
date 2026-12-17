package net.rexbrx.mynt.geckolib;

import net.fabricmc.api.ModInitializer;
import net.rexbrx.mynt.geckolib.service.GeckoLibNetworking;

/**
 * Main GeckoLib entrypoint
 */
public final class GeckoLib implements ModInitializer {
    @Override
    public void onInitialize() {
        GeckoLibConstants.init();
        GeckoLibNetworking.init();
    }
}
