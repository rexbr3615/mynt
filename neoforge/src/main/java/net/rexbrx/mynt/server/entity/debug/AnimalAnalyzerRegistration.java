package net.rexbrx.mynt.server.entity.debug;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.rexbrx.mynt.MyntConstants;
import net.rexbrx.mynt.resources.MyntIdentifier;

/**
 * Registra o item {@code animallib:analyzer} direto no evento de registro (sem DeferredRegister,
 * entao o AnimalLib.java nao precisa de nenhuma linha nova) e o coloca na aba "Ferramentas".
 * Obter: aba Tools &amp; Utilities ou {@code /give @s animallib:analyzer}.
 */
@EventBusSubscriber(modid = MyntConstants.MODID)
public final class AnimalAnalyzerRegistration {
    private static AnimalAnalyzerItem item;

    private AnimalAnalyzerRegistration() {}

    public static AnimalAnalyzerItem item() { return item; }

    @SubscribeEvent
    public static void onRegister(RegisterEvent event) {
        event.register(Registries.ITEM, helper -> {
            item = new AnimalAnalyzerItem(new Item.Properties().stacksTo(1));
            helper.register(MyntIdentifier.fromMyntNamespaceAndPath("analyzer"), item);
        });
    }

    @SubscribeEvent
    public static void onCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (item != null && event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(item);
        }
    }
}
