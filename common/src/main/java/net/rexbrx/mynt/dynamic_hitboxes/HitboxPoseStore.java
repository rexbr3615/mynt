package net.rexbrx.mynt.dynamic_hitboxes;

import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;

public final class HitboxPoseStore {
    private record Snapshot(long gameTime, HitboxPose[] poses) {}
    private static final Map<Entity, Snapshot> POSES = new WeakHashMap<>();

    public static void put(Entity e, HitboxPose[] poses) {
        POSES.put(e, new Snapshot(e.level().getGameTime(), poses));
    }

    public static @Nullable HitboxPose[] get(Entity e, int maxAgeTicks) {
        Snapshot s = POSES.get(e);
        if (s == null || e.level().getGameTime() - s.gameTime() > maxAgeTicks) return null;
        return s.poses();
    }
}
