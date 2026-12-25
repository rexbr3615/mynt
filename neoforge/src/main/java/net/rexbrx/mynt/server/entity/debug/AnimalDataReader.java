package net.rexbrx.mynt.server.entity.debug;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

import javax.annotation.Nullable;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.rexbrx.mynt.MyntConstants;
import net.rexbrx.mynt.server.entity.attribute.AnimalAttributeOverrides;
import net.rexbrx.mynt.server.entity.attribute.AnimalStat;
import net.rexbrx.mynt.server.entity.core.*;
import net.rexbrx.mynt.server.entity.data.AnimalCondition;
import net.rexbrx.mynt.server.entity.data.FoodCategory;
import net.rexbrx.mynt.server.entity.multipart.MultiPartSupport;
import net.rexbrx.mynt.server.entity.registry.AnimalEntry;

/**
 * LEITOR de animais da mynt: le (sem alterar nada) o estado de um {@link AnimalBase} e monta um
 * {@link Report}. Usa so a API publica da lib + reflexao para os campos internos (privados) -
 * nenhuma classe da lib precisa saber que ele existe.
 *
 * Secoes marcadas como "summary" sao as mostradas no chat quando o jogador esta agachado.
 */
public final class AnimalDataReader {
    private AnimalDataReader() {}

    public record Line(String key, @Nullable String value) {
        public String plain() { return value == null ? key : key + ": " + value; }
    }

    public record Section(String title, boolean summary, List<Line> lines) {}

    public record Report(String animalName, String header, List<Section> sections) {
        public String toPlainText() {
            StringBuilder sb = new StringBuilder(header).append('\n');
            for (Section s : sections) {
                sb.append("\n==================== ").append(s.title()).append(" ====================\n");
                for (Line l : s.lines()) sb.append(l.plain()).append('\n');
            }
            return sb.toString();
        }
    }

    private static final DateTimeFormatter ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // =====================================================================================

    public static Report read(AnimalBase a) {
        ResourceLocation typeId = BuiltInRegistries.ENTITY_TYPE.getKey(a.getType());
        String libVersion = ModList.get().getModContainerById(MyntConstants.MODID)
                .map(c -> c.getModInfo().getVersion().toString()).orElse("?");
        String header = "Mynt Analyzer v" + libVersion + " | " + typeId + " | uuid " + a.getUUID()
                + " | " + LocalDateTime.now().format(ISO);

        List<Section> sections = new ArrayList<>();
        sections.add(identity(a, typeId));
        sections.add(state(a));
        sections.add(hunger(a));
        sections.add(growth(a));
        sections.add(carcass(a));
        sections.add(attributes(a));
        sections.add(genes(a));
        sections.add(overrides(a, typeId));
        sections.add(species(a.getSpec()));
        sections.add(textures(a));
        sections.add(registry(a));
        List<String> parts = MultiPartSupport.describe(a);
        if (!parts.isEmpty()) {
            List<Line> pl = new ArrayList<>();
            parts.forEach(t -> pl.add(new Line(t, null)));
            sections.add(new Section("Multi-hitbox (More Hitboxes)", false, pl));
        }
        sections.add(goals(a));

        // campos internos: AnimalBase primeiro (lib), depois as subclasses
        List<Class<?>> chain = new ArrayList<>();
        for (Class<?> c = a.getClass(); c != null && AnimalBase.class.isAssignableFrom(c); c = c.getSuperclass()) {
            chain.add(0, c);
        }
        for (Class<?> c : chain) {
            boolean lib = c == AnimalBase.class;
            sections.add(new Section("Campos internos - " + c.getSimpleName() + (lib ? " (Mynt)" : " (subclasse)"),
                    false, FieldDumper.dump(a, c)));
        }
        return new Report(typeId.getPath(), header, sections);
    }

    // =====================================================================================
    // secoes

