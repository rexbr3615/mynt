package net.rexbrx.mynt.dynamic_hitboxes.networking;

import net.rexbrx.mynt.dynamic_hitboxes.HitboxPosePacket;

public interface HitboxNetworking {
    void sendPoseToServer(HitboxPosePacket packet);
}
