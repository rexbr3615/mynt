package net.rexbrx.mynt.server.entity.registry;

import java.util.function.Supplier;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.rexbrx.mynt.server.entity.attribute.AnimalAttributeBuilder;
import net.rexbrx.mynt.server.entity.core.AnimalBase;

/** Builder fluente devolvido por {@link AnimalRegistrar#animal}. Termine com {@link #build()}. */
public final class AnimalEntryBuilder<T extends AnimalBase> {
    private final AnimalRegistrar registrar;
    private final String name;
    private final EntityType.EntityFactory<T> factory;

    private MobCategory category = MobCategory.CREATURE;
    private float width = 0.9F;
    private float height = 0.9F;
    private int trackingRange = 10;
    private int updateInterval = 3;
    private boolean fireImmune;
    private Supplier<AttributeSupplier> attributes = () -> AnimalAttributeBuilder.create().build();
    private boolean hasEgg;
    private int eggPrimary;
    private int eggSecondary;
    private SpawnPlacementType placementType = SpawnPlacementTypes.ON_GROUND;
    private Heightmap.Types heightmap = Heightmap.Types.MOTION_BLOCKING_NO_LEAVES;
    private SpawnPlacements.SpawnPredicate<T> spawnRules = AnimalSpawnRules::onGround;

    AnimalEntryBuilder(AnimalRegistrar registrar, String name, EntityType.EntityFactory<T> factory) {
        this.registrar = registrar;
        this.name = name;
        this.factory = factory;
    }

    public AnimalEntryBuilder<T> category(MobCategory c)          { this.category = c; return this; }
    public AnimalEntryBuilder<T> size(float w, float h)           { this.width = w; this.height = h; return this; }
    public AnimalEntryBuilder<T> trackingRange(int blocks)        { this.trackingRange = blocks; return this; }
    public AnimalEntryBuilder<T> updateInterval(int ticks)        { this.updateInterval = ticks; return this; }
    public AnimalEntryBuilder<T> fireImmune()                     { this.fireImmune = true; return this; }

    /** Atributos (lazy: so e construido no evento de atributos). */
    public AnimalEntryBuilder<T> attributes(AnimalAttributeBuilder builder) {
        this.attributes = builder::build;
        return this;
    }

    public AnimalEntryBuilder<T> spawnEgg(int primaryColor, int secondaryColor) {
        this.hasEgg = true;
        this.eggPrimary = primaryColor;
        this.eggSecondary = secondaryColor;
        return this;
    }

    public AnimalEntryBuilder<T> placement(SpawnPlacementType type, Heightmap.Types heightmap) {
        this.placementType = type;
        this.heightmap = heightmap;
        return this;
    }

    public AnimalEntryBuilder<T> spawnRules(SpawnPlacements.SpawnPredicate<T> rules) {
        this.spawnRules = rules;
        return this;
    }

    /** Atalho: spawn dentro d'agua. */
    public AnimalEntryBuilder<T> aquaticSpawn() {
        return placement(SpawnPlacementTypes.IN_WATER, Heightmap.Types.OCEAN_FLOOR_WG)
                .spawnRules(AnimalSpawnRules::inWater);
    }

    public AnimalEntry<T> build() {
        EntityType.Builder<T> typeBuilder = EntityType.Builder.of(factory, category)
                .sized(width, height)
                .clientTrackingRange(trackingRange)
                .updateInterval(updateInterval);
        if (fireImmune) typeBuilder.fireImmune();

        ResourceLocation id = registrar.id(name);
        DeferredHolder<EntityType<?>, EntityType<T>> type =
                registrar.entityTypes().register(name, () -> typeBuilder.build(id.toString()));

        DeferredItem<DeferredSpawnEggItem> egg = null;
        if (hasEgg) {
            egg = registrar.items().register(name + "_spawn_egg",
                    () -> new DeferredSpawnEggItem(type, eggPrimary, eggSecondary, new Item.Properties()));
        }

        AnimalEntry<T> entry = new AnimalEntry<>(id, type, egg, attributes, placementType, heightmap, spawnRules);
        registrar.track(entry);
        return entry;
    }
}
