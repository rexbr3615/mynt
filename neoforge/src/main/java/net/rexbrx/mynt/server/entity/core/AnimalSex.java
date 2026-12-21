package net.rexbrx.mynt.server.entity.core;

public enum AnimalSex {
    MALE, FEMALE;

    public AnimalSex opposite() {
        return this == MALE ? FEMALE : MALE;
    }

    public static AnimalSex byId(int id) {
        return id == 0 ? MALE : FEMALE;
    }
}
