package net.rexbrx.mynt.dynamic_hitboxes;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;

public record HitboxPosePacket(int entityId, List<Entry> entries) implements CustomPacketPayload {
    public record Entry(int index, Vec3 center, Quaternionf rot) {}

    public static final Type<HitboxPosePacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("mynt_geckolib", "hitbox_pose"));
    public static final StreamCodec<RegistryFriendlyByteBuf, HitboxPosePacket> CODEC =
            StreamCodec.of(HitboxPosePacket::write, HitboxPosePacket::read);

    private static void write(RegistryFriendlyByteBuf buf, HitboxPosePacket p) {
        buf.writeVarInt(p.entityId);
        buf.writeVarInt(p.entries.size());
        for (Entry e : p.entries) {
            buf.writeByte(e.index);
            buf.writeDouble(e.center.x); buf.writeDouble(e.center.y); buf.writeDouble(e.center.z);
            buf.writeFloat(e.rot.x); buf.writeFloat(e.rot.y); buf.writeFloat(e.rot.z); buf.writeFloat(e.rot.w);
        }
    }

    private static HitboxPosePacket read(RegistryFriendlyByteBuf buf) {
        int id = buf.readVarInt();
        int n = Math.min(buf.readVarInt(), 64);
        List<Entry> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            int idx = buf.readByte();
            Vec3 c = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
            Quaternionf q = new Quaternionf(buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat());
            list.add(new Entry(idx, c, q));
        }
        return new HitboxPosePacket(id, list);
    }

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    // ---- servidor ----
    public static void handle(ServerPlayer player, HitboxPosePacket p) {
        Entity e = player.level().getEntity(p.entityId());
        if (!(e instanceof HitboxHolder holder)) return;
        if (player.distanceToSqr(e) > 64 * 64) return;

        HitboxSet set = holder.getHitboxSet();
        if (set.clientOnly()) return;

        HitboxPose[] poses = new HitboxPose[set.hitboxes().size()];
        for (Entry en : p.entries()) {
            if (en.index() < 0 || en.index() >= poses.length) continue;
            if (!Double.isFinite(en.center().x + en.center().y + en.center().z)) continue;
            if (en.center().distanceTo(e.position()) > set.maxReach()) continue;
            if (en.rot().lengthSquared() < 1e-6f) continue;
            poses[en.index()] = new HitboxPose(en.center(), new Quaternionf(en.rot()).normalize());
        }
        HitboxPoseStore.put(e, poses);
    }
}