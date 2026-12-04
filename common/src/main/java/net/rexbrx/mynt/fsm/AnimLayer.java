package net.rexbrx.mynt.fsm;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public final class AnimLayer<T> {
    record Edge<T>(int from, int to, Predicate<T> when) {}
    final String name; final int blend;
    final List<AnimState> states = new ArrayList<>();
    final List<Edge<T>> edges = new ArrayList<>();

    public AnimLayer(String name, int blendTicks) { this.name = name; this.blend = blendTicks; }

    public AnimLayer<T> state(AnimState s) { states.add(s); return this; }

    /** from == null: de qualquer estado */
    public AnimLayer<T> edge(String from, String to, Predicate<T> when) {
        edges.add(new Edge<>(from == null ? -1 : indexOf(from), indexOf(to), when));
        return this;
    }

    int indexOf(String id) {
        for (int i = 0; i < states.size(); i++) if (states.get(i).id().equals(id)) return i;
        throw new IllegalArgumentException("Estado desconhecido: " + id);
    }
}
