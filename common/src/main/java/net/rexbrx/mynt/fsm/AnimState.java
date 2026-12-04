package net.rexbrx.mynt.fsm;

import net.rexbrx.mynt.geckolib.animation.RawAnimation;

public record AnimState(String id, RawAnimation anim, int lockTicks) {
    public static AnimState loop(String id, String anim) {
        return new AnimState(id, RawAnimation.begin().thenLoop(anim), 0);
    }
    public static AnimState once(String id, String anim, int lockTicks) {
        return new AnimState(id, RawAnimation.begin().thenPlay(anim), lockTicks);
    }
}