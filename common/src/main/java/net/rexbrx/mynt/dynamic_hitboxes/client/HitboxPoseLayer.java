package net.rexbrx.mynt.dynamic_hitboxes.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.rexbrx.mynt.dynamic_hitboxes.Hitbox;
import net.rexbrx.mynt.dynamic_hitboxes.HitboxHolder;
import net.rexbrx.mynt.dynamic_hitboxes.HitboxPosePacket;
import net.rexbrx.mynt.dynamic_hitboxes.HitboxSet;
import net.rexbrx.mynt.dynamic_hitboxes.services.HitboxServices;
import net.rexbrx.mynt.geckolib.animatable.GeoEntity;
import net.rexbrx.mynt.geckolib.cache.object.BakedGeoModel;
import net.rexbrx.mynt.geckolib.cache.object.GeoBone;
import net.rexbrx.mynt.geckolib.renderer.GeoRenderer;
import net.rexbrx.mynt.geckolib.renderer.layer.GeoRenderLayer;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class HitboxPoseLayer<T extends Entity & GeoEntity & HitboxHolder> extends GeoRenderLayer<T> {

    private final Int2IntOpenHashMap lastSent = new Int2IntOpenHashMap();

    public HitboxPoseLayer(GeoRenderer<T> renderer) { super(renderer); }

    @Override
    public void render(PoseStack poseStack, T animatable, BakedGeoModel model,
                       @Nullable RenderType renderType, MultiBufferSource bufferSource,
                       @Nullable VertexConsumer buffer, float partialTick,
                       int packedLight, int packedOverlay) {

        HitboxSet set = animatable.getHitboxSet();
        if (set.clientOnly()) return;

        List<Hitbox> list = set.hitboxes();
        Vec3 base = animatable.getPosition(partialTick);
        List<HitboxPosePacket.Entry> out = new ArrayList<>();

        for (int i = 0; i < list.size(); i++) {
            Hitbox hb = list.get(i);
            Optional<GeoBone> opt = model.getBone(hb.bone());
            if (opt.isEmpty()) continue;

            GeoBone bone = opt.get();
            bone.setTrackingMatrices(true);

            Matrix4f m = bone.getLocalSpaceMatrix();
            if ((m.properties() & Matrix4f.PROPERTY_IDENTITY) != 0) continue;

            Vector3f off = new Vector3f(
                    (float) hb.offset().x / 16f, (float) hb.offset().y / 16f, (float) hb.offset().z / 16f);
            Vector3f local = m.transformPosition(off, new Vector3f());
            Quaternionf rot = m.getUnnormalizedRotation(new Quaternionf()).normalize();

            out.add(new HitboxPosePacket.Entry(i,
                    new Vec3(base.x + local.x, base.y + local.y, base.z + local.z), rot));
        }

        // envia no máximo a cada 2 ticks por entidade
        int id = animatable.getId();
        int tick = animatable.tickCount;
        if (!out.isEmpty() && tick - lastSent.getOrDefault(id, Integer.MIN_VALUE / 2) >= 2) {
            lastSent.put(id, tick);
            HitboxServices.NETWORK.sendPoseToServer(new HitboxPosePacket(id, out));
        }
    }
}