    private static Section identity(AnimalBase a, ResourceLocation typeId) {
        List<Line> l = new ArrayList<>();
        l.add(new Line("entity_type", typeId.toString()));
        l.add(new Line("class", a.getClass().getName()));
        l.add(new Line("uuid", a.getUUID().toString()));
        l.add(new Line("entity_id", String.valueOf(a.getId())));
        l.add(new Line("name", a.getName().getString() + (a.hasCustomName() ? " (custom)" : "")));
        l.add(new Line("dimension", a.level().dimension().location().toString()));
        l.add(new Line("position", n(a.getX()) + ", " + n(a.getY()) + ", " + n(a.getZ())));
        l.add(new Line("block_pos", a.blockPosition().toShortString()));
        l.add(new Line("rotation", "yRot=" + n(a.getYRot()) + " xRot=" + n(a.getXRot()) + " yHeadRot=" + n(a.yHeadRot)));
        Vec3 dm = a.getDeltaMovement();
        l.add(new Line("velocity", n(dm.x) + ", " + n(dm.y) + ", " + n(dm.z)));
        l.add(new Line("tick_count", String.valueOf(a.tickCount)));
        l.add(new Line("alive / no_ai / persistent", a.isAlive() + " / " + a.isNoAi() + " / " + a.isPersistenceRequired()));
        l.add(new Line("on_ground / in_water", a.onGround() + " / " + a.isInWater()));
        l.add(new Line("air_supply / fire_ticks", a.getAirSupply() + " / " + a.getRemainingFireTicks()));
        l.add(new Line("hitbox (w x h) / eye", n(a.getBbWidth()) + " x " + n(a.getBbHeight()) + " / " + n(a.getEyeHeight())));
        return new Section("Identidade", true, l);
    }

    private static Section state(AnimalBase a) {
        List<Line> l = new ArrayList<>();
        l.add(new Line("health", n(a.getHealth()) + " / " + n(a.getMaxHealth())));
        l.add(new Line("sex", a.getSex().name()));
        if (a.hasWeight()) l.add(new Line("weight (atual / adulto)", a.getWeightText() + " / " + a.getSpec().weightUnit().format(a.getAdultWeight())));
        l.add(new Line("variant", a.getVariant() + (a.getVariantName().isEmpty() ? " (padrao)" : " (" + a.getVariantName() + ")")));
        l.add(new Line("age_stage", a.getAgeStage().name() + " (" + a.getAgeStage().displayName() + ")"));
        l.add(new Line("personality", a.getPersonality().name()));
        l.add(new Line("dna_purity", a.getPurity().name()));
        l.add(new Line("is_baby / vanilla_age", a.isBaby() + " / " + a.getAge()));
        l.add(new Line("in_love", String.valueOf(a.isInLove())));
        l.add(new Line("asleep / fleeing / sitting / eating",
                a.isAnimalAsleep() + " / " + a.isFleeing() + " / " + a.isAnimalSitting() + " / " + a.isEating()));
        StringJoiner conds = new StringJoiner(", ");
        for (AnimalCondition c : a.getConditions()) conds.add(c.name());
        l.add(new Line("conditions", conds.length() == 0 ? "(nenhuma)" : conds.toString()));
        l.add(new Line("home", a.hasRestriction()
                ? a.getRestrictCenter().toShortString() + " raio " + n(a.getRestrictRadius()) : "(sem casa)"));
        l.add(new Line("target", name(a.getTarget())));
        l.add(new Line("last_hurt_by", name(a.getLastHurtByMob())));
        Path path = a.getNavigation().getPath();
        l.add(new Line("navigation", (a.getNavigation().isDone() ? "parada" : "andando")
                + (path != null ? ", caminho com " + path.getNodeCount() + " nos" : "")));
        return new Section("Estado", true, l);
    }

    private static Section hunger(AnimalBase a) {
        List<Line> l = new ArrayList<>();
        boolean on = a.getMaxHunger() > 0F;
        l.add(new Line("hunger_system", on ? "ligado" : "desligado (maxHunger = 0)"));
        l.add(new Line("hunger", n(a.getHunger()) + " / " + n(a.getMaxHunger())));
        l.add(new Line("fraction", n(a.getHungerFraction() * 100.0) + " %"));
        l.add(new Line("status", a.getHungerStatus().name()));
        return new Section("Fome", true, l);
    }

