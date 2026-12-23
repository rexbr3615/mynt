package net.rexbrx.mynt.server.entity.pathing;

import java.util.function.Predicate;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.rexbrx.mynt.server.entity.core.AnimalBase;
import net.rexbrx.mynt.server.entity.core.AnimalSpec;
/**
 * Funcoes de pathfinding independentes de goal. Escolhem posicao conforme a {@link AnimalSpec.Mobility} do animal:
 * terrestres usam {@link LandRandomPos} do vanilla; aquaticos/voadores/anfibios usam amostragem
 * com verificacao de alcance real pela navegacao.
 */
public final class AnimalPathing {
    private AnimalPathing() {}

    // ------------------------------------------------------------ alcance / caminho

    public static boolean isReachable(Mob mob, BlockPos pos) {
        Path path = mob.getNavigation().createPath(pos, 0);
        return path != null && path.canReach();
    }

    public static boolean isReachable(Mob mob, Vec3 pos) {
        return isReachable(mob, BlockPos.containing(pos));
    }

    /** Comprimento real (em blocos) do caminho ate o alvo, ou -1 se inalcancavel. */
    public static double pathLength(Mob mob, Vec3 target) {
        Path path = mob.getNavigation().createPath(BlockPos.containing(target), 0);
        if (path == null || !path.canReach()) return -1.0D;
        double total = 0.0D;
        Vec3 prev = mob.position();
        for (int i = 0; i < path.getNodeCount(); i++) {
            Node node = path.getNode(i);
            Vec3 cur = node.asVec3();
            total += prev.distanceTo(cur);
            prev = cur;
        }
        return total;
    }

    public static boolean moveTo(Mob mob, Vec3 pos, double speedModifier) {
        return mob.getNavigation().moveTo(pos.x, pos.y, pos.z, speedModifier);
    }

    public static boolean isIdle(Mob mob) {
        PathNavigation nav = mob.getNavigation();
        return nav.isDone();
    }

    // ------------------------------------------------------------ escolha de posicao

    /** Posicao aleatoria para passear (respeita a "casa" do animal). */
    @Nullable
    public static Vec3 findWanderPos(AnimalBase mob, int horizontal, int vertical) {
        return switch (mob.getSpec().mobility()) {
            case GROUND, CLIMBER -> LandRandomPos.getPos(mob, horizontal, vertical);
            case AMPHIBIOUS -> mob.getRandom().nextFloat() < 0.6F
                    ? orElse(LandRandomPos.getPos(mob, horizontal, vertical),
                    () -> sampleReachable(mob, horizontal, vertical, 12, p -> isWater(mob.level(), p)))
                    : orElse(sampleReachable(mob, horizontal, vertical, 12, p -> isWater(mob.level(), p)),
                    () -> LandRandomPos.getPos(mob, horizontal, vertical));
            case SEMI_AQUATIC -> mob.getRandom().nextFloat() < 0.4F
                    ? orElse(sampleReachable(mob, horizontal, vertical, 12, p -> isWaterSurface(mob.level(), p)),
                    () -> LandRandomPos.getPos(mob, horizontal, vertical))
                    : orElse(LandRandomPos.getPos(mob, horizontal, vertical),
                    () -> sampleReachable(mob, horizontal, vertical, 12, p -> isWaterSurface(mob.level(), p)));
            case WATER -> sampleReachable(mob, horizontal, vertical, 16, p -> isWater(mob.level(), p));
            case FLYING -> sampleReachable(mob, horizontal, vertical, 16, p -> isOpenAir(mob.level(), p));
        };
    }

