package net.rexbrx.mynt.server.entity.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.rexbrx.mynt.resources.MyntIdentifier;

public final class AnimalLibTags {
    /** Entidades das quais animais com fleesPredators() fogem. Edite via datapack. */
    public static final TagKey<EntityType<?>> PREDATORS =
            TagKey.create(Registries.ENTITY_TYPE, MyntIdentifier.fromMyntNamespaceAndPath("predators"));

    private AnimalLibTags() {}
}