    private static Section growth(AnimalBase a) {
        List<Line> l = new ArrayList<>();
        l.add(new Line("growth_enabled", String.valueOf(a.isGrowthEnabled())));
        l.add(new Line("size (atual / inicial / final)", n(a.getSyncedSize()) + " / " + n(a.getInitialSize()) + " / " + n(a.getFinalSize())));
        l.add(new Line("progress", n(a.getGrowthProgress() * 100.0) + " %"));
        l.add(new Line("scale (getScale)", n(a.getScale())));
        l.add(new Line("model_scale (render)", n(a.getModelScale())));
        l.add(new Line("scale_attribute", n(AnimalStatsSafe.value(a, AnimalStat.SCALE))));
        if (a.isGrowthEnabled()) {
            float perTick = a.growth() / 100F;
            l.add(new Line("growth_per_100_ticks", n(a.growth())));
            if (perTick > 0F && a.getSyncedSize() < a.getFinalSize()) {
                double ticks = (a.getFinalSize() - a.getSyncedSize()) / perTick;
                l.add(new Line("time_to_adult (x1 vel.)", n(ticks) + " ticks (" + n(ticks / 1200.0) + " min)"));
            }
        }
        l.add(new Line("turn_speed", n(a.getTurnSpeed())));
        return new Section("Tamanho e crescimento", true, l);
    }

    private static Section carcass(AnimalBase a) {
        List<Line> l = new ArrayList<>();
        l.add(new Line("is_carcass", String.valueOf(a.isCarcass())));
        l.add(new Line("stage", a.getCarcassStage().name()));
        l.add(new Line("meat_left", n(a.getCarcassMeat())));
        l.add(new Line("species_has_carcass", String.valueOf(a.getSpec().carcass() != null)));
        return new Section("Carcaca", true, l);
    }

    private static Section attributes(AnimalBase a) {
        List<Line> l = new ArrayList<>();
        List<Holder.Reference<Attribute>> holders = new ArrayList<>();
        BuiltInRegistries.ATTRIBUTE.holders().forEach(holders::add);
        holders.sort(Comparator.comparing(h -> h.key().location().toString()));
        for (Holder.Reference<Attribute> h : holders) {
            if (!a.getAttributes().hasAttribute(h)) continue;
            AttributeInstance inst = a.getAttribute(h);
            if (inst == null) continue;
            StringBuilder sb = new StringBuilder("base=").append(n(inst.getBaseValue()))
                    .append("  final=").append(n(inst.getValue()));
            if (!inst.getModifiers().isEmpty()) {
                StringJoiner mods = new StringJoiner(" ; ", "  [", "]");
                for (AttributeModifier m : inst.getModifiers()) {
                    mods.add(m.id() + " " + m.operation().name() + " " + (m.amount() >= 0 ? "+" : "") + n(m.amount()));
                }
                sb.append(mods);
            }
            l.add(new Line(h.key().location().toString(), sb.toString()));
        }
        return new Section("Atributos (" + l.size() + ")", true, l);
    }

    private static Section genes(AnimalBase a) {
        List<Line> l = new ArrayList<>();
        CompoundTag tag = a.getGenes().save();
        if (tag.getAllKeys().isEmpty()) l.add(new Line("(sem genes: especie sem .gene(...) ou ainda nao sorteado)", null));
        for (String key : tag.getAllKeys().stream().sorted().toList()) {
            double f = tag.getDouble(key);
            l.add(new Line(key, "fator " + n(f) + "  (" + (f >= 1 ? "+" : "") + n((f - 1.0) * 100.0) + " %)"));
        }
        return new Section("Genes", false, l);
    }

    private static Section overrides(AnimalBase a, ResourceLocation typeId) {
        List<Line> l = new ArrayList<>();
        l.add(new Line("override_version (global)", String.valueOf(AnimalAttributeOverrides.version())));
        for (String which : new String[] {"DATA", "CODE"}) {
            try {
                Field f = AnimalAttributeOverrides.class.getDeclaredField(which);
                f.setAccessible(true);
                Object map = ((Map<?, ?>) f.get(null)).get(typeId);
                if (map instanceof Map<?, ?> m && !m.isEmpty()) {
                    for (Map.Entry<?, ?> e : m.entrySet()) {
                        AnimalAttributeOverrides.StatOverride o = (AnimalAttributeOverrides.StatOverride) e.getValue();
                        l.add(new Line((which.equals("DATA") ? "datapack " : "codigo ") + ((AnimalStat) e.getKey()).key(),
                                "base=" + (o.base() == null ? "-" : n(o.base())) + " multiply=" + n(o.multiply()) + " add=" + n(o.add())));
                    }
                }
            } catch (Throwable t) {
                l.add(new Line(which, "<erro: " + t.getClass().getSimpleName() + ">"));
            }
        }
        if (l.size() == 1) l.add(new Line("(nenhum override para " + typeId + ")", null));
        return new Section("Overrides de atributos", false, l);
    }

