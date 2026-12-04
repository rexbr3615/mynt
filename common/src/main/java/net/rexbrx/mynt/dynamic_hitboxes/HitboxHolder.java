package net.rexbrx.mynt.dynamic_hitboxes;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

public interface HitboxHolder {
    HitboxSet getHitboxSet();

    /** Roda no servidor. Retorna o dano final. */
    default float onHitboxHit(HitboxHit hit, @Nullable Entity attacker, float amount) {
        return amount * hit.hitbox().damageMultiplier();
    }

    /** Retorne true para consumir o clique. */
    default boolean onHitboxInteract(HitboxHit hit, Player player) { return false; }
}
