package net.rexbrx.mynt.morehitboxes.internal;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.ApiStatus;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Optional;

/**
 * An oriented (rotated) box that pretends to be an {@link AABB}.
 * <p>
 * The inherited min/max fields hold the smallest axis aligned box that contains the oriented box. Everything vanilla
 * uses to find candidates (entity sections, {@link AABB#intersects(AABB)}...) therefore keeps working as a broad phase.
 * The methods that decide whether a ray or a point is really inside are overridden to use the rotated box. Since
 * vanilla ray tests do {@code entity.getBoundingBox().inflate(x).clip(from, to)} this is enough to make player attacks
 * and projectiles hit the rotated box instead of its enclosing box.
 */
@ApiStatus.Internal
public class OrientedAABB extends AABB {
    private final Vec3 center;
    private final Vec3 axisX;
    private final Vec3 axisY;
    private final Vec3 axisZ;
    private final double hx;
    private final double hy;
    private final double hz;

    /**
     * @param center   the center of the box in world space
     * @param rotation the orientation of the box
     * @param hx       half the size along the local x axis
     * @param hy       half the size along the local y axis
     * @param hz       half the size along the local z axis
     */
    public OrientedAABB(Vec3 center, Quaternionf rotation, double hx, double hy, double hz) {
        this(center, axis(rotation, 1, 0, 0), axis(rotation, 0, 1, 0), axis(rotation, 0, 0, 1), hx, hy, hz);
    }

    private OrientedAABB(Vec3 center, Vec3 axisX, Vec3 axisY, Vec3 axisZ, double hx, double hy, double hz) {
        super(center.x - extent(axisX.x, axisY.x, axisZ.x, hx, hy, hz), center.y - extent(axisX.y, axisY.y, axisZ.y, hx, hy, hz), center.z - extent(axisX.z, axisY.z, axisZ.z, hx, hy, hz),
                center.x + extent(axisX.x, axisY.x, axisZ.x, hx, hy, hz), center.y + extent(axisX.y, axisY.y, axisZ.y, hx, hy, hz), center.z + extent(axisX.z, axisY.z, axisZ.z, hx, hy, hz));
        this.center = center;
        this.axisX = axisX;
        this.axisY = axisY;
        this.axisZ = axisZ;
        this.hx = hx;
        this.hy = hy;
        this.hz = hz;
    }

    private static Vec3 axis(Quaternionf rotation, float x, float y, float z) {
        Vector3f v = rotation.transform(new Vector3f(x, y, z));
        return new Vec3(v.x, v.y, v.z);
    }

    /**
     * Half the size of the enclosing box along one world axis, given that axis' component of each local axis
     */
    private static double extent(double ax, double ay, double az, double hx, double hy, double hz) {
        return Math.abs(ax) * hx + Math.abs(ay) * hy + Math.abs(az) * hz;
    }

    /**
     * Same behaviour as {@link AABB#clip(Vec3, Vec3)}: returns the point where the segment enters the box and nothing
     * if it starts inside of it, never reaches it or ends before it
     */
    @Override
    public Optional<Vec3> clip(Vec3 from, Vec3 to) {
        Vec3 rel = from.subtract(center);
        Vec3 dir = to.subtract(from);
        double[] origin = {rel.dot(axisX), rel.dot(axisY), rel.dot(axisZ)};
        double[] delta = {dir.dot(axisX), dir.dot(axisY), dir.dot(axisZ)};
        double[] half = {hx, hy, hz};
        double tNear = Double.NEGATIVE_INFINITY;
        double tFar = Double.POSITIVE_INFINITY;
        for (int i = 0; i < 3; i++) {
            if (Math.abs(delta[i]) < 1.0E-9) {
                //Parallel to this slab: either always inside of it or never
                if (Math.abs(origin[i]) > half[i]) {
                    return Optional.empty();
                }
            } else {
                double t1 = (-half[i] - origin[i]) / delta[i];
                double t2 = (half[i] - origin[i]) / delta[i];
                tNear = Math.max(tNear, Math.min(t1, t2));
                tFar = Math.min(tFar, Math.max(t1, t2));
            }
        }
        if (tNear > tFar || tNear < 0 || tNear > 1) {
            return Optional.empty();
        }
        return Optional.of(from.add(dir.scale(tNear)));
    }

    @Override
    public boolean contains(double x, double y, double z) {
        Vec3 rel = new Vec3(x - center.x, y - center.y, z - center.z);
        return Math.abs(rel.dot(axisX)) <= hx && Math.abs(rel.dot(axisY)) <= hy && Math.abs(rel.dot(axisZ)) <= hz;
    }

    /**
     * Vanilla grows the box on every side by the given amounts. Keep the rotation when that happens
     */
    @Override
    public AABB inflate(double x, double y, double z) {
        return new OrientedAABB(center, axisX, axisY, axisZ, hx + x, hy + y, hz + z);
    }

    /**
     * @return the offset from the center to the corner in the direction of the given signs (each -1 or 1). Used for
     * the debug rendering
     */
    public Vec3 cornerOffset(int signX, int signY, int signZ) {
        return axisX.scale(signX * hx).add(axisY.scale(signY * hy)).add(axisZ.scale(signZ * hz));
    }
}

