package net.rexbrx.mynt.server.entity.data;

import java.util.Locale;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.rexbrx.mynt.resources.MyntIdentifier;

/** Categorias de comida. Cada uma e uma tag de itens editavel por datapack: animallib:foods/&lt;nome&gt;. */
public enum FoodCategory {
    MEAT, FISH, PLANT, INSECT, DETRITUS, CRUSTACEAN, PLANKTON, NECTAR;

    private final TagKey<Item> tag;

    FoodCategory() {
        this.tag = TagKey.create(Registries.ITEM, MyntIdentifier.fromMyntNamespaceAndPath("foods/" + name().toLowerCase(Locale.ROOT)));
    }

    public TagKey<Item> tag() { return tag; }
}
