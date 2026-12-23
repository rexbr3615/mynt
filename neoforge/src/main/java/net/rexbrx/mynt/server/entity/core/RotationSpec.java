package net.rexbrx.mynt.server.entity.core;

/**
 * Rotacao customizada (portada do PreludeEntity): corpo seguindo suavemente, cabeca estavel e limite de giro
 * por tick no MoveControl.
 *
 * @param custom           liga os controles customizados (AnimalMoveControl / AnimalLookControl / AnimalBodyRotationControl)
 * @param followSpeed      quanto do giro o corpo acompanha por tick (era {@code getFollowSpd() = 0.3})
 * @param minMaxYaw        menor limite de giro por tick, em graus (era {@code max(4, ...)})
 * @param sprintMultiplier multiplicador da velocidade de giro correndo/fugindo (era {@code x2})
 *
 * O limite de giro por tick e {@code max(minMaxYaw, turnSpeed x 180)}; {@code turnSpeed} vem de
 * {@code AnimalSpec.Builder#turnSpeed} (0..1).
 */
public record RotationSpec(boolean custom, float followSpeed, float minMaxYaw, float sprintMultiplier) {

    public static RotationSpec disabled() { return new RotationSpec(false, 0.3F, 4.0F, 2.0F); }

    /** Mesmos numeros do Prelude. */
    public static RotationSpec enabled() { return new RotationSpec(true, 0.3F, 4.0F, 2.0F); }

    public RotationSpec withFollowSpeed(float v)      { return new RotationSpec(custom, v, minMaxYaw, sprintMultiplier); }
    public RotationSpec withMinMaxYaw(float v)        { return new RotationSpec(custom, followSpeed, v, sprintMultiplier); }
    public RotationSpec withSprintMultiplier(float v) { return new RotationSpec(custom, followSpeed, minMaxYaw, v); }
}
