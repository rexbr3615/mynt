package net.rexbrx.mynt.dynamic_hitboxes;

import java.util.ArrayList;
import java.util.List;

public final class HitboxSet {
    private final List<Hitbox> hitboxes;
    private final boolean keepEntityBox, clientOnly;
    private final double maxReach;

    private HitboxSet(List<Hitbox> h, boolean keep, boolean clientOnly, double maxReach) {
        this.hitboxes = List.copyOf(h);
        this.keepEntityBox = keep;
        this.clientOnly = clientOnly;
        this.maxReach = maxReach;
    }

    public List<Hitbox> hitboxes() { return hitboxes; }
    public boolean keepEntityBox() { return keepEntityBox; }
    public boolean clientOnly() { return clientOnly; }
    public double maxReach() { return maxReach; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private final List<Hitbox> list = new ArrayList<>();
        private boolean keep = true, clientOnly = false;
        private double maxReach = 8.0;

        public Builder add(Hitbox h) { list.add(h); return this; }
        public Builder keepEntityBox(boolean v) { keep = v; return this; }
        public Builder clientOnly() { clientOnly = true; return this; }
        public Builder maxReach(double v) { maxReach = v; return this; }
        public HitboxSet build() { return new HitboxSet(list, keep, clientOnly, maxReach); }
    }
}
