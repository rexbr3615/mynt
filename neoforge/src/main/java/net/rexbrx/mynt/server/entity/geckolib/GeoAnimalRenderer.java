package net.rexbrx.mynt.server.entity.geckolib;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.rexbrx.mynt.server.entity.core.AnimalBase;
import net.rexbrx.mynt.geckolib.animatable.GeoEntity;
import net.rexbrx.mynt.geckolib.model.DefaultedEntityGeoModel;
import net.rexbrx.mynt.geckolib.model.GeoModel;
import net.rexbrx.mynt.geckolib.renderer.GeoEntityRenderer;

/**
 * Renderer GeckoLib para {@link AnimalBase}. Assets (convencao "defaulted" do GeckoLib):
 * <pre>
 *   assets/&lt;ns&gt;/geometry/entity/&lt;nome&gt;.geo.json
 *   assets/&lt;ns&gt;/animations/entity/&lt;nome&gt;.animation.json
 *   assets/&lt;ns&gt;/textures/entity/&lt;nome&gt;.png            (variante 0)
 *   assets/&lt;ns&gt;/textures/entity/&lt;nome&gt;_&lt;n&gt;.png      (variantes 1..n-1, se variants(n) &gt; 1)
 * </pre>
 * Somente CLIENT. Registre via {@link GeoAnimalClient#register}.
 */
public class GeoAnimalRenderer<T extends AnimalBase & GeoEntity> extends GeoEntityRenderer<T> {

    public GeoAnimalRenderer(EntityRendererProvider.Context context, ResourceLocation assetPath) {
        super(context, new DefaultedEntityGeoModel<>(assetPath));
    }

    public GeoAnimalRenderer(EntityRendererProvider.Context context, GeoModel<T> model) {
        super(context, model);
    }

    public GeoAnimalRenderer<T> withShadow(float radius) {
        this.shadowRadius = radius;
        return this;
    }

    @Override
    public ResourceLocation getTextureLocation(T animal) {
        ResourceLocation base = super.getTextureLocation(animal);
        int variant = animal.getVariant();
        if (variant <= 0 || animal.getSpec().variantCount() <= 1) return base;

        String path = base.getPath();
        if (!path.endsWith(".png")) return base;
        return base.withPath(path.substring(0, path.length() - 4) + "_" + variant + ".png");
    }
}