    private static Section species(AnimalSpec s) {
        List<Line> l = new ArrayList<>();
        l.add(new Line("mobility", s.mobility().name()));
        l.add(new Line("activity", s.activity().name()));
        StringJoiner foods = new StringJoiner(", ");
        for (FoodCategory c : FoodCategory.values()) if (s.diet().eats(c)) foods.add(c.name());
        l.add(new Line("diet", s.diet().name() + (foods.length() > 0 ? "  [" + foods + "]" : "")));
        l.add(new Line("require_opposite_sex / herd / skittish / flees_predators",
                s.requireOppositeSex() + " / " + s.herd() + " / " + s.skittish() + " / " + s.fleesPredators()));
        l.add(new Line("default personality / purity", s.personality().name() + " / " + s.purity().name()));
        l.add(new Line("variants", "padrao" + (s.variantNames().isEmpty() ? "" : ", " + String.join(", ", s.variantNames()))));
        l.add(new Line("hunger (max / a_cada / perde)", n(s.maxHunger()) + " / " + s.hungerInterval() + " ticks / " + n(s.hungerPerInterval())));
        l.add(new Line("starves (dano)", s.starves() + " (" + n(s.starvationDamage()) + ")"));
        l.add(new Line("breed_cooldown / grow_up", s.breedCooldownTicks() + " ticks / " + s.growUpTicks() + " ticks"));
        l.add(new Line("restricts_to_home / turn_speed", s.restrictsToHome() + " / " + n(s.turnSpeed())));
        l.add(new Line("final_size", n(s.finalSize())));
        GrowthSpec g = s.growth();
        if (g == null) {
            l.add(new Line("growth", "desligado"));
        } else {
            l.add(new Line("growth", "initial=" + (g.initialSize() > 0 ? n(g.initialSize()) : "final/8")
                    + " ticks=" + g.growthTicks() + " (" + n(g.growthTicks() / 1200.0) + " min)"));
            for (GrowthSpec.Stat st : g.stats()) {
                l.add(new Line("  growth_stat " + st.key(), name(st.attribute()) + " ao nascer x" + n(st.atBirth())));
            }
        }
        l.add(new Line("age_stages", "texturas=" + s.ageStages().textureStages() + " juvenile@" + n(s.ageStages().juvenileAt())
                + " subadult@" + n(s.ageStages().subadultAt()) + " adult@" + n(s.ageStages().adultAt())
                + " elderApos=" + s.ageStages().elderAfterTicks()));
        l.add(new Line("texture (species / folder)", (s.texture().species() == null ? "(id do tipo)" : s.texture().species()) + " / " + s.texture().folder()));
        CarcassSpec c = s.carcass();
        l.add(new Line("carcass", c == null ? "desligado" : "fresh=" + c.freshTicks() + " decay=" + c.decayTicks()
                                                            + " bones=" + c.bonesTicks() + " meat=" + n(c.meat()) + " hp=" + n(c.healthFraction() * 100.0) + "%"));
        l.add(new Line("carcass_bite", n(s.carcassBite())));
        l.add(new Line("birth_type", s.birthType().name()));
        l.add(new Line("behaviors", s.behaviors().isEmpty() ? "(nenhum)" : s.behaviors().toString()
                                                                           + "  huntBelow=" + n(s.huntBelow()) + " territoryRadius=" + n(s.territoryRadius())));
        l.add(new Line("weight (adulto)", s.weight() > 0F ? s.weightUnit().format(s.weight()) : "(nao definido)"));
        l.add(new Line("rotation", "custom=" + s.rotation().custom() + " follow=" + n(s.rotation().followSpeed())
                + " minMaxYaw=" + n(s.rotation().minMaxYaw()) + " sprintX=" + n(s.rotation().sprintMultiplier())));
        l.add(new Line("food_nutrition / food_heal", n(s.foodNutrition()) + " / " + n(s.foodHeal())));
        l.add(new Line("cannibal / player_feeding / sleep_hunger_x",
                s.cannibal() + " / " + s.playerFeeding() + " / " + n(s.sleepHungerMultiplier())));
        l.add(new Line("gene_spread", s.geneSpread().isEmpty() ? "(nenhum)" : ""));
        s.geneSpread().forEach((attr, spread) -> l.add(new Line("  gene " + name(attr), "+-" + n(spread * 100.0) + " %")));
        l.add(new Line("mutation", n(s.mutation())));
        l.add(new Line("path_maluses", s.maluses().isEmpty() ? "(nenhum)" : s.maluses().toString()));
        return new Section("Especie (AnimalSpec)", false, l);
    }

