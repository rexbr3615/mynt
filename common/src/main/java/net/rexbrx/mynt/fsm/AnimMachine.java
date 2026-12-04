package net.rexbrx.mynt.fsm;

final class AnimMachine<T> {
    private final AnimLayer<T> layer;
    private int current, lock;
    AnimMachine(AnimLayer<T> layer) { this.layer = layer; }

    int tick(T owner) {
        if (lock > 0) { lock--; return current; }
        for (var e : layer.edges) {
            if ((e.from() < 0 || e.from() == current) && e.to() != current && e.when().test(owner)) {
                current = e.to();
                lock = layer.states.get(current).lockTicks();
                break;
            }
        }
        return current;
    }
}
