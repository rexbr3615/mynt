package net.rexbrx.mynt.ik;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.rexbrx.mynt.geckolib.cache.object.GeoBone;
import net.rexbrx.mynt.geckolib.model.GeoModel;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class IkChain<T extends Entity> {
    private static final double MAX_DISTANCE = 48.0;
    // Só o thread de render usa estes
    private static final Matrix4f M = new Matrix4f();
    private static final Matrix4f TMP = new Matrix4f();

    private final String[] names;
    private final Vector3f effectorOffset;   // espaço de render (X já espelhado)
    private final Vector3f pole;
    private final IkTarget<T> target;
    private final IkConstraint[] constraints;
    private final int ccdIterations;         // 0 = two-bone quando há 2 ou 3 ossos
    private final float ccdTolerance;
    private final float weight;

    private IkChain(Builder<T> b) {
        this.names = b.bones;
        this.effectorOffset = b.effector;
        this.pole = b.pole;
        this.target = b.target;
        this.constraints = b.constraints.toArray(new IkConstraint[0]);
        this.ccdIterations = b.ccdIterations;
        this.ccdTolerance = b.ccdTolerance;
        this.weight = b.weight;
    }

    public static <T extends Entity> Builder<T> builder(String... bones) {
        return new Builder<>(bones);
    }

    /** Chame no final do setCustomAnimations do modelo. */
    @SafeVarargs
    public static <T extends Entity> void solveAll(GeoModel<?> model, T entity, float partialTick, IkChain<T>... chains) {
        Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();

        if (entity.distanceToSqr(cam) > MAX_DISTANCE * MAX_DISTANCE)
            return;

        for (IkChain<T> chain : chains)
            chain.solve(model, entity, partialTick);
    }

    public void solve(GeoModel<?> model, T entity, float partialTick) {
        GeoBone[] bones = new GeoBone[names.length];

        for (int i = 0; i < names.length; i++) {
            bones[i] = model.getAnimationProcessor().getBone(names[i]);

            if (bones[i] == null)
                return;      // osso ausente: a cadeia é ignorada
        }

        Vector3f effector = effector(bones, new Vector3f());
        Vector3f targetPos = new Vector3f();

        if (!target.compute(entity, partialTick, effector, targetPos))
            return;

        float[] original = new float[bones.length * 3];

        for (int i = 0; i < bones.length; i++) {
            original[i * 3] = bones[i].getRotX();
            original[i * 3 + 1] = bones[i].getRotY();
            original[i * 3 + 2] = bones[i].getRotZ();
        }

        if (ccdIterations == 0 && (bones.length == 2 || bones.length == 3))
            twoBone(bones, targetPos);
        else
            ccd(bones, targetPos);

        if (weight < 1f) {
            for (int i = 0; i < bones.length; i++) {
                bones[i].setRotX(blend(original[i * 3], bones[i].getRotX()));
                bones[i].setRotY(blend(original[i * 3 + 1], bones[i].getRotY()));
                bones[i].setRotZ(blend(original[i * 3 + 2], bones[i].getRotZ()));
            }
        }
    }

    private float blend(float from, float to) {
        float diff = (float) Math.atan2(Math.sin(to - from), Math.cos(to - from));

        return from + diff * weight;
    }

    // ---- solvers --------------------------------------------------------------
    private void twoBone(GeoBone[] b, Vector3f target) {
        Vector3f a = joint(b[0], new Vector3f());
        Vector3f k = joint(b[1], new Vector3f());
        Vector3f e = effector(b, new Vector3f());

        float l1 = a.distance(k);
        float l2 = k.distance(e);

        if (l1 < 1e-4f || l2 < 1e-4f)
            return;

        Vector3f toTarget = new Vector3f(target).sub(a);
        float dist = toTarget.length();

        if (dist < 1e-4f)
            return;

        // se o alvo está longe demais, o membro estica e aponta para ele
        float d = Mth.clamp(dist, Math.abs(l1 - l2) + 1e-3f, l1 + l2 - 1e-3f);
        Vector3f dir = toTarget.div(dist);
        Vector3f reach = new Vector3f(dir).mul(d).add(a);

        // a junta do meio dobra para o mesmo lado em que a animação a dobrou
        Vector3f ae = new Vector3f(e).sub(a).normalize();
        Vector3f ak = new Vector3f(k).sub(a);
        Vector3f bend = new Vector3f(ak).fma(-ak.dot(ae), ae);

        if (bend.lengthSquared() < 1e-4f)
            bend.set(pole);              // perna totalmente esticada: usa o pole

        bend.fma(-bend.dot(dir), dir);

        if (bend.lengthSquared() < 1e-6f)
            return;

        bend.normalize();

        float cosA = Mth.clamp((l1 * l1 + d * d - l2 * l2) / (2f * l1 * d), -1f, 1f);
        float sinA = (float) Math.sqrt(1f - cosA * cosA);
        Vector3f newKnee = new Vector3f(dir).mul(l1 * cosA).fma(l1 * sinA, bend).add(a);

        aim(b, 0, k, newKnee);
        aim(b, 1, effector(b, new Vector3f()), reach);
    }

    private void ccd(GeoBone[] b, Vector3f target) {
        int iterations = ccdIterations > 0 ? ccdIterations : 10;
        float tol = ccdTolerance > 0 ? ccdTolerance : 0.25f;

        for (int it = 0; it < iterations; it++) {
            for (int i = b.length - 1; i >= 0; i--)
                aim(b, i, effector(b, new Vector3f()), target);

            if (effector(b, new Vector3f()).distance(target) <= tol)
                break;
        }
    }

    /** Gira o osso i em torno da sua junta para que "tip" aponte para "target". */
    private void aim(GeoBone[] chain, int i, Vector3f tip, Vector3f target) {
        GeoBone bone = chain[i];
        Vector3f joint = joint(bone, new Vector3f());
        Vector3f from = new Vector3f(tip).sub(joint);
        Vector3f to = new Vector3f(target).sub(joint);

        if (from.lengthSquared() < 1e-6f || to.lengthSquared() < 1e-6f)
            return;

        Quaternionf delta = new Quaternionf().rotationTo(from.normalize(), to.normalize());
        Quaternionf parentRot = new Quaternionf();
        GeoBone parent = bone.getParent();

        if (parent != null)
            world(parent, M).getNormalizedRotation(parentRot);

        Quaternionf local = new Quaternionf().rotateZ(bone.getRotZ()).rotateY(bone.getRotY()).rotateX(bone.getRotX());
        // nova rotação total = delta * parentRot * local
        Quaternionf result = new Quaternionf(parentRot).conjugate().mul(delta).mul(parentRot).mul(local);

        setEuler(bone, result);

        for (IkConstraint c : constraints)
            if (c.bone().equals(names[i]))
                c.apply(bone);
    }

    // ---- cinemática direta (espelha RenderUtils.prepMatrixForBone) --------------
    private static void local(GeoBone b, Matrix4f out) {
        out.translation(-b.getPosX(), b.getPosY(), b.getPosZ())
                .translate(b.getPivotX(), b.getPivotY(), b.getPivotZ())
                .rotateZ(b.getRotZ()).rotateY(b.getRotY()).rotateX(b.getRotX())
                .scale(b.getScaleX(), b.getScaleY(), b.getScaleZ())
                .translate(-b.getPivotX(), -b.getPivotY(), -b.getPivotZ());
    }

    /** Matriz do osso no espaço de render, em pixels, incluindo todos os ancestrais. */
    private static Matrix4f world(GeoBone b, Matrix4f out) {
        GeoBone parent = b.getParent();

        if (parent == null) {
            local(b, out);
        } else {
            world(parent, out);
            local(b, TMP);
            out.mul(TMP);
        }

        return out;
    }

    private static Vector3f joint(GeoBone b, Vector3f out) {
        out.set(b.getPivotX(), b.getPivotY(), b.getPivotZ());
        return world(b, M).transformPosition(out);
    }

    private Vector3f effector(GeoBone[] chain, Vector3f out) {
        GeoBone last = chain[chain.length - 1];

        out.set(last.getPivotX() + effectorOffset.x, last.getPivotY() + effectorOffset.y, last.getPivotZ() + effectorOffset.z);
        return world(last, M).transformPosition(out);
    }

    /** Euler na ordem usada pelo render: R = Rz * Ry * Rx. */
    private static void setEuler(GeoBone b, Quaternionf q) {
        Matrix3f m = new Matrix3f().set(q);      // m.get(coluna, linha)
        float m20 = m.get(0, 2);
        float x, z;
        float y = (float) -Math.asin(Mth.clamp(m20, -1f, 1f));

        if (Math.abs(m20) < 0.99999f) {
            x = (float) Math.atan2(m.get(1, 2), m.get(2, 2));
            z = (float) Math.atan2(m.get(0, 1), m.get(0, 0));
        } else {
            z = 0f;
            x = (float) Math.atan2(-m.get(2, 1), m.get(1, 1));
        }

        b.setRotX(x);
        b.setRotY(y);
        b.setRotZ(z);
    }

    // ---- builder ----------------------------------------------------------------
    public static final class Builder<T extends Entity> {
        private final String[] bones;
        private final Vector3f effector = new Vector3f();
        private final Vector3f pole = new Vector3f(0, 0, -1);
        private final List<IkConstraint> constraints = new ArrayList<>();
        private IkTarget<T> target;
        private int ccdIterations = 0;
        private float ccdTolerance = 0f;
        private float weight = 1f;

        private Builder(String[] bones) {
            this.bones = bones;
        }

        /** Pixels do Blockbench a partir do pivô do último osso. */
        public Builder<T> effector(float x, float y, float z) { effector.set(-x, y, z); return this; }

        /** Direção para onde a junta do meio aponta quando o membro está reto (eixos do Blockbench). */
        public Builder<T> pole(float x, float y, float z) { pole.set(-x, y, z); return this; }

        public Builder<T> target(IkTarget<T> target) { this.target = target; return this; }
        public Builder<T> ccd(int iterations, float tolerance) { ccdIterations = iterations; ccdTolerance = tolerance; return this; }
        public Builder<T> constraint(IkConstraint... c) { constraints.addAll(Arrays.asList(c)); return this; }
        public Builder<T> weight(float w) { weight = Mth.clamp(w, 0f, 1f); return this; }

        public IkChain<T> build() {
            if (target == null || bones.length < 2)
                throw new IllegalStateException("IkChain needs at least 2 bones and a target");

            return new IkChain<>(this);
        }
    }
}
