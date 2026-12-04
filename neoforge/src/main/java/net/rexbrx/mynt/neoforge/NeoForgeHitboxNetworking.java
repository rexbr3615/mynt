package net.rexbrx.mynt.neoforge;

import net.neoforged.neoforge.network.PacketDistributor;
import net.rexbrx.mynt.dynamic_hitboxes.HitboxPosePacket;
import net.rexbrx.mynt.dynamic_hitboxes.networking.HitboxNetworking;

public class NeoForgeHitboxNetworking implements HitboxNetworking {
    @Override
    public void sendPoseToServer(HitboxPosePacket packet) {
        PacketDistributor.sendToServer(packet);
    }
}