    private static Section textures(AnimalBase a) {
        List<Line> l = new ArrayList<>();
        l.add(new Line("species_name", AnimalTextures.speciesName(a)));
        int i = 1;
        for (ResourceLocation rl : AnimalTextures.candidates(a)) {
            l.add(new Line("candidata " + i++, rl.toString()));
        }
        l.add(new Line("(a escolhida e a 1a que existe no resource pack; ultima = fallback)", null));
        return new Section("Texturas candidatas", false, l);
    }

    private static Section registry(AnimalBase a) {
        List<Line> l = new ArrayList<>();
        AnimalEntry<?> e = AnimalEntry.find(a.getType());
        if (e == null) {
            l.add(new Line("(entidade nao registrada via AnimalRegistrar)", null));
        } else {
            l.add(new Line("spawn_egg", e.spawnEgg() == null ? "-" : e.spawnEgg().getId().toString()));
            l.add(new Line("dna", e.dna() == null ? "-" : e.dna().getId() + "  cor #" + hex(e.dnaColor())));
            l.add(new Line("remains", e.remains() == null ? "-" : e.remains().getId() + "  cor #" + hex(e.remainsColor())));
        }
        return new Section("Registro", false, l);
    }

    private static Section goals(AnimalBase a) {
        List<Line> l = new ArrayList<>();
        l.add(new Line("goalSelector", selector(a, "goalSelector")));
        l.add(new Line("targetSelector", selector(a, "targetSelector")));
        return new Section("Goals em execucao (prioridade:classe)", false, l);
    }

    private static String selector(Mob mob, String field) {
        try {
            Field f = Mob.class.getDeclaredField(field);
            f.setAccessible(true);
            GoalSelector gs = (GoalSelector) f.get(mob);
            StringJoiner running = new StringJoiner(", ");
            int total = 0;
            for (WrappedGoal wg : gs.getAvailableGoals()) {
                total++;
                if (wg.isRunning()) running.add(wg.getPriority() + ":" + wg.getGoal().getClass().getSimpleName());
            }
            return total + " goals; rodando: " + (running.length() == 0 ? "(nenhum)" : running);
        } catch (Throwable t) {
            return "<indisponivel: " + t.getClass().getSimpleName() + ">";
        }
    }

    // =====================================================================================
    // utilitarios

    private static String n(double d) { return FieldDumper.number(d); }

    private static String hex(int rgb) { return String.format("%06X", rgb & 0xFFFFFF); }

    private static String name(@Nullable LivingEntity e) {
        return e == null ? "(nenhum)" : BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()) + " #" + e.getId();
    }

    private static String name(Holder<Attribute> h) {
        return h.unwrapKey().map(k -> k.location().toString()).orElse("?");
    }

    /** Evita depender de AnimalStats (usa a API de atributos direto). */
    private static final class AnimalStatsSafe {
        static double value(AnimalBase a, AnimalStat stat) {
            return a.getAttributes().hasAttribute(stat.holder()) ? a.getAttributeValue(stat.holder()) : Double.NaN;
        }
    }

    /** Pasta base dos relatorios: {@code <gamedir>/animaldataanalysis}. */
    public static java.nio.file.Path baseDir() {
        return FMLPaths.GAMEDIR.get().resolve("animaldataanalysis");
    }
}
