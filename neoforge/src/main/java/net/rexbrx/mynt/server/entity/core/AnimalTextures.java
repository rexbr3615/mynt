package net.rexbrx.mynt.server.entity.core;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

/**
 * Monta os nomes de textura (sem tocar em cliente/GeckoLib - serve tambem para o seu fork).
 *
 * Padrao: {@code <age>_<species>_<gender>[_<variante>][_<carcaca>].png}
 * Ordem de tentativa (a 1a que existir vence), para fase F (propria) e depois ADULT:
 * <pre>
 *   F_species_gender_variante_decayed  ->  F_species_gender_decayed
 *   F_species_gender_variante          ->  F_species_gender
 * </pre>
 * Use {@code AnimalTextureCache.resolve} (client) para escolher a primeira que existe.
 */
public final class AnimalTextures {
    private AnimalTextures() {}

    public static String speciesName(AnimalBase animal) {
        String s = animal.getSpec().texture().species();
        return s != null ? s : BuiltInRegistries.ENTITY_TYPE.getKey(animal.getType()).getPath();
    }

    public static List<ResourceLocation> candidates(AnimalBase animal) {
        AnimalSpec spec = animal.getSpec();
        ResourceLocation typeId = BuiltInRegistries.ENTITY_TYPE.getKey(animal.getType());
        String species = speciesName(animal);
        String folder = spec.texture().folder().replace("{species}", species);
        String gender = animal.getSex() == AnimalSex.MALE ? "male" : "female";
        String variant = animal.getVariantName();
        String carcass = switch (animal.getCarcassStage()) {
            case DECAYING -> "_decayed";
            case BONES -> "_bones";
            default -> "";
        };

        AgeStage stage = animal.getAgeStage();
        List<String> ages = new ArrayList<>(2);
        if (stage != AgeStage.ADULT && spec.ageStages().hasOwnTexture(stage)) ages.add(stage.fileName());
        ages.add(AgeStage.ADULT.fileName());

        List<ResourceLocation> out = new ArrayList<>();
        for (String age : ages) {
            for (String c : carcass.isEmpty() ? new String[] {""} : new String[] {carcass, ""}) {
                for (String v : variant.isEmpty() ? new String[] {""} : new String[] {"_" + variant, ""}) {
                    out.add(ResourceLocation.fromNamespaceAndPath(typeId.getNamespace(),
                            folder + age + "_" + species + "_" + gender + v + c + ".png"));
                }
            }
        }
        return out;
    }
}
