package net.rexbrx.mynt.server.entity.attribute;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Builder fluente e PREGUICOSO para os atributos base de um animal.
 *
 * <p>Os valores ficam guardados num mapa e so viram um {@link AttributeSupplier} em {@link #build()}
 * (chamado no evento EntityAttributeCreationEvent). Isso e necessario porque os atributos customizados
 * (DeferredHolder) ainda nao existem durante o carregamento estatico das classes.
 *
 * <pre>{@code
 * AnimalAttributeBuilder.prey().health(14).speed(0.26).panicSpeed(2.0)
 * }</pre>
 */
public final class AnimalAttributeBuilder {
    private final Map<Holder<Attribute>, Double> values = new LinkedHashMap<>();

    private AnimalAttributeBuilder() {}

    public static AnimalAttributeBuilder create() {
        // ATTACK_DAMAGE/ATTACK_SPEED sempre presentes: assim qualquer animal pode ter esses
        // atributos modificados (codigo/datapack) mesmo sem atacar.
        return new AnimalAttributeBuilder()
                .health(10).speed(0.25).followRange(16).attackDamage(2).attackSpeed(4)
                .panicSpeed(1.5).wanderRadius(16).sightRange(12).herdSpacing(6);
    }

    // ---------- presets ----------
    /** Gado/animal de fazenda: calmo, pouca percepcao. */
    public static AnimalAttributeBuilder livestock() {
        return create().health(10).speed(0.2).panicSpeed(1.4).sightRange(8).wanderRadius(12);
    }

    /** Presa: rapida, percepcao alta, fugidia. */
    public static AnimalAttributeBuilder prey() {
        return create().health(10).speed(0.25).panicSpeed(1.9).sightRange(16).wanderRadius(24).followRange(24);
    }

    /** Predador: mais vida, ataque, ignora medo. */
    public static AnimalAttributeBuilder predator() {
        return create().health(20).speed(0.3).attackDamage(4).followRange(32).panicSpeed(1.2).sightRange(20);
    }

    /** Aquatico: velocidade alta na agua. */
    public static AnimalAttributeBuilder aquatic() {
        return create().health(6).speed(1.0).waterEfficiency(1.0).panicSpeed(1.6).wanderRadius(20);
    }

    /** Semi-aquatico (nada na superficie): metade da resistencia da agua. */
    public static AnimalAttributeBuilder semiAquatic() {
        return create().health(14).speed(0.22).waterEfficiency(0.7).panicSpeed(1.6).wanderRadius(24);
    }

    /** Voador. */
    public static AnimalAttributeBuilder flyer() {
        return create().health(6).speed(0.2).flyingSpeed(0.4).panicSpeed(1.5).wanderRadius(28)
                .safeFallDistance(256);
    }

    // ---------- vanilla ----------
    public AnimalAttributeBuilder health(double v)              { return with(Attributes.MAX_HEALTH, v); }
    public AnimalAttributeBuilder speed(double v)               { return with(Attributes.MOVEMENT_SPEED, v); }
    public AnimalAttributeBuilder flyingSpeed(double v)         { return with(Attributes.FLYING_SPEED, v); }
    public AnimalAttributeBuilder followRange(double v)         { return with(Attributes.FOLLOW_RANGE, v); }
    public AnimalAttributeBuilder attackDamage(double v)        { return with(Attributes.ATTACK_DAMAGE, v); }
    public AnimalAttributeBuilder attackSpeed(double v)         { return with(Attributes.ATTACK_SPEED, v); }
    public AnimalAttributeBuilder armorToughness(double v)      { return with(Attributes.ARMOR_TOUGHNESS, v); }
    public AnimalAttributeBuilder attackKnockback(double v)     { return with(Attributes.ATTACK_KNOCKBACK, v); }
    public AnimalAttributeBuilder knockbackResistance(double v) { return with(Attributes.KNOCKBACK_RESISTANCE, v); }
    public AnimalAttributeBuilder armor(double v)               { return with(Attributes.ARMOR, v); }
    public AnimalAttributeBuilder scale(double v)               { return with(Attributes.SCALE, v); }
    public AnimalAttributeBuilder stepHeight(double v)          { return with(Attributes.STEP_HEIGHT, v); }
    public AnimalAttributeBuilder jumpStrength(double v)        { return with(Attributes.JUMP_STRENGTH, v); }
    public AnimalAttributeBuilder safeFallDistance(double v)    { return with(Attributes.SAFE_FALL_DISTANCE, v); }
    public AnimalAttributeBuilder gravity(double v)             { return with(Attributes.GRAVITY, v); }
    public AnimalAttributeBuilder waterEfficiency(double v)     { return with(Attributes.WATER_MOVEMENT_EFFICIENCY, v); }

    // ---------- AnimalLib ----------
    public AnimalAttributeBuilder panicSpeed(double v)   { return with(AnimalLibAttributes.PANIC_SPEED, v); }
    public AnimalAttributeBuilder wanderRadius(double v) { return with(AnimalLibAttributes.WANDER_RADIUS, v); }
    public AnimalAttributeBuilder sightRange(double v)   { return with(AnimalLibAttributes.SIGHT_RANGE, v); }
    public AnimalAttributeBuilder herdSpacing(double v)  { return with(AnimalLibAttributes.HERD_SPACING, v); }

    /** Qualquer {@link AnimalStat}. */
    public AnimalAttributeBuilder stat(AnimalStat stat, double value) {
        return with(stat.holder(), value);
    }

    /** Qualquer atributo (vanilla ou de outro mod). */
    public AnimalAttributeBuilder with(Holder<Attribute> attribute, double value) {
        values.put(attribute, value);
        return this;
    }

    /** Copia os valores de outro builder (os valores deste sobrescrevem depois). */
    public AnimalAttributeBuilder copyFrom(AnimalAttributeBuilder other) {
        values.putAll(other.values);
        return this;
    }

    /** Cria o AttributeSupplier. Chame somente depois do registro (evento de atributos). */
    public AttributeSupplier build() {
        AttributeSupplier.Builder builder = Mob.createMobAttributes();
        values.forEach(builder::add);
        return builder.build();
    }
}
