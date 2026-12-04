package net.rexbrx.mynt.dynamic_hitboxes;

import net.minecraft.world.phys.Vec3;

public record HitboxHit(Hitbox hitbox, int index, Vec3 location, double t) {}
