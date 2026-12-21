package net.rexbrx.mynt.server.entity.attribute;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.rexbrx.mynt.resources.MyntIdentifier;
import net.rexbrx.mynt.server.entity.core.AnimalBase;

/**
 * API de runtime para mexer nos atributos de QUALQUER LivingEntity (nao so AnimalBase), com {@link AnimalStat}.
 * Modificadores sao identificados por {@code id}: reaplicar o mesmo id substitui, {@link #remove} desfaz.
 *
 * <pre>{@code
 * AnimalStats.setBase(deer, AnimalStat.MAX_HEALTH, 30);                       // base (salvo no NBT)
 * AnimalStats.multiply(bear, AnimalStat.ATTACK_DAMAGE, id("rage"), 1.5, false); // +50%, temporario
 * AnimalStats.add(bear, AnimalStat.ARMOR, id("plating"), 4, true);             // +4, permanente
 * AnimalStats.remove(bear, AnimalStat.ATTACK_DAMAGE, id("rage"));
 * }</pre>
 * Se a entidade nao tem o atributo (ex.: ATTACK_DAMAGE num animal feito com outro builder), a chamada e ignorada
 * e {@code false}/{@code NaN} e devolvido.
 */
public final class AnimalStats {
    private AnimalStats() {}

    public static ResourceLocation id(String path) { return MyntIdentifier.fromMyntNamespaceAndPath(path); }

    public static boolean has(LivingEntity e, AnimalStat stat) {
        return e.getAttributes().hasAttribute(stat.holder());
    }

    /** Valor final (com modificadores) ou NaN se a entidade nao tem o atributo. */
    public static double get(LivingEntity e, AnimalStat stat) {
        return has(e, stat) ? e.getAttributeValue(stat.holder()) : Double.NaN;
    }

    public static double getBase(LivingEntity e, AnimalStat stat) {
        AttributeInstance inst = e.getAttribute(stat.holder());
        return inst == null ? Double.NaN : inst.getBaseValue();
    }

    /** Altera o valor BASE. Em MAX_HEALTH preserva a fracao de vida atual. */
    public static boolean setBase(LivingEntity e, AnimalStat stat, double value) {
        AttributeInstance inst = e.getAttribute(stat.holder());
        if (inst == null) return false;
        float ratio = stat == AnimalStat.MAX_HEALTH && e.getMaxHealth() > 0 ? e.getHealth() / e.getMaxHealth() : -1F;
        inst.setBaseValue(value);
        if (ratio >= 0F) e.setHealth(Mth.clamp(ratio * e.getMaxHealth(), 0.5F, e.getMaxHealth()));
        return true;
    }

    /** Soma {@code amount} ao valor (aplicado antes dos multiplicadores). */
    public static boolean add(LivingEntity e, AnimalStat stat, ResourceLocation id, double amount, boolean permanent) {
        return apply(e, stat, id, amount, Operation.ADD_VALUE, permanent);
    }

    /** Multiplica o valor final por {@code factor} (1.5 = +50%, 0.8 = -20%). */
    public static boolean multiply(LivingEntity e, AnimalStat stat, ResourceLocation id, double factor, boolean permanent) {
        return apply(e, stat, id, factor - 1.0D, Operation.ADD_MULTIPLIED_TOTAL, permanent);
    }

    /** Multiplica so o valor base (soma-se aos genes; 1.2 = +20%). */
    public static boolean multiplyBase(LivingEntity e, AnimalStat stat, ResourceLocation id, double factor, boolean permanent) {
        return apply(e, stat, id, factor - 1.0D, Operation.ADD_MULTIPLIED_BASE, permanent);
    }

    /** Modificador temporario que some sozinho (somente AnimalBase; nao e salvo). */
    public static boolean addTimed(AnimalBase e, AnimalStat stat, ResourceLocation id, double amount,
                                   Operation op, int ticks) {
        if (!has(e, stat)) return false;
        e.addTimedModifier(stat.holder(), id, amount, op, ticks);
        return true;
    }

    public static void remove(LivingEntity e, AnimalStat stat, ResourceLocation id) {
        AnimalAttributeHelper.removeModifier(e, stat.holder(), id);
    }

    public static boolean has(LivingEntity e, AnimalStat stat, ResourceLocation id) {
        return AnimalAttributeHelper.hasModifier(e, stat.holder(), id);
    }

    private static boolean apply(LivingEntity e, AnimalStat stat, ResourceLocation id, double amount,
                                 Operation op, boolean permanent) {
        if (!has(e, stat)) return false;
        float ratio = stat == AnimalStat.MAX_HEALTH && e.getMaxHealth() > 0 ? e.getHealth() / e.getMaxHealth() : -1F;
        AnimalAttributeHelper.setModifier(e, stat.holder(), id, amount, op, permanent);
        if (ratio >= 0F) e.setHealth(Mth.clamp(ratio * e.getMaxHealth(), 0.5F, e.getMaxHealth()));
        return true;
    }
}
