package net.rexbrx.mynt.server.entity.data;

public enum AnimalDnaPurity {
    NONE, INPURE, PURE, HYBRID;

    public static AnimalDnaPurity byId(int id) {
        AnimalDnaPurity[] v = values();
        return v[Math.floorMod(id, v.length)];
    }
}
