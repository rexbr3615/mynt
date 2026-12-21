package net.rexbrx.mynt.server.entity.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.EntityType;
import net.rexbrx.mynt.server.entity.core.*;

/**
 * Somente CLIENT. Escolhe a primeira textura candidata que EXISTE (com cache; invalidado em F3+T).
 * Se nenhuma existir devolve a ultima (adult_<species>_<gender>.png), que aparece como textura faltando.
 *
 * Uso no seu model: {@code return AnimalTextureCache.resolve(entity);}
 */
public final class AnimalTextureCache {
    private record Key(EntityType<?> type, AgeStage age, AnimalSex sex, int variant, CarcassStage carcass) {}

    private static final Map<Key, ResourceLocation> RESOLVED = new HashMap<>();
    private static final Map<ResourceLocation, Boolean> EXISTS = new HashMap<>();
    private static ResourceManager lastManager;

    private AnimalTextureCache() {}

    public static ResourceLocation resolve(AnimalBase animal) {
        ResourceManager rm = Minecraft.getInstance().getResourceManager();
        if (rm != lastManager) {
            RESOLVED.clear();
            EXISTS.clear();
            lastManager = rm;
        }
        Key key = new Key(animal.getType(), animal.getAgeStage(), animal.getSex(), animal.getVariant(),
                animal.getCarcassStage());
        ResourceLocation cached = RESOLVED.get(key);
        if (cached != null) return cached;

        List<ResourceLocation> candidates = AnimalTextures.candidates(animal);
        ResourceLocation chosen = candidates.get(candidates.size() - 1);
        for (ResourceLocation rl : candidates) {
            if (EXISTS.computeIfAbsent(rl, r -> rm.getResource(r).isPresent())) {
                chosen = rl;
                break;
            }
        }
        RESOLVED.put(key, chosen);
        return chosen;
    }
}
