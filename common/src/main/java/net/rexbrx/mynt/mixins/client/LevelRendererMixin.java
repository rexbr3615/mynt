package net.rexbrx.mynt.mixins.client;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.rexbrx.mynt.geckolib.util.helper.LevelRendererGeckoLibAccess;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.rexbrx.mynt.geckolib.loading.math.MathParser;
import net.rexbrx.mynt.geckolib.loading.math.MolangQueries;

/**
 * Capture pre-render data for Molang queries
 */
@Mixin(LevelRenderer.class)
public class LevelRendererMixin implements LevelRendererGeckoLibAccess {
    @Shadow
    private int renderedEntities;
    @Unique
    private boolean geckolib$renderingWorld = false;

    @Override
    public boolean geckolib$isRenderingInWorld() {
        return this.geckolib$renderingWorld;
    }

    @Inject(method = "renderLevel", at = @At(value = "HEAD"))
    public void geckolib$captureRenderedEntities(DeltaTracker deltaTracker, boolean renderBlockOutline, Camera camera, GameRenderer gameRenderer, LightTexture lightTexture, Matrix4f frustumMatrix, Matrix4f projectionMatrix, CallbackInfo ci) {
        final int renderedEntityCount = this.renderedEntities;

        MathParser.setVariable(MolangQueries.ACTOR_COUNT, () -> renderedEntityCount);

        this.geckolib$renderingWorld = true;
    }

    @Inject(method = "renderLevel", at = @At(value = "RETURN"))
    public void geckolib$markWorldRenderEnd(DeltaTracker deltaTracker, boolean renderBlockOutline, Camera camera, GameRenderer gameRenderer, LightTexture lightTexture, Matrix4f frustumMatrix, Matrix4f projectionMatrix, CallbackInfo ci) {
        this.geckolib$renderingWorld = false;
    }
}