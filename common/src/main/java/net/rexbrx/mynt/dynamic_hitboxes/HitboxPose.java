package net.rexbrx.mynt.dynamic_hitboxes;

import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public record HitboxPose(Vec3 center, Quaternionf rotation) {}

