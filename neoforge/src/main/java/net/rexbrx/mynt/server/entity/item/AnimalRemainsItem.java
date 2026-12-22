package net.rexbrx.mynt.server.entity.item;

import java.util.function.Supplier;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Restos de uma especie. Solto quando uma carcaca em estagio BONES e destruida.
 * Nome: "<Especie> Remains" (item.mynt.remains).
 */
public class AnimalRemainsItem extends Item {
    private final Supplier<? extends EntityType<?>> species;

    public AnimalRemainsItem(Supplier<? extends EntityType<?>> species, Properties properties) {
        super(properties);
        this.species = species;
    }

    public EntityType<?> getSpecies() { return species.get(); }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.mynt.remains", species.get().getDescription());
    }
}
