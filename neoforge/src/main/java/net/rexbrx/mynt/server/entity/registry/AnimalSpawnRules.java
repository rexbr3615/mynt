package net.rexbrx.mynt.server.entity.registry;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ServerLevelAccessor;

/** Regras de spawn prontas (use como method reference em {@code AnimalEntryBuilder#spawnRules}). */
public final class AnimalSpawnRules {
    private AnimalSpawnRules() {}

    /** Chao de animais (grama etc.) + luz suficiente. */
    public static <T extends Mob> boolean onGround(EntityType<T> type, ServerLevelAccessor level,
                                                   MobSpawnType reason, BlockPos pos, RandomSource random) {
        return level.getBlockState(pos.below()).is(BlockTags.ANIMALS_SPAWNABLE_ON)
                && level.getRawBrightness(pos, 0) > 8;
    }

    /** Chao de animais, sem exigir luz (noturnos). */
    public static <T extends Mob> boolean onGroundAnyLight(EntityType<T> type, ServerLevelAccessor level,
                                                           MobSpawnType reason, BlockPos pos, RandomSource random) {
        return level.getBlockState(pos.below()).is(BlockTags.ANIMALS_SPAWNABLE_ON);
    }

    /** Dentro d'agua com agua acima. */
    public static <T extends Mob> boolean inWater(EntityType<T> type, ServerLevelAccessor level,
                                                  MobSpawnType reason, BlockPos pos, RandomSource random) {
        return level.getFluidState(pos).is(FluidTags.WATER) && level.getFluidState(pos.above()).is(FluidTags.WATER);
    }

    /** Ar livre com luz (voadores). */
    public static <T extends Mob> boolean inAir(EntityType<T> type, ServerLevelAccessor level,
                                                MobSpawnType reason, BlockPos pos, RandomSource random) {
        return level.getBlockState(pos).isAir() && level.getRawBrightness(pos, 0) > 8;
    }

    /** Sem restricoes (so use com spawners/ovos). */
    public static <T extends Mob> boolean anywhere(EntityType<T> type, ServerLevelAccessor level,
                                                   MobSpawnType reason, BlockPos pos, RandomSource random) {
        return true;
    }
}
