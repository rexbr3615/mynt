package net.rexbrx.mynt.morehitboxes.network;

import net.rexbrx.mynt.morehitboxes.internal.HitboxDataLoader;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public class ClientPayloadHandler {

    public static void handle(SyncHitboxDataPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> HitboxDataLoader.HITBOX_DATA.replaceData(payload.hitboxes()))
                .exceptionally(e -> {
                    context.disconnect(Component.literal(e.getMessage()));
                    return null;
                });
    }
}
