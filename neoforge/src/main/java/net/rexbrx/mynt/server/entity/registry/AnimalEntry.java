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

/** Resultado do registro de um animal: tipo, itens (ovo, DNA, remains) e ganchos de evento. */
public final class AnimalEntry<T extends AnimalBase> implements Supplier<EntityType<T>> {
    private static final Map<ResourceLocation, AnimalEntry<?>> ALL = new ConcurrentHashMap<>();

    private final ResourceLocation id;
    private final DeferredHolder<EntityType<?>, EntityType<T>> type;
    @Nullable private final DeferredItem<AnimalSpawnEggItem> spawnEgg;
    @Nullable private final DeferredItem<AnimalDnaItem> dna;
    @Nullable private final DeferredItem<AnimalRemainsItem> remains;
    private final int dnaColor;
    private final int remainsColor;
    private final Supplier<AttributeSupplier> attributes;
    private final SpawnPlacementType placementType;
    private final Heightmap.Types heightmap;
    private final SpawnPlacements.SpawnPredicate<T> spawnRules;
    private final boolean autoRenderer;
    private final float shadowRadius;
    @Nullable private final AnimalRendererFactory customRenderer;

    AnimalEntry(ResourceLocation id, DeferredHolder<EntityType<?>, EntityType<T>> type,
                @Nullable DeferredItem<AnimalSpawnEggItem> spawnEgg,
                @Nullable DeferredItem<AnimalDnaItem> dna, int dnaColor,
                @Nullable DeferredItem<AnimalRemainsItem> remains, int remainsColor,
                Supplier<AttributeSupplier> attributes, SpawnPlacementType placementType,
                Heightmap.Types heightmap, SpawnPlacements.SpawnPredicate<T> spawnRules,
                boolean autoRenderer, float shadowRadius, @Nullable AnimalRendererFactory customRenderer) {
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
        this.autoRenderer = autoRenderer;
        this.shadowRadius = shadowRadius;
        this.customRenderer = customRenderer;
        ALL.put(id, this);
    }

    // ------------------------------------------------------------ consulta global

    /** Todos os animais registrados (de todos os mods que usam a lib). */
    public static Collection<AnimalEntry<?>> all() { return List.copyOf(ALL.values()); }

    @Nullable
    public static AnimalEntry<?> find(EntityType<?> type) {
        return ALL.get(BuiltInRegistries.ENTITY_TYPE.getKey(type));
    }

    // ------------------------------------------------------------ acesso

    @Override
    public EntityType<T> get() { return type.get(); }

    public ResourceLocation id() { return id; }

    public DeferredHolder<EntityType<?>, EntityType<T>> holder() { return type; }

    @Nullable public DeferredItem<AnimalSpawnEggItem> spawnEgg() { return spawnEgg; }
    @Nullable public DeferredItem<AnimalDnaItem> dna() { return dna; }
    @Nullable public DeferredItem<AnimalRemainsItem> remains() { return remains; }

    /** A lib registra o renderer GeckoLib deste animal sozinha? (padrao sim) */
    public boolean autoRenderer() { return autoRenderer; }
    /** Fabrica de renderer definida com {@code .renderer(...)} (null = nenhuma). */
    @Nullable public AnimalRendererFactory customRenderer() { return customRenderer; }
    /** Raio base da sombra (adulto). */
    public float shadowRadius() { return shadowRadius; }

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
