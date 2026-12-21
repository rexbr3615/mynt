package net.rexbrx.mynt.server.entity.geckolib;

import net.minecraft.resources.ResourceLocation;
import net.rexbrx.mynt.geckolib.animatable.GeoEntity;
import net.rexbrx.mynt.geckolib.model.DefaultedEntityGeoModel;
import net.rexbrx.mynt.server.entity.client.AnimalTextureCache;
import net.rexbrx.mynt.server.entity.core.AnimalBase;
import net.rexbrx.mynt.server.entity.core.AnimalTextures;
/**
 * Modelo "defaulted" do GeckoLib (geometry/animations por convencao) com TEXTURA propria:
 * {@code <age>_<species>_<gender>[_<variante>].png}, fase de vida, genero, variante e carcaca,
 * com fallback para a textura adulta (ver {@link AnimalTextures}).
 *
 * Geometria/animacao continuam em {@code geometry/entity/<nome>.geo.json} e
 * {@code animations/entity/<nome>.animation.json} (assetSubpath).
 */
public class AnimalGeoModel<T extends AnimalBase & GeoEntity> extends DefaultedEntityGeoModel<T> {

    public AnimalGeoModel(ResourceLocation assetSubpath) {
        super(assetSubpath);
    }

    public AnimalGeoModel(ResourceLocation assetSubpath, boolean turnsHead) {
        super(assetSubpath, turnsHead);
    }

    @Override
    public ResourceLocation getTextureResource(T animal) {
        return AnimalTextureCache.resolve(animal);
    }
}

