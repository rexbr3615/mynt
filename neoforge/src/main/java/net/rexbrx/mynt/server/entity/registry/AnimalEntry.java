package net.rexbrx.mynt.server.entity.registry;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import net.minecraft.core.registries.BuiltInRegistries;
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
import net.rexbrx.mynt.server.entity.item.AnimalDnaItem;
import net.rexbrx.mynt.server.entity.item.AnimalRemainsItem;
import net.rexbrx.mynt.server.entity.item.AnimalSpawnEggItem;

import javax.annotation.Nullable;

/** Resultado do registro de um animal: tipo, ovo de spawn e ganchos de evento. */
public final class AnimalEntry<T extends AnimalBase> implements Supplier<EntityType<T>> {
    private static final Map<ResourceLocation, AnimalEntry<?>> ALL = new ConcurrentHashMap<>();

    private final ResourceLocation id;
    private final DeferredHolder<EntityType<?>, EntityType<T>> type;
    @javax.annotation.Nullable
    private final DeferredItem<AnimalSpawnEggItem> spawnEgg;
    @javax.annotation.Nullable
    private final DeferredItem<AnimalDnaItem> dna;
    @javax.annotation.Nullable
    private final DeferredItem<AnimalRemainsItem> remains;
    private final int dnaColor;
    private final int remainsColor;
    private final Supplier<AttributeSupplier> attributes;
    private final SpawnPlacementType placementType;
    private final Heightmap.Types heightmap;
    private final SpawnPlacements.SpawnPredicate<T> spawnRules;

    AnimalEntry(ResourceLocation id, DeferredHolder<EntityType<?>, EntityType<T>> type,
                @javax.annotation.Nullable DeferredItem<AnimalSpawnEggItem> spawnEgg,
                @javax.annotation.Nullable DeferredItem<AnimalDnaItem> dna, int dnaColor,
                @javax.annotation.Nullable DeferredItem<AnimalRemainsItem> remains, int remainsColor,
                Supplier<AttributeSupplier> attributes, SpawnPlacementType placementType,
                Heightmap.Types heightmap, SpawnPlacements.SpawnPredicate<T> spawnRules) {
        this.id = id;
        this.type = type;
        this.spawnEgg = spawnEgg;
        this.dna = dna;
        this.dnaColor = dnaColor;
        this.remains = remains;
        this.remainsColor = remainsColor;
        this.attributes = attributes;
        this.placementType = placementType;
        this.heightmap = heightmap;
        this.spawnRules = spawnRules;
        ALL.put(id, this);
    }

    // ------------------------------------------------------------ consulta global

    /** Todos os animais registrados (de todos os mods que usam a lib). */
    public static Collection<AnimalEntry<?>> all() { return List.copyOf(ALL.values()); }

    @javax.annotation.Nullable
    public static AnimalEntry<?> find(EntityType<?> type) {
        return ALL.get(BuiltInRegistries.ENTITY_TYPE.getKey(type));
    }

    // ------------------------------------------------------------ acesso

    @Override
    public EntityType<T> get() { return type.get(); }

    public ResourceLocation id() { return id; }

    public DeferredHolder<EntityType<?>, EntityType<T>> holder() { return type; }

    @javax.annotation.Nullable
    public DeferredItem<AnimalSpawnEggItem> spawnEgg() { return spawnEgg; }
    @javax.annotation.Nullable
    public DeferredItem<AnimalDnaItem> dna() { return dna; }
    @Nullable
    public DeferredItem<AnimalRemainsItem> remains() { return remains; }

    /** Cor (RGB) do tint do item de DNA. */
    public int dnaColor() { return dnaColor; }
    /** Cor (RGB) do tint do item de remains. */
    public int remainsColor() { return remainsColor; }

    void onAttributes(EntityAttributeCreationEvent event) {
        event.put(type.get(), attributes.get());
    }

    void onSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(type.get(), placementType, heightmap, spawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}
