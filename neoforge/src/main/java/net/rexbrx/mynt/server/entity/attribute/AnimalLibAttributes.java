package net.rexbrx.mynt.server.entity.attribute;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.rexbrx.mynt.MyntConstants;

/** Atributos customizados usados pelos goals da biblioteca. */
public final class AnimalLibAttributes {
    public static final DeferredRegister<Attribute> REGISTER =
            DeferredRegister.create(Registries.ATTRIBUTE, MyntConstants.MODID);

    /** Multiplicador de velocidade ao fugir (aplicado sobre MOVEMENT_SPEED). */
    public static final DeferredHolder<Attribute, Attribute> PANIC_SPEED = REGISTER.register("panic_speed",
            () -> new RangedAttribute("attribute.name.mynt.panic_speed", 1.5D, 1.0D, 5.0D).setSyncable(true));

    /** Raio maximo (em blocos) que o animal se afasta da "casa". */
    public static final DeferredHolder<Attribute, Attribute> WANDER_RADIUS = REGISTER.register("wander_radius",
            () -> new RangedAttribute("attribute.name.mynt.wander_radius", 16.0D, 2.0D, 128.0D).setSyncable(true));

    /** Alcance de percepcao de ameacas (predadores / jogadores arredios). */
    public static final DeferredHolder<Attribute, Attribute> SIGHT_RANGE = REGISTER.register("sight_range",
            () -> new RangedAttribute("attribute.name.mynt.sight_range", 12.0D, 1.0D, 64.0D).setSyncable(true));

    /** Distancia que o animal tenta manter do lider do rebanho. */
    public static final DeferredHolder<Attribute, Attribute> HERD_SPACING = REGISTER.register("herd_spacing",
            () -> new RangedAttribute("attribute.name.mynt.herd_spacing", 6.0D, 1.0D, 32.0D).setSyncable(true));

    private AnimalLibAttributes() {}
}
