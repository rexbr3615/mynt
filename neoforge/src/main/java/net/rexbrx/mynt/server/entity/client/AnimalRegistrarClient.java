package net.rexbrx.mynt.server.entity.client;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.rexbrx.mynt.MyntConstants;
import net.rexbrx.mynt.server.entity.geckolib.GeoAutoRenderers;
import net.rexbrx.mynt.server.entity.registry.AnimalEntry;
import net.rexbrx.mynt.server.entity.registry.AnimalRendererFactory;

/**
 * Somente CLIENT. Registra os renderers dos animais de UM AnimalRegistrar, no mod-bus do PROPRIO mod consumidor
 * (chamado por {@code AnimalRegistrar#register}); por isso nao depende do mod id da lib nem de scan de anotacoes.
 *
 * <p>Roda com prioridade LOWEST: renderers que o seu mod registrou por conta propria (no mesmo bus) ja existem e
 * sao RESPEITADOS. Para cada animal, nesta ordem:
 * <ol>
 *   <li>{@code .renderer(factory)} no builder -> usa a sua fabrica;</li>
 *   <li>renderer ja registrado por outro codigo -> nao mexe;</li>
 *   <li>{@code autoRenderer} (padrao) + GeckoLib oficial carregado -> {@code GeoAnimalRenderer} pelo id de registro;</li>
 *   <li>{@code autoRenderer} mas SEM GeckoLib oficial -> renderer vazio + ERRO no log explicando (em vez do NPE
 *       "entity renderer is null" do vanilla);</li>
 *   <li>{@code .noAutoRenderer()} sem {@code .renderer(...)} -> nada (voce prometeu registrar o seu).</li>
 * </ol>
 */
public final class AnimalRegistrarClient {
    private AnimalRegistrarClient() {}

    public static void register(IEventBus modBus, List<AnimalEntry<?>> entries) {
        modBus.addListener(EventPriority.LOWEST, (EntityRenderersEvent.RegisterRenderers event) -> registerAll(event, entries));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void registerAll(EntityRenderersEvent.RegisterRenderers event, List<AnimalEntry<?>> entries) {
        boolean geckoLib = ModList.get().isLoaded("mynt");
        for (AnimalEntry<?> entry : entries) {
            EntityType type = entry.get();

            AnimalRendererFactory custom = entry.customRenderer();
            if (custom != null) {
                EntityRendererProvider provider = ctx -> (EntityRenderer) custom.create(ctx);
                event.registerEntityRenderer(type, provider);
                MyntConstants.LOGGER.info("[Mynt] renderer proprio registrado para {}", entry.id());
                continue;
            }
            if (!entry.autoRenderer()) continue;

            if (hasProvider(type)) {
                MyntConstants.LOGGER.info("[Mynt] {} ja tem renderer registrado: mantido (sem renderer automatico)", entry.id());
            } else if (geckoLib) {
                GeoAutoRenderers.registerOne(event, entry);
                MyntConstants.LOGGER.info("[Mynt] renderer GeckoLib automatico registrado para {}", entry.id());
            } else {
                EntityRendererProvider fallback = ctx -> new NoopRenderer((EntityRendererProvider.Context) ctx);
                event.registerEntityRenderer(type, fallback);
                MyntConstants.LOGGER.error("[Mynt] {}: renderer automatico pede o mod GeckoLib oficial ('geckolib'), que NAO esta carregado. "
                        + "A entidade ficara invisivel. Use .noAutoRenderer() e registre o seu renderer, ou .renderer(ctx -> ...) no builder.",
                        entry.id());
            }
        }
    }

    /** Ja existe renderer para o tipo? (reflexao em EntityRenderers.PROVIDERS; false se nao der para saber). */
    @SuppressWarnings("unchecked")
    private static boolean hasProvider(EntityType<?> type) {
        try {
            Field f = EntityRenderers.class.getDeclaredField("PROVIDERS");
            f.setAccessible(true);
            return ((Map<EntityType<?>, ?>) f.get(null)).containsKey(type);
        } catch (Throwable t) {
            return false;
        }
    }
}
