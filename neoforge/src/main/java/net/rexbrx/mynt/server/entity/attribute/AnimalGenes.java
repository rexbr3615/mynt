package net.rexbrx.mynt.server.entity.attribute;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.rexbrx.mynt.server.entity.core.AnimalSpec;
import net.rexbrx.mynt.resources.MyntIdentifier;

/**
 * "Genetica" individual: fator multiplicativo por atributo (1.0 = media da especie).
 *
 * <ul>
 *   <li>{@link #roll}: spawn natural -> sorteio triangular dentro de +-spread.</li>
 *   <li>{@link #inherit}: filhote -> media dos pais + mutacao gaussiana, limitado a +-spread.</li>
 *   <li>{@link #apply}: converte os fatores em modificadores permanentes (ADD_MULTIPLIED_BASE).</li>
 * </ul>
 */
public final class AnimalGenes {
    private final Map<ResourceLocation, Double> factors = new LinkedHashMap<>();

    public static AnimalGenes roll(AnimalSpec spec, RandomSource random) {
        AnimalGenes genes = new AnimalGenes();
        spec.geneSpread().forEach((attr, spread) ->
                genes.factors.put(keyOf(attr), 1.0D + (random.nextDouble() + random.nextDouble() - 1.0D) * spread));
        return genes;
    }

    public static AnimalGenes inherit(AnimalSpec spec, AnimalGenes a, AnimalGenes b, RandomSource random) {
        AnimalGenes genes = new AnimalGenes();
        spec.geneSpread().forEach((attr, spread) -> {
            ResourceLocation key = keyOf(attr);
            double mean = (a.factor(key) + b.factor(key)) / 2.0D;
            double child = mean + random.nextGaussian() * spec.mutation();
            genes.factors.put(key, Mth.clamp(child, 1.0D - spread, 1.0D + spread));
        });
        return genes;
    }

    public double factor(ResourceLocation attributeId) {
        return factors.getOrDefault(attributeId, 1.0D);
    }

    public double factor(Holder<Attribute> attribute) {
        return factor(keyOf(attribute));
    }

    public boolean isEmpty() {
        return factors.isEmpty();
    }

    public void apply(LivingEntity entity, AnimalSpec spec) {
        spec.geneSpread().keySet().forEach(attr -> {
            ResourceLocation key = keyOf(attr);
            ResourceLocation modId = MyntIdentifier.fromMyntNamespaceAndPath("gene/" + key.getNamespace() + "/" + key.getPath());
            AnimalAttributeHelper.setMultiplier(entity, attr, modId, factor(key), true);
        });
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        factors.forEach((k, v) -> tag.putDouble(k.toString(), v));
        return tag;
    }

    public static AnimalGenes load(CompoundTag tag) {
        AnimalGenes genes = new AnimalGenes();
        for (String key : tag.getAllKeys()) {
            ResourceLocation id = ResourceLocation.tryParse(key);
            if (id != null) genes.factors.put(id, tag.getDouble(key));
        }
        return genes;
    }

    private static ResourceLocation keyOf(Holder<Attribute> holder) {
        return holder.unwrapKey().map(ResourceKey::location)
                .orElseThrow(() -> new IllegalStateException("Atributo sem chave de registro: " + holder));
    }
}