    /** Posicao que se aproxima de {@code target} (ex.: voltar para casa / seguir lider). */
    @Nullable
    public static Vec3 findPosTowards(AnimalBase mob, Vec3 target, int horizontal, int vertical) {
        double current = mob.position().distanceToSqr(target);
        Predicate<BlockPos> closer = p -> Vec3.atCenterOf(p).distanceToSqr(target) < current;
        return switch (mob.getSpec().mobility()) {
            case GROUND, CLIMBER -> LandRandomPos.getPosTowards(mob, horizontal, vertical, target);
            case AMPHIBIOUS -> orElse(LandRandomPos.getPosTowards(mob, horizontal, vertical, target),
                    () -> sampleReachable(mob, horizontal, vertical, 12, p -> isWater(mob.level(), p) && closer.test(p)));
            case SEMI_AQUATIC -> orElse(LandRandomPos.getPosTowards(mob, horizontal, vertical, target),
                    () -> sampleReachable(mob, horizontal, vertical, 12, p -> isWaterSurface(mob.level(), p) && closer.test(p)));
            case WATER -> sampleReachable(mob, horizontal, vertical, 16, p -> isWater(mob.level(), p) && closer.test(p));
            case FLYING -> sampleReachable(mob, horizontal, vertical, 16, p -> isOpenAir(mob.level(), p) && closer.test(p));
        };
    }

    /** Posicao que se afasta de {@code threat} (fuga). */
    @Nullable
    public static Vec3 findPosAwayFrom(AnimalBase mob, Vec3 threat, int horizontal, int vertical) {
        double current = mob.position().distanceToSqr(threat);
        Predicate<BlockPos> farther = p -> Vec3.atCenterOf(p).distanceToSqr(threat) > current;
        return switch (mob.getSpec().mobility()) {
            case GROUND, CLIMBER -> LandRandomPos.getPosAway(mob, horizontal, vertical, threat);
            case AMPHIBIOUS -> orElse(LandRandomPos.getPosAway(mob, horizontal, vertical, threat),
                    () -> sampleReachable(mob, horizontal, vertical, 12, p -> isWater(mob.level(), p) && farther.test(p)));
            // semi-aquatico foge PARA a agua (predadores terrestres nao o seguem) antes de tentar terra
            case SEMI_AQUATIC -> orElse(sampleReachable(mob, horizontal, vertical, 12, p -> isWaterSurface(mob.level(), p) && farther.test(p)),
                    () -> LandRandomPos.getPosAway(mob, horizontal, vertical, threat));
            case WATER -> sampleReachable(mob, horizontal, vertical, 16, p -> isWater(mob.level(), p) && farther.test(p));
            case FLYING -> sampleReachable(mob, horizontal, vertical, 16, p -> isOpenAir(mob.level(), p) && farther.test(p));
        };
    }

    /**
     * Sorteia ate {@code tries} posicoes ao redor do mob e devolve a primeira que passa no filtro,
     * esta dentro da restricao (casa) e e REALMENTE alcancavel pela navegacao do mob.
     */
    @Nullable
    public static Vec3 sampleReachable(Mob mob, int horizontal, int vertical, int tries, Predicate<BlockPos> filter) {
        RandomSource random = mob.getRandom();
        BlockPos origin = mob.blockPosition();
        for (int i = 0; i < tries; i++) {
            BlockPos p = origin.offset(
                    random.nextInt(horizontal * 2 + 1) - horizontal,
                    random.nextInt(vertical * 2 + 1) - vertical,
                    random.nextInt(horizontal * 2 + 1) - horizontal);
            if (mob.hasRestriction() && !mob.isWithinRestriction(p)) continue;
            if (!filter.test(p)) continue;
            if (!isReachable(mob, p)) continue;
            return Vec3.atCenterOf(p);
        }
        return null;
    }

    // ------------------------------------------------------------ consultas de mundo

    public static boolean isWater(LevelReader level, BlockPos pos) {
        return level.getFluidState(pos).is(FluidTags.WATER);
    }

    /** Agua com ar logo acima (posicao de nado na superficie). */
    public static boolean isWaterSurface(LevelReader level, BlockPos pos) {
        return isWater(level, pos) && level.getBlockState(pos.above()).isAir();
    }

    public static boolean isOpenAir(LevelReader level, BlockPos pos) {
        return level.getBlockState(pos).isAir();
    }

    /** Y da superficie (primeiro bloco solido nao-folha) na coluna. */
    public static int surfaceY(LevelReader level, BlockPos pos) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
    }

    private static Vec3 orElse(@Nullable Vec3 value, java.util.function.Supplier<Vec3> fallback) {
        return value != null ? value : fallback.get();
    }
}
