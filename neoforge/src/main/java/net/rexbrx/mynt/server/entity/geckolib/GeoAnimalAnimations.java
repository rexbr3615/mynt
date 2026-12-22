package net.rexbrx.mynt.server.entity.geckolib;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Nomes das animacoes (dentro do seu .animation.json) usadas pelo controlador padrao.
 * Qualquer nome {@code null}/vazio e ignorado (cai para idle/walk).
 */
public record GeoAnimalAnimations(
        String idle, @Nullable String walk, @Nullable String swim, @Nullable String swimHover, @Nullable String run,
        @Nullable String attack,
        @Nullable String sit, @Nullable String sitIn, @Nullable String sitOut,
        @Nullable String sleep, @Nullable String sleepIn, @Nullable String sleepOut,
        @Nullable String carcass, @Nullable String roar,
        @Nullable String eat, @Nullable String eatIn, @Nullable String eatOut,
        @Nullable String fly, @Nullable String flyHover,
        List<String> idleAdditives) {

    public GeoAnimalAnimations {
        idleAdditives = List.copyOf(idleAdditives);
    }

    /** TODAS as animacoes: {@code <prefix>.idle}, {@code <prefix>.sit_in}, {@code <prefix>.scratch}... */
    public static GeoAnimalAnimations prefixed(String prefix) {
        return builder(prefix + ".idle")
                .walk(prefix + ".walk").swim(prefix + ".swim").swimHover(prefix + ".swim_hover").run(prefix + ".run")
                .attack(prefix + ".attack")
                .sit(prefix + ".sit").sitIn(prefix + ".sit_in").sitOut(prefix + ".sit_out")
                .sleep(prefix + ".sleep").sleepIn(prefix + ".sleep_in").sleepOut(prefix + ".sleep_out")
                .carcass(prefix + ".carcass").roar(prefix + ".roar")
                .eat(prefix + ".eat").eatIn(prefix + ".eat_in").eatOut(prefix + ".eat_out")
                .fly(prefix + ".fly").flyHover(prefix + ".fly_hover")
                .idleAdditives(prefix + ".aleatory", prefix + ".scratch", prefix + ".sniff")
                .build();
    }

    /** So o essencial: idle, walk, run, attack, sleep, carcass. Padrao de {@code GeoAnimalBase#animations()}. */
    public static GeoAnimalAnimations basic(String prefix) {
        return builder(prefix + ".idle")
                .walk(prefix + ".walk").run(prefix + ".run").attack(prefix + ".attack")
                .sleep(prefix + ".sleep").carcass(prefix + ".carcass")
                .build();
    }

    public static Builder builder(String idle) { return new Builder(idle); }

    /** Parte de uma instancia existente (ex.: {@code prefixed("animation.deer").toBuilder().roar(null).build()}). */
    public Builder toBuilder() {
        Builder b = new Builder(idle);
        b.walk = walk; b.swim = swim; b.swimHover = swimHover; b.run = run; b.attack = attack;
        b.sit = sit; b.sitIn = sitIn; b.sitOut = sitOut; b.sleep = sleep; b.sleepIn = sleepIn; b.sleepOut = sleepOut;
        b.carcass = carcass; b.roar = roar; b.eat = eat; b.eatIn = eatIn; b.eatOut = eatOut;
        b.fly = fly; b.flyHover = flyHover; b.additives.addAll(idleAdditives);
        return b;
    }

    static boolean has(@Nullable String name) {
        return name != null && !name.isBlank();
    }

    /** Primeiro nome valido da lista, ou {@code null}. */
    @Nullable
    static String first(@Nullable String... names) {
        for (String n : names) if (has(n)) return n;
        return null;
    }

    public static final class Builder {
        private final String idle;
        private String walk, swim, swimHover, run, attack, sit, sitIn, sitOut, sleep, sleepIn, sleepOut;
        private String carcass, roar, eat, eatIn, eatOut, fly, flyHover;
        private final List<String> additives = new ArrayList<>();

        private Builder(String idle) { this.idle = idle; }

        public Builder walk(@Nullable String v)      { this.walk = v; return this; }
        public Builder swim(@Nullable String v)      { this.swim = v; return this; }
        public Builder swimHover(@Nullable String v) { this.swimHover = v; return this; }
        public Builder run(@Nullable String v)       { this.run = v; return this; }
        public Builder attack(@Nullable String v)    { this.attack = v; return this; }
        public Builder sit(@Nullable String v)       { this.sit = v; return this; }
        public Builder sitIn(@Nullable String v)     { this.sitIn = v; return this; }
        public Builder sitOut(@Nullable String v)    { this.sitOut = v; return this; }
        public Builder sleep(@Nullable String v)     { this.sleep = v; return this; }
        public Builder sleepIn(@Nullable String v)   { this.sleepIn = v; return this; }
        public Builder sleepOut(@Nullable String v)  { this.sleepOut = v; return this; }
        public Builder carcass(@Nullable String v)   { this.carcass = v; return this; }
        public Builder roar(@Nullable String v)      { this.roar = v; return this; }
        public Builder eat(@Nullable String v)       { this.eat = v; return this; }
        public Builder eatIn(@Nullable String v)     { this.eatIn = v; return this; }
        public Builder eatOut(@Nullable String v)    { this.eatOut = v; return this; }
        public Builder fly(@Nullable String v)       { this.fly = v; return this; }
        public Builder flyHover(@Nullable String v)  { this.flyHover = v; return this; }

        /** Substitui a lista de idle additives (aleatory, scratch, sniff...). */
        public Builder idleAdditives(String... names) {
            this.additives.clear();
            for (String n : names) if (has(n)) this.additives.add(n);
            return this;
        }

        public GeoAnimalAnimations build() {
            return new GeoAnimalAnimations(idle, walk, swim, swimHover, run, attack, sit, sitIn, sitOut,
                    sleep, sleepIn, sleepOut, carcass, roar, eat, eatIn, eatOut, fly, flyHover, additives);
        }
    }
}
