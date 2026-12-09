package net.rexbrx.mynt.morehitboxes.api;

/**
 * Some commonly used values for {@link HitboxData#role()}. The role is just a string, so mods are free to define their
 * own roles in the json (for example {@code "wing"} or {@code "core"}) and compare against them in
 * {@link MultiPartEntity#partHurt(MultiPart, net.minecraft.world.damagesource.DamageSource, float)}
 */
public final class HitboxRoles {
    public static final String HEAD = "head";
    public static final String BODY = "body";
    public static final String LIMB = "limb";
    public static final String TAIL = "tail";
    public static final String WEAK_POINT = "weak_point";
    public static final String ARMOR = "armor";

    private HitboxRoles() {
    }
}
