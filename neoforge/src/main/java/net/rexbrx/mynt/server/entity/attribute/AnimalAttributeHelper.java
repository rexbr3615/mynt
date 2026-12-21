package net.rexbrx.mynt.server.entity.attribute;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;

/** Utilitarios seguros (null-safe) para ler/alterar atributos e modificadores. */
public final class AnimalAttributeHelper {
    private AnimalAttributeHelper() {}

    /** Valor final do atributo ou {@code fallback} se a entidade nao o possui. */
    public static double value(LivingEntity entity, Holder<Attribute> attribute, double fallback) {
        return entity.getAttributes().hasAttribute(attribute) ? entity.getAttributeValue(attribute) : fallback;
    }

    public static void setBase(LivingEntity entity, Holder<Attribute> attribute, double value) {
        AttributeInstance inst = entity.getAttribute(attribute);
        if (inst != null) inst.setBaseValue(value);
    }

    /** Adiciona (ou substitui) um modificador identificado por {@code id}. */
    public static void setModifier(LivingEntity entity, Holder<Attribute> attribute, ResourceLocation id,
                                   double amount, Operation operation, boolean permanent) {
        AttributeInstance inst = entity.getAttribute(attribute);
        if (inst == null) return;
        AttributeModifier modifier = new AttributeModifier(id, amount, operation);
        if (permanent) {
            inst.addOrReplacePermanentModifier(modifier);
        } else {
            inst.removeModifier(id);
            inst.addTransientModifier(modifier);
        }
    }

    /** Multiplica o valor base por {@code factor} (1.2 = +20%). */
    public static void setMultiplier(LivingEntity entity, Holder<Attribute> attribute, ResourceLocation id,
                                     double factor, boolean permanent) {
        setModifier(entity, attribute, id, factor - 1.0D, Operation.ADD_MULTIPLIED_BASE, permanent);
    }

    public static void removeModifier(LivingEntity entity, Holder<Attribute> attribute, ResourceLocation id) {
        AttributeInstance inst = entity.getAttribute(attribute);
        if (inst != null) inst.removeModifier(id);
    }

    public static boolean hasModifier(LivingEntity entity, Holder<Attribute> attribute, ResourceLocation id) {
        AttributeInstance inst = entity.getAttribute(attribute);
        return inst != null && inst.getModifier(id) != null;
    }
}
