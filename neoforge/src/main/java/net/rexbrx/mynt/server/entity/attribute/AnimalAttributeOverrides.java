package net.rexbrx.mynt.server.entity.attribute;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.Mth;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.rexbrx.mynt.MyntConstants;
import net.rexbrx.mynt.resources.MyntIdentifier;
import net.rexbrx.mynt.server.entity.core.AnimalBase;

/**
 * Overrides de atributos por TIPO de animal, via datapack ou codigo. Recarregam com {@code /reload}
 * e valem para animais JA existentes (reaplicados no proximo tick) - sem mexer no valor base salvo:
 * tudo e feito com modificadores, entao remover o arquivo reverte ao padrao.
 *
 * <p>Arquivo: {@code data/<namespace>/animallib/attributes/<entidade>.json} (id = tipo da entidade; ex.:
 * {@code data/pj/animallib/attributes/deer.json} afeta {@code pj:deer}):
 * <pre>
 * {
 *   "max_health": 30,                                  // numero = define o valor BASE
 *   "attack_damage": { "base": 6, "multiply": 1.2 },   // base, depois x1.2 no valor final
 *   "armor": { "add": 2 },                             // soma
 *   "movement_speed": { "multiply": 1.15 },
 *   "knockback_resistance": 0.5,
 *   "attack_speed": 1.5
 * }
 * </pre>
 * Ordem de calculo: (base ou base original + add) x genes/filhote x multiply.
 * Chaves validas: ver {@link AnimalStat#key()}.
 */
public final class AnimalAttributeOverrides {
    /** Override de um atributo. {@code base == null}: manter o base. */
    public record StatOverride(@Nullable Double base, double multiply, double add) {
        public static StatOverride base(double v) { return new StatOverride(v, 1.0D, 0.0D); }
        public static StatOverride multiply(double v) { return new StatOverride(null, v, 0.0D); }
        public static StatOverride add(double v) { return new StatOverride(null, 1.0D, v); }
    }

    private static final Map<ResourceLocation, Map<AnimalStat, StatOverride>> DATA = new HashMap<>();
    private static final Map<ResourceLocation, Map<AnimalStat, StatOverride>> CODE = new HashMap<>();
    private static final Set<String> WARNED = new HashSet<>();
    private static volatile int version = 0;

    private AnimalAttributeOverrides() {}

    // ------------------------------------------------------------ API de codigo

    /** Override por codigo (o datapack tem prioridade sobre ele, atributo a atributo). */
    public static void set(ResourceLocation entityType, AnimalStat stat, StatOverride override) {
        synchronized (CODE) {
            CODE.computeIfAbsent(entityType, k -> new EnumMap<>(AnimalStat.class)).put(stat, override);
        }
        version++;
    }

    public static void clear(ResourceLocation entityType) {
        synchronized (CODE) { CODE.remove(entityType); }
        version++;
    }

    /** Incrementa a cada mudanca; AnimalBase compara para reaplicar. */
    public static int version() { return version; }

    // ------------------------------------------------------------ aplicacao

    private static ResourceLocation modId(String kind, AnimalStat stat) {
        return MyntIdentifier.fromMyntNamespaceAndPath("override/" + kind + "/" + stat.key());
    }

    /** (Re)aplica os overrides do tipo da entidade, removendo antes os antigos. Servidor. */
    public static void apply(AnimalBase mob) {
        ResourceLocation type = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        Map<AnimalStat, StatOverride> merged = new EnumMap<>(AnimalStat.class);
        synchronized (CODE) {
            Map<AnimalStat, StatOverride> c = CODE.get(type);
            if (c != null) merged.putAll(c);
        }
        synchronized (DATA) {
            Map<AnimalStat, StatOverride> d = DATA.get(type);
            if (d != null) merged.putAll(d);
        }

        float ratio = mob.getMaxHealth() > 0F ? mob.getHealth() / mob.getMaxHealth() : 1F;

        for (AnimalStat stat : AnimalStat.values()) {           // limpa o que a gente ja tinha posto
            AnimalAttributeHelper.removeModifier(mob, stat.holder(), modId("base", stat));
            AnimalAttributeHelper.removeModifier(mob, stat.holder(), modId("add", stat));
            AnimalAttributeHelper.removeModifier(mob, stat.holder(), modId("mul", stat));
        }

        merged.forEach((stat, o) -> {
            AttributeInstance inst = mob.getAttribute(stat.holder());
            if (inst == null) {
                if (WARNED.add(type + "/" + stat.key())) {
                    MyntConstants.LOGGER.warn("Override ignorado: {} nao possui o atributo '{}' "
                            + "(use AnimalAttributeBuilder.create() ou .stat(...) ao registrar).", type, stat.key());
                }
                return;
            }
            if (o.base() != null) {
                AnimalAttributeHelper.setModifier(mob, stat.holder(), modId("base", stat),
                        o.base() - inst.getBaseValue(), Operation.ADD_VALUE, true);
            }
            if (o.add() != 0.0D) {
                AnimalAttributeHelper.setModifier(mob, stat.holder(), modId("add", stat),
                        o.add(), Operation.ADD_VALUE, true);
            }
            if (o.multiply() != 1.0D) {
                AnimalAttributeHelper.setModifier(mob, stat.holder(), modId("mul", stat),
                        o.multiply() - 1.0D, Operation.ADD_MULTIPLIED_TOTAL, true);
            }
        });

        if (!mob.isCarcass()) {                                   // mantem a fracao de vida (recem-nascido = cheio)
            mob.setHealth(Mth.clamp(ratio * mob.getMaxHealth(), 0.5F, mob.getMaxHealth()));
        }
    }

    // ------------------------------------------------------------ datapack

    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new Listener());
    }

    private static final class Listener extends SimpleJsonResourceReloadListener {
        Listener() {
            super(new Gson(), "animallib/attributes");
        }

        @Override
        protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
            Map<ResourceLocation, Map<AnimalStat, StatOverride>> loaded = new HashMap<>();
            files.forEach((id, json) -> {
                try {
                    loaded.put(id, parse(id, json.getAsJsonObject()));
                } catch (Exception e) {
                    MyntConstants.LOGGER.error("Erro em animallib/attributes/{}.json: {}", id.getPath(), e.getMessage());
                }
            });
            synchronized (DATA) {
                DATA.clear();
                DATA.putAll(loaded);
            }
            WARNED.clear();
            version++;
            MyntConstants.LOGGER.info("AnimalLib: {} override(s) de atributos carregado(s).", loaded.size());
        }
    }

    private static Map<AnimalStat, StatOverride> parse(ResourceLocation file, JsonObject obj) {
        Map<AnimalStat, StatOverride> out = new EnumMap<>(AnimalStat.class);
        for (Map.Entry<String, JsonElement> e : obj.entrySet()) {
            AnimalStat stat = AnimalStat.byKey(e.getKey());
            if (stat == null) {
                MyntConstants.LOGGER.warn("{}: atributo desconhecido '{}' (ignorado)", file, e.getKey());
                continue;
            }
            JsonElement v = e.getValue();
            if (v.isJsonPrimitive()) {
                out.put(stat, StatOverride.base(v.getAsDouble()));
            } else {
                JsonObject o = v.getAsJsonObject();
                Double base = o.has("base") ? o.get("base").getAsDouble() : null;
                double mul = o.has("multiply") ? o.get("multiply").getAsDouble() : 1.0D;
                double add = o.has("add") ? o.get("add").getAsDouble() : 0.0D;
                out.put(stat, new StatOverride(base, mul, add));
            }
        }
        return out;
    }
}
