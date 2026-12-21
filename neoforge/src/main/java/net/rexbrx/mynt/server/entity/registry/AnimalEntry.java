package net.rexbrx.mynt.server.entity.registry;

import java.util.function.Supplier;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.rexbrx.mynt.server.entity.core.AnimalBase;
import org.jetbrains.annotations.Nullable;

/** Resultado do registro de um animal: tipo, ovo de spawn e ganchos de evento. */
public final class AnimalEntry<T extends AnimalBase> implements Supplier<EntityType<T>> {
    private final ResourceLocation id;
    private final DeferredHolder<EntityType<?>, EntityType<T>> type;
    @Nullable
    private final DeferredItem<DeferredSpawnEggItem> spawnEgg;
    private final Supplier<AttributeSupplier> attributes;
    private final SpawnPlacementType placementType;
    private final Heightmap.Types heightmap;
    private final SpawnPlacements.SpawnPredicate<T> spawnRules;

    AnimalEntry(ResourceLocation id, DeferredHolder<EntityType<?>, EntityType<T>> type,
                @Nullable DeferredItem<DeferredSpawnEggItem> spawnEgg, Supplier<AttributeSupplier> attributes,
                SpawnPlacementType placementType, Heightmap.Types heightmap,
                SpawnPlacements.SpawnPredicate<T> spawnRules) {
        this.id = id;
        this.type = type;
        this.spawnEgg = spawnEgg;
        this.attributes = attributes;
        this.placementType = placementType;
        this.heightmap = heightmap;
        this.spawnRules = spawnRules;
    }

    @Override
    public EntityType<T> get() { return type.get(); }

    public ResourceLocation id() { return id; }

    public DeferredHolder<EntityType<?>, EntityType<T>> holder() { return type; }

    @Nullable
    public DeferredItem<DeferredSpawnEggItem> spawnEgg() { return spawnEgg; }

    public Item spawnEggItem() { return spawnEgg == null ? null : spawnEgg.get(); }

    void onAttributes(EntityAttributeCreationEvent event) {
        event.put(type.get(), attributes.get());
    }

    void onSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(type.get(), placementType, heightmap, spawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}
