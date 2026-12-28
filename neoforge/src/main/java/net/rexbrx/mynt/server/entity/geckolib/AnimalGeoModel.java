package net.rexbrx.mynt.server.entity.geckolib;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.rexbrx.mynt.geckolib.animatable.GeoEntity;
import net.rexbrx.mynt.geckolib.animation.AnimationState;
import net.rexbrx.mynt.geckolib.model.DefaultedEntityGeoModel;
import net.rexbrx.mynt.server.entity.client.AnimalTextureCache;
import net.rexbrx.mynt.server.entity.client.BlinkAnimation;
import net.rexbrx.mynt.server.entity.core.*;

import java.util.ArrayList;
import java.util.List;
/**
 * Modelo "defaulted" do GeckoLib (geometry/animations por convencao) com TEXTURA propria:
 * {@code <age>_<species>_<gender>[_<variante>].png}, fase de vida, genero, variante e carcaca,
 * com fallback para a textura adulta (ver {@link AnimalTextures}).
 *
 * Geometria/animacao continuam em {@code geometry/entity/<nome>.geo.json} e
 * {@code animations/entity/<nome>.animation.json} (assetSubpath).
 */
/**
 * Modelo "defaulted" do GeckoLib (geometry/animations por convencao) com:
 * <ul>
 *   <li><b>textura</b> {@code <age>_<species>_<gender>[_<variante>].png} (ver AnimalTextures);</li>
 *   <li><b>piscada</b> do osso de olho (padrao "eye", ver {@code AnimalSpec.Builder#blink});</li>
 *   <li><b>cauda procedural</b> (corrente de ossos por nome) e <b>inclinacao do corpo</b> de aquaticos/voadores
 *       (ver {@code AnimalSpec.Builder#tailBones} / {@code bodyPitch}).</li>
 * </ul>
 * Tudo roda em {@code setCustomAnimations}, DEPOIS das animacoes do GeckoLib, somando por cima delas.
 * Os ossos sao manipulados com {@code var} de proposito: o pacote de CoreGeoBone mudou entre versoes do GeckoLib.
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

    @Override
    public void setCustomAnimations(T animal, long instanceId, AnimationState<T> state) {
        super.setCustomAnimations(animal, instanceId, state);
        float partial = state.getPartialTick();
        applyProcedural(animal, partial);
        applyBlink(animal, instanceId, partial);
    }

    // ------------------------------------------------------------------ cauda + inclinacao

    private void applyProcedural(T animal, float partial) {
        ProceduralTurn turn = animal.getProcedural();
        if (turn == null) return;

        AnimalSpec spec = animal.getSpec();
        ProceduralSpec p = spec.procedural();
        boolean pitch = spec.bodyPitchEnabled();

        List<String> names = new ArrayList<>();
        List<float[]> rotations = new ArrayList<>();      // {xRot, yRot} em graus
        if (pitch) {
            names.add(p.pitchBone());
            rotations.add(new float[] {turn.getBodyXRot(partial), 0.0F});
        }
        int n = p.tailBones().size();
        for (int i = 0; i < n; i++) {                     // cada osso recebe a FATIA [i/n, (i+1)/n] da curva
            float start = (float) i / n;
            float end = (float) (i + 1) / n;
            float x = pitch ? turn.getTailXRot(end, partial) - turn.getTailXRot(start, partial) : 0.0F;
            float y = turn.getTailYRot(end, partial) - turn.getTailYRot(start, partial);
            names.add(p.tailBones().get(i));
            rotations.add(new float[] {x, y});
        }

        for (int k = 0; k < names.size(); k++) {
            float x = rotations.get(k)[0];
            float y = rotations.get(k)[1];
            if (x == 0.0F && y == 0.0F) continue;
            var bone = getAnimationProcessor().getBone(names.get(k));
            if (bone == null) continue;
            if (!bone.hasRotationChanged()) {
                // osso sem animacao neste frame: parte do valor do modelo, nao do frame anterior (evita acumular)
                var initial = bone.getInitialSnapshot();
                bone.setRotX(initial.getRotX());
                bone.setRotY(initial.getRotY());
                bone.setRotZ(initial.getRotZ());
            }
            bone.setRotX(bone.getRotX() - x * Mth.DEG_TO_RAD);
            bone.setRotY(bone.getRotY() - y * Mth.DEG_TO_RAD);
            bone.markRotationAsChanged();
        }
    }

    // ------------------------------------------------------------------ piscada

    private void applyBlink(T animal, long instanceId, float partial) {
        BlinkSpec blink = animal.getSpec().blink();
        if (!blink.enabled()) return;
        var eye = getAnimationProcessor().getBone(blink.bone());
        if (eye == null) return;                           // modelo sem olho: ignora
        if (animal.isAnimalAsleep() || animal.isCarcass()) {
            eye.setScaleY(BlinkAnimation.CLOSED_SCALE_Y);
        } else {
            double seconds = (animal.tickCount + partial) / 20.0D;
            eye.setScaleY(BlinkAnimation.getScaleY(seconds, instanceId, blink.intervalSeconds()));
        }
    }
}

