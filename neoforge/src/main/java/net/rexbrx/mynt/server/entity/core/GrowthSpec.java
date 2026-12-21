package net.rexbrx.mynt.server.entity.core;

import java.util.List;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.rexbrx.mynt.resources.MyntIdentifier;

/**
 * Crescimento por tamanho (portado do PreludeEntity).
 *
 * <ul>
 *   <li>{@code finalSize}: tamanho adulto. E tambem a escala do MODELO (o modelo e autoral em escala 1 e
 *       escalado por este valor); o EntityType deve ter a hitbox do ADULTO.</li>
 *   <li>{@code initialSize}: tamanho ao nascer (&lt;= 0 -> finalSize / 8, como no Prelude).</li>
 *   <li>{@code growthTicks}: tempo de initial -> final (linear). Padrao 4h, como o CreatureAgeB do Prelude.</li>
 *   <li>{@code stats}: atributos que crescem junto (multiplicador {@code atBirth} -> 1.0).</li>
 * </ul>
 * Escala efetiva = {@code tamanhoAtual / finalSize x SCALE} (hitbox, olhos, render).
 */
public record GrowthSpec(float finalSize, float initialSize, int growthTicks, List<Stat> stats) {

    /** Atributo que cresce: {@code atBirth} = multiplicador ao nascer (1.0 = ja adulto). */
    public record Stat(Holder<Attribute> attribute, String key, float atBirth) {
        public ResourceLocation id() { return MyntIdentifier.fromMyntNamespaceAndPath("growth/" + key); }
    }

    public static final int DEFAULT_GROWTH_TICKS = 4 * 60 * 60 * 20;

    public GrowthSpec {
        if (initialSize <= 0F) initialSize = finalSize / 8F;
        stats = List.copyOf(stats);
    }

    /** Mesmos atributos/valores do Prelude. */
    public static List<Stat> defaultStats() {
        return List.of(
                new Stat(Attributes.MAX_HEALTH, "health", 0.20F),
                new Stat(Attributes.ATTACK_DAMAGE, "damage", 0.25F),
                new Stat(Attributes.MOVEMENT_SPEED, "speed", 0.75F),
                new Stat(Attributes.STEP_HEIGHT, "step", 0.40F),
                new Stat(Attributes.SAFE_FALL_DISTANCE, "safe_fall", 0.30F));
    }

    public static GrowthSpec of(float finalSize) {
        return new GrowthSpec(finalSize, 0F, DEFAULT_GROWTH_TICKS, defaultStats());
    }

    public static GrowthSpec of(float finalSize, int growthTicks) {
        return new GrowthSpec(finalSize, 0F, growthTicks, defaultStats());
    }

    public GrowthSpec withInitialSize(float v)  { return new GrowthSpec(finalSize, v, growthTicks, stats); }
    public GrowthSpec withStats(List<Stat> s)   { return new GrowthSpec(finalSize, initialSize, growthTicks, s); }
    /** Nenhum atributo cresce (so o tamanho). */
    public GrowthSpec withoutStats()            { return withStats(List.of()); }
}
