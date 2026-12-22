package net.rexbrx.mynt.server.entity.item;

import java.util.function.Supplier;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;

/** Ovo de spawn com nome automatico: "<Especie> Spawn Egg" (item.mynt.spawn_egg). */
public class AnimalSpawnEggItem extends DeferredSpawnEggItem {
    private final Supplier<? extends EntityType<?>> species;

    public AnimalSpawnEggItem(Supplier<? extends EntityType<? extends Mob>> type, int primaryColor,
                              int secondaryColor, Properties properties) {
        super(type, primaryColor, secondaryColor, properties);
        this.species = type;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.mynt.spawn_egg", species.get().getDescription());
    }
}
