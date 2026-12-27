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
import net.rexbrx.mynt.server.entity.item.AnimalDnaItem;
import net.rexbrx.mynt.server.entity.item.AnimalRemainsItem;
import net.rexbrx.mynt.server.entity.item.AnimalSpawnEggItem;

/** Builder fluente devolvido por {@link AnimalRegistrar#animal}. Termine com {@link #build()}. */
public final class AnimalEntryBuilder<T extends AnimalBase> {
    private static final int DEFAULT_REMAINS_COLOR = 0xE8E0C8;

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
    private boolean hasDna = true;
    private int dnaColor = -1;
    private boolean hasRemains = true;
    private int remainsColor = DEFAULT_REMAINS_COLOR;
    private SpawnPlacementType placementType = SpawnPlacementTypes.ON_GROUND;
    private Heightmap.Types heightmap = Heightmap.Types.MOTION_BLOCKING_NO_LEAVES;
    private SpawnPlacements.SpawnPredicate<T> spawnRules = AnimalSpawnRules::onGround;
    private boolean autoRenderer = true;
    private float shadow = -1F;
    private AnimalRendererFactory customRenderer;

    AnimalEntryBuilder(AnimalRegistrar registrar, String name, EntityType.EntityFactory<T> factory) {
        this.registrar = registrar;
        this.name = name;
        this.factory = factory;
    }

    public AnimalEntryBuilder<T> category(MobCategory c)          { this.category = c; return this; }
    /** Hitbox do ADULTO (largura, altura). */
    public AnimalEntryBuilder<T> size(float w, float h)           { this.width = w; this.height = h; return this; }
    public AnimalEntryBuilder<T> trackingRange(int blocks)        { this.trackingRange = blocks; return this; }
    public AnimalEntryBuilder<T> updateInterval(int ticks)        { this.updateInterval = ticks; return this; }
    public AnimalEntryBuilder<T> fireImmune()                     { this.fireImmune = true; return this; }

    /** Atributos (lazy: so e construido no evento de atributos). */
    public AnimalEntryBuilder<T> attributes(AnimalAttributeBuilder builder) {
        this.attributes = builder::build;
        return this;
    }

    /** Registra {@code <nome>_spawn_egg}. */
    public AnimalEntryBuilder<T> spawnEgg(int primaryColor, int secondaryColor) {
        this.hasEgg = true;
        this.eggPrimary = primaryColor;
        this.eggSecondary = secondaryColor;
        return this;
    }

    /** DNA com cor propria do tint (RGB). Padrao: cor primaria do ovo (ou branco). */
    public AnimalEntryBuilder<T> dna(int color)  { this.hasDna = true; this.dnaColor = color; return this; }
    public AnimalEntryBuilder<T> noDna()         { this.hasDna = false; return this; }

    /** Remains com cor propria do tint (RGB). Padrao: osso (0xE8E0C8). */
    public AnimalEntryBuilder<T> remains(int color) { this.hasRemains = true; this.remainsColor = color; return this; }
    public AnimalEntryBuilder<T> noRemains()        { this.hasRemains = false; return this; }

    /**
     * Nao registrar o renderer GeckoLib automatico (use se registrar o seu proprio renderer ou nao usar GeckoLib).
     * Por padrao a lib registra um GeoAnimalRenderer usando o id de registro como chave de modelo/animacao/textura.
     */
    public AnimalEntryBuilder<T> noAutoRenderer()   { this.autoRenderer = false; return this; }
    /**
     * Renderer PROPRIO, registrado pela lib no bus do seu mod (sem @SubscribeEvent): ideal para o fork do GeckoLib
     * ou renderers customizados. Ex.: {@code .renderer(ctx -> new MeuRenderer((EntityRendererProvider.Context) ctx))}.
     * Tem prioridade sobre o renderer automatico.
     */
    public AnimalEntryBuilder<T> renderer(AnimalRendererFactory factory) { this.customRenderer = factory; return this; }
    /** Raio base da sombra do ADULTO (padrao: largura da hitbox / 2). */
    public AnimalEntryBuilder<T> shadow(float radius) { this.shadow = radius; return this; }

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

        DeferredItem<AnimalSpawnEggItem> egg = null;
        if (hasEgg) {
            egg = registrar.items().register(name + "_spawn_egg",
                    () -> new AnimalSpawnEggItem(type, eggPrimary, eggSecondary, new Item.Properties()));
        }

        DeferredItem<AnimalDnaItem> dna = null;
        int dnaTint = dnaColor >= 0 ? dnaColor : (hasEgg ? eggPrimary : 0xFFFFFF);
        if (hasDna) {
            dna = registrar.items().register(name + "_dna",
                    () -> new AnimalDnaItem(type, new Item.Properties().stacksTo(16)));
        }

        DeferredItem<AnimalRemainsItem> remains = null;
        if (hasRemains) {
            remains = registrar.items().register(name + "_remains",
                    () -> new AnimalRemainsItem(type, new Item.Properties().stacksTo(16)));
        }

        AnimalEntry<T> entry = new AnimalEntry<>(id, type, egg, dna, dnaTint, remains, remainsColor,
                attributes, placementType, heightmap, spawnRules, autoRenderer, shadow >= 0F ? shadow : width * 0.5F, customRenderer);
        registrar.track(entry);
        return entry;
    }
}
