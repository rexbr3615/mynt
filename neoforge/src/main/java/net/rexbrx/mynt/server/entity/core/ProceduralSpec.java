package net.rexbrx.mynt.server.entity.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.annotation.Nullable;

/**
 * Animacao PROCEDURAL do modelo (cliente), portada do "ProceduralTurnAnimation" do Fossils &amp; Archeology:
 * <ul>
 *   <li><b>Cauda:</b> uma corrente de ossos (nomes definidos por voce, da base para a ponta) que se arrasta
 *       atras do corpo nas curvas (yaw) e ao mudar de inclinacao (pitch);</li>
 *   <li><b>Inclinacao do corpo:</b> aquaticos nadando e voadores voando inclinam o modelo para cima/para baixo
 *       (osso {@code pitchBone}).</li>
 * </ul>
 *
 * @param tailBones        ossos da cauda, base -> ponta (ex.: "tail1".."tail16"); vazio = sem cauda procedural
 * @param pitchBone        osso que inclina o corpo inteiro (padrao "root"; ajuste o pivot dele ao centro do corpo)
 * @param bodyPitch        null = automatico (liga para WATER, AMPHIBIOUS e FLYING); true/false forca
 * @param tailLag          0..1: quao rapido cada segmento alcanca o anterior por tick (menor = mais mole)
 * @param tailMaxSegmentAngle graus maximos entre segmentos
 * @param segments         segmentos simulados (independente do numero de ossos, que sao mapeados na curva)
 * @param tailIntensity    multiplicador da curva (negativo inverte o sentido)
 * @param maxBodyPitch     inclinacao maxima do corpo em graus
 * @param pitchSpeed       graus/tick com que a inclinacao acompanha o alvo
 */
public record ProceduralSpec(List<String> tailBones, String pitchBone, @Nullable Boolean bodyPitch,
                             float tailLag, float tailMaxSegmentAngle, int segments, float tailIntensity,
                             float maxBodyPitch, float pitchSpeed) {

    public ProceduralSpec {
        tailBones = List.copyOf(tailBones);
        segments = Math.max(1, segments);
    }

    public static ProceduralSpec defaults() {
        return new ProceduralSpec(List.of(), "root", null, 0.4F, 15.0F, 4, 1.0F, 60.0F, 8.0F);
    }

    public boolean hasTail() { return !tailBones.isEmpty(); }

    public ProceduralSpec withTailBones(String... names) {
        return new ProceduralSpec(Arrays.asList(names), pitchBone, bodyPitch, tailLag, tailMaxSegmentAngle, segments,
                tailIntensity, maxBodyPitch, pitchSpeed);
    }

    /** {@code withNumberedTail("tail", 16)} = tail1, tail2 ... tail16. */
    public ProceduralSpec withNumberedTail(String prefix, int count) {
        List<String> names = new ArrayList<>();
        for (int i = 1; i <= count; i++) names.add(prefix + i);
        return withTailBones(names.toArray(new String[0]));
    }

    public ProceduralSpec withPitchBone(String bone) {
        return new ProceduralSpec(tailBones, bone, bodyPitch, tailLag, tailMaxSegmentAngle, segments, tailIntensity, maxBodyPitch, pitchSpeed);
    }

    public ProceduralSpec withBodyPitch(boolean value) {
        return new ProceduralSpec(tailBones, pitchBone, value, tailLag, tailMaxSegmentAngle, segments, tailIntensity, maxBodyPitch, pitchSpeed);
    }

    public ProceduralSpec withTailTuning(float lag, float maxSegmentAngle) {
        return new ProceduralSpec(tailBones, pitchBone, bodyPitch, lag, maxSegmentAngle, segments, tailIntensity, maxBodyPitch, pitchSpeed);
    }

    public ProceduralSpec withTailIntensity(float intensity) {
        return new ProceduralSpec(tailBones, pitchBone, bodyPitch, tailLag, tailMaxSegmentAngle, segments, intensity, maxBodyPitch, pitchSpeed);
    }

    public ProceduralSpec withPitchTuning(float maxBodyPitch, float pitchSpeed) {
        return new ProceduralSpec(tailBones, pitchBone, bodyPitch, tailLag, tailMaxSegmentAngle, segments, tailIntensity, maxBodyPitch, pitchSpeed);
    }
}
