package net.rexbrx.mynt.server.entity.geckolib;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.rexbrx.mynt.geckolib.cache.object.BakedGeoModel;
import net.rexbrx.mynt.server.entity.client.CarcassPose;
import net.rexbrx.mynt.server.entity.core.AnimalBase;
import net.rexbrx.mynt.geckolib.animatable.GeoEntity;
import net.rexbrx.mynt.geckolib.model.DefaultedEntityGeoModel;
import net.rexbrx.mynt.geckolib.model.GeoModel;
import net.rexbrx.mynt.geckolib.renderer.GeoEntityRenderer;
import net.rexbrx.mynt.server.entity.core.CarcassStage;

/**
 * Renderer GeckoLib para {@link AnimalBase}.
 * <pre>
 *   assets/&lt;ns&gt;/geometry/entity/&lt;nome&gt;.geo.json
 *   assets/&lt;ns&gt;/animations/entity/&lt;nome&gt;.animation.json
 *   assets/&lt;ns&gt;/textures/entity/&lt;especie&gt;/&lt;age&gt;_&lt;especie&gt;_&lt;gender&gt;[_&lt;variante&gt;].png   (ver TextureSpec)
 * </pre>
 * Tamanho: o GeckoLib ja aplica {@code getScale()} (tamanhoAtual/tamanhoFinal x SCALE); aqui multiplicamos
 * pela escala do MODELO ({@code getModelScale()} = tamanho final, igual ao PreludeRenderer).
 * Se o filhote aparecer do tamanho adulto na sua versao do GeckoLib, sobrescreva
 * {@link #appliesNativeScale()} retornando {@code false}.
 */
public class GeoAnimalRenderer<T extends AnimalBase & GeoEntity> extends GeoEntityRenderer<T> {
    private float baseShadow = 0.5F;

    public GeoAnimalRenderer(EntityRendererProvider.Context context, ResourceLocation assetPath) {
        super(context, new AnimalGeoModel<T>(assetPath));
    }

    public GeoAnimalRenderer(EntityRendererProvider.Context context, GeoModel<T> model) {
        super(context, model);
    }

    /** Raio de sombra do ADULTO; escala com o crescimento. */
    public GeoAnimalRenderer<T> withShadow(float radius) {
        this.baseShadow = radius;
        this.shadowRadius = radius;
        return this;
    }

    /**
     * O GeckoLib (4.7+) ja multiplica pelo {@code getScale()} da entidade? Padrao: sim.
     * Se retornar false, esta classe aplica {@code getScale()} sozinha.
     */
    protected boolean appliesNativeScale() { return true; }

    @Override
    public void preRender(PoseStack poseStack, T animal, BakedGeoModel model, MultiBufferSource bufferSource,
                          VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight,
                          int packedOverlay, int colour) {
        float scale = animal.getModelScale();
        if (!appliesNativeScale()) scale *= animal.getScale();
        if (scale != 1.0F) poseStack.scale(scale, scale, scale);

        this.shadowRadius = baseShadow * animal.getScale();
        super.preRender(poseStack, animal, model, bufferSource, buffer, isReRender, partialTick, packedLight,
                packedOverlay, colour);
    }

    @Override
    protected void applyRotations(T animal, PoseStack poseStack, float ageInTicks, float rotationYaw,
                                  float partialTick, float nativeScale) {
        super.applyRotations(animal, poseStack, ageInTicks, rotationYaw, partialTick, nativeScale);
        CarcassPose.apply(poseStack, animal, partialTick);
    }
}
