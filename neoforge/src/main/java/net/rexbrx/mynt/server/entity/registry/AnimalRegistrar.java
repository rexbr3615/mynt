package net.rexbrx.mynt.server.entity.registry;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.rexbrx.mynt.server.entity.core.AnimalBase;

/**
 * Ponto unico de registro para o seu mod. Cuida de: EntityType, ovo de spawn (+ aba criativa),
 * atributos, spawn placement e sons.
 *
 * <pre>{@code
 * public static final AnimalRegistrar REG = AnimalRegistrar.create("mymod");
 * public static final AnimalEntry<Deer> DEER = REG.animal("deer", Deer::new)
 *         .size(0.9F, 1.4F)
 *         .attributes(AnimalAttributeBuilder.prey().health(14))
 *         .spawnEgg(0x8B5A2B, 0xE8D5B0)
 *         .build();
 * // no construtor do mod: REG.register(modBus);
 * }</pre>
 */
public final class AnimalRegistrar {
    private final String modId;
    private final DeferredRegister<EntityType<?>> entityTypes;
    private final DeferredRegister.Items items;
    private final DeferredRegister<SoundEvent> sounds;
    private final List<AnimalEntry<?>> entries = new ArrayList<>();

    private AnimalRegistrar(String modId) {
        this.modId = modId;
        this.entityTypes = DeferredRegister.create(Registries.ENTITY_TYPE, modId);
        this.items = DeferredRegister.createItems(modId);
        this.sounds = DeferredRegister.create(Registries.SOUND_EVENT, modId);
    }

    public static AnimalRegistrar create(String modId) {
        return new AnimalRegistrar(modId);
    }

    /** Chame uma vez no construtor do mod, DEPOIS de declarar todas as entradas. */
    public void register(IEventBus modBus) {
        entityTypes.register(modBus);
        items.register(modBus);
        sounds.register(modBus);
        modBus.addListener(this::onAttributes);
        modBus.addListener(this::onSpawnPlacements);
        modBus.addListener(this::onCreativeTab);
    }

    // ------------------------------------------------------------ entradas

    public <T extends AnimalBase> AnimalEntryBuilder<T> animal(String name, EntityType.EntityFactory<T> factory) {
        return new AnimalEntryBuilder<>(this, name, factory);
    }

    public DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        ResourceLocation id = id(name);
        return sounds.register(name, () -> SoundEvent.createVariableRangeEvent(id));
    }

    public <I extends Item> DeferredItem<I> item(String name, Supplier<? extends I> factory) {
        return items.register(name, factory);
    }

    // ------------------------------------------------------------ helpers

    public ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(modId, path);
    }

    public TagKey<EntityType<?>> entityTag(String path) {
        return TagKey.create(Registries.ENTITY_TYPE, id(path));
    }

    public TagKey<Item> itemTag(String path) {
        return TagKey.create(Registries.ITEM, id(path));
    }

    public String modId() { return modId; }

    // ------------------------------------------------------------ internos (usados pelo builder)

    DeferredRegister<EntityType<?>> entityTypes() { return entityTypes; }

    DeferredRegister.Items items() { return items; }

    void track(AnimalEntry<?> entry) { entries.add(entry); }

    // ------------------------------------------------------------ eventos

    private void onAttributes(EntityAttributeCreationEvent event) {
        entries.forEach(e -> e.onAttributes(event));
    }

    private void onSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        entries.forEach(e -> e.onSpawnPlacements(event));
    }

    private void onCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            entries.forEach(e -> {
                if (e.spawnEgg() != null) event.accept(e.spawnEgg());
            });
        }
    }
}
