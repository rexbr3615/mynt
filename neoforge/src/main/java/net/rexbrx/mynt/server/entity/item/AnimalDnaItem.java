package net.rexbrx.mynt.server.entity.item;

import java.util.function.Supplier;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Item de DNA de uma especie. Nome: "<Especie> DNA" (chave de lang mynt: item.mynt.dna). */
public class AnimalDnaItem extends Item {
    private final Supplier<? extends EntityType<?>> species;

    public AnimalDnaItem(Supplier<? extends EntityType<?>> species, Properties properties) {
        super(properties);
        this.species = species;
    }

    public EntityType<?> getSpecies() { return species.get(); }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.mynt.dna", species.get().getDescription());
    }
}
