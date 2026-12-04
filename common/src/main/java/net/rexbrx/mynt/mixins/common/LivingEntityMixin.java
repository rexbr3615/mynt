package net.rexbrx.mynt.mixins.common;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.rexbrx.mynt.dynamic_hitboxes.HitboxHolder;
import net.rexbrx.mynt.dynamic_hitboxes.HitboxQuery;
import net.rexbrx.mynt.dynamic_hitboxes.HitboxRole;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import net.rexbrx.mynt.geckolib.GeckoLibConstants;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.EnumSet;

/**
 * Injection into the equipment change handling to allow for bypassing GeckoLib ItemStack ID parity
 */
@Mixin(LivingEntity.class)
public class LivingEntityMixin {
    /**
     * In {@code ItemStackMixin#geckolib$skipGeckolibIdOnCompare}, we tell Minecraft to ignore the contents of GeckoLib
     * stack ids for the purposes of ItemStack parity.
     * <p>
     * We temporarily reinstate it here so that the game syncs changes to this specific component
     */
    @WrapOperation(method = "equipmentHasChanged", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;matches(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"))
    public boolean geckolib$allowLazyStackIdParity(ItemStack remoteStack, ItemStack localStack, Operation<Boolean> original) {
        return original.call(remoteStack, localStack) && remoteStack.getOrDefault(GeckoLibConstants.STACK_ANIMATABLE_ID_COMPONENT.get(), Integer.MIN_VALUE).equals(localStack.getOrDefault(GeckoLibConstants.STACK_ANIMATABLE_ID_COMPONENT.get(), Integer.MIN_VALUE));
    }

    @ModifyVariable(method = "hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z",
            at = @At("HEAD"), argsOnly = true)
    private float mynt$hitboxDamage(float amount, DamageSource source) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level().isClientSide || !(self instanceof HitboxHolder holder)) return amount;

        Entity attacker = source.getEntity();
        Entity direct = source.getDirectEntity();
        Vec3 from, to;

        if (direct != null && direct != attacker) {            // projétil
            Vec3 v = direct.getDeltaMovement();
            from = direct.position().subtract(v);
            to = direct.position().add(v);
        } else if (attacker != null) {                          // melee
            double reach = attacker instanceof Player p ? p.entityInteractionRange() + 1.0 : 4.0;
            from = attacker.getEyePosition();
            to = from.add(attacker.getLookAngle().scale(reach));
        } else {
            return amount;
        }

        return HitboxQuery.raycast(self, holder.getHitboxSet(), from, to, EnumSet.of(HitboxRole.COMBAT))
                .map(hit -> holder.onHitboxHit(hit, attacker, amount))
                .orElse(amount);
    }
}
