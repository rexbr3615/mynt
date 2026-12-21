package net.rexbrx.mynt.server.entity.attribute;

import java.util.Locale;

import javax.annotation.Nullable;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Atributos que a lib sabe modificar (por codigo ou por datapack). A chave JSON e o nome em minusculas.
 * Os seis principais: MAX_HEALTH, ATTACK_DAMAGE, ATTACK_SPEED, MOVEMENT_SPEED, ARMOR, KNOCKBACK_RESISTANCE.
 */
public enum AnimalStat {
    MAX_HEALTH(Attributes.MAX_HEALTH),
    ATTACK_DAMAGE(Attributes.ATTACK_DAMAGE),
    ATTACK_SPEED(Attributes.ATTACK_SPEED),
    MOVEMENT_SPEED(Attributes.MOVEMENT_SPEED),
    ARMOR(Attributes.ARMOR),
    KNOCKBACK_RESISTANCE(Attributes.KNOCKBACK_RESISTANCE),

    ARMOR_TOUGHNESS(Attributes.ARMOR_TOUGHNESS),
    ATTACK_KNOCKBACK(Attributes.ATTACK_KNOCKBACK),
    FOLLOW_RANGE(Attributes.FOLLOW_RANGE),
    FLYING_SPEED(Attributes.FLYING_SPEED),
    SCALE(Attributes.SCALE),
    STEP_HEIGHT(Attributes.STEP_HEIGHT),
    JUMP_STRENGTH(Attributes.JUMP_STRENGTH),
    SAFE_FALL_DISTANCE(Attributes.SAFE_FALL_DISTANCE),
    GRAVITY(Attributes.GRAVITY),
    WATER_MOVEMENT_EFFICIENCY(Attributes.WATER_MOVEMENT_EFFICIENCY),

    PANIC_SPEED(AnimalLibAttributes.PANIC_SPEED),
    WANDER_RADIUS(AnimalLibAttributes.WANDER_RADIUS),
    SIGHT_RANGE(AnimalLibAttributes.SIGHT_RANGE),
    HERD_SPACING(AnimalLibAttributes.HERD_SPACING);

    private final Holder<Attribute> holder;
    private final String key;

    AnimalStat(Holder<Attribute> holder) {
        this.holder = holder;
        this.key = name().toLowerCase(Locale.ROOT);
    }

    public Holder<Attribute> holder() { return holder; }

    /** Chave usada no JSON (ex.: "max_health"). */
    public String key() { return key; }

    @Nullable
    public static AnimalStat byKey(String key) {
        for (AnimalStat s : values()) {
            if (s.key.equals(key)) return s;
        }
        return null;
    }
}
