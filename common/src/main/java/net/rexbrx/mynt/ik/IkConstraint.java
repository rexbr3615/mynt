package net.rexbrx.mynt.ik;

import net.minecraft.util.Mth;
import net.rexbrx.mynt.geckolib.animation.state.BoneSnapshot;
import net.rexbrx.mynt.geckolib.cache.object.GeoBone;

/** Limites em graus, relativos à pose padrão do osso. Usam o sinal interno do GeckoLib. */
public record IkConstraint(String bone, float minX, float maxX, float minY, float maxY, float minZ, float maxZ) {

    public static IkConstraint limit(String bone, float minX, float maxX, float minY, float maxY, float minZ, float maxZ) {
        return new IkConstraint(bone, minX, maxX, minY, maxY, minZ, maxZ);
    }

    /** Joelhos e cotovelos: eixo X livre, Y e Z presos. */
    public static IkConstraint hingeX(String bone, float min, float max) {
        return new IkConstraint(bone, min, max, 0, 0, 0, 0);
    }

    public void apply(GeoBone b) {
        BoneSnapshot init = b.getInitialSnapshot();

        b.setRotX(init.getRotX() + clamp(b.getRotX() - init.getRotX(), minX, maxX));
        b.setRotY(init.getRotY() + clamp(b.getRotY() - init.getRotY(), minY, maxY));
        b.setRotZ(init.getRotZ() + clamp(b.getRotZ() - init.getRotZ(), minZ, maxZ));
    }

    private static float clamp(float delta, float minDeg, float maxDeg) {
        float wrapped = (float) Math.atan2(Math.sin(delta), Math.cos(delta));   // [-pi, pi]

        return Mth.clamp(wrapped, (float) Math.toRadians(minDeg), (float) Math.toRadians(maxDeg));
    }
}
