package net.rexbrx.mynt.server.entity.debug;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.rexbrx.mynt.MyntConstants;
import net.rexbrx.mynt.server.entity.core.AnimalBase;

/**
 * Captura o clique direito com o Analyzer. Usa o evento (e nao Item#interactLivingEntity) para ter
 * prioridade sobre o mobInteract da entidade (alimentar, sentar...).
 */
@EventBusSubscriber(modid = MyntConstants.MODID)
public final class AnimalAnalyzerEvents {
    private static final int COOLDOWN_TICKS = 10;

    private AnimalAnalyzerEvents() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getItemStack().getItem() instanceof AnimalAnalyzerItem item)) return;

        // So o servidor age e cancela: cancelar no client impediria o pacote de interacao de chegar ao servidor.
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof ServerPlayer player)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);

        if (player.getCooldowns().isOnCooldown(item)) return;
        player.getCooldowns().addCooldown(item, COOLDOWN_TICKS);

        if (event.getTarget() instanceof AnimalBase animal) {
            AnimalAnalyzer.analyze(player, animal);
        } else {
            player.sendSystemMessage(Component.literal("[Analyzer] Isto nao e um animal da Mynt.")
                    .withStyle(ChatFormatting.RED));
        }
    }
}
