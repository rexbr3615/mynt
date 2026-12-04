package net.rexbrx.mynt.dynamic_hitboxes.services;

import net.rexbrx.mynt.dynamic_hitboxes.networking.HitboxNetworking;

import java.util.ServiceLoader;

public final class HitboxServices {
    public static final HitboxNetworking NETWORK = ServiceLoader.load(HitboxNetworking.class)
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("Nenhuma implementação de HitboxNetworking"));
}