package net.rexbrx.mynt.server.entity.geckolib;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.rexbrx.mynt.server.entity.client.CarcassPose;
import net.rexbrx.mynt.server.entity.core.AnimalBase;
import net.rexbrx.mynt.geckolib.animatable.GeoEntity;
import net.rexbrx.mynt.geckolib.model.DefaultedEntityGeoModel;
import net.rexbrx.mynt.geckolib.model.GeoModel;
import net.rexbrx.mynt.geckolib.renderer.GeoEntityRenderer;
import net.rexbrx.mynt.server.entity.core.CarcassStage;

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
    protected void applyRotations(T animal, PoseStack poseStack, float ageInTicks, float rotationYaw,
                                  float partialTick, float nativeScale) {
        super.applyRotations(animal, poseStack, ageInTicks, rotationYaw, partialTick, nativeScale);
        CarcassPose.apply(poseStack, animal, partialTick);
    }

    /**
     * Textura: {@code nome.png}, variante {@code nome_N.png} e, em carcacas,
     * sufixo {@code _decayed} (DECAYING) ou {@code _bones} (BONES) - ex.: {@code nome_decayed.png}.
     * (Se o arquivo do estagio nao existir, crie-o ou sobrescreva este metodo.)
     */
    @Override
    public ResourceLocation getTextureLocation(T animal) {
        ResourceLocation base = super.getTextureLocation(animal);
        String path = base.getPath();
        if (!path.endsWith(".png")) return base;
        String stem = path.substring(0, path.length() - 4);

        int variant = animal.getVariant();
        if (variant > 0 && animal.getSpec().variantCount() > 1) stem += "_" + variant;

        CarcassStage stage = animal.getCarcassStage();
        if (stage == CarcassStage.DECAYING) stem += "_decayed";
        else if (stage == CarcassStage.BONES) stem += "_bones";

        return base.withPath(stem + ".png");
    }
}
