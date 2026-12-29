package rtgpworldtree;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.fml.common.IWorldGenerator;

import net.celestiald.cavebiomes.api.WorldHeightAPI;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import rtg.world.gen.SkyRailwaySupport;

/**
 * 世界树的生成入口。
 *
 * <p>1.12.2 的 Forge 在 {@code Chunk.populate} 里通过 {@code GameRegistry.generateWorld(...)} 调
 * {@link IWorldGenerator}（任何区块生成器都一样，RTG 世界也走这条路）。
 *
 * <p>树的位置：世界出生点外 {@link RTGPWorldTree#distance} 格；方向由世界种子决定 → 每张存档
 * 只有一棵 —— 这棵树的所有区块都用同一份 {@link WorldTreePlan} 来画。
 */
public class WorldTreeGenerator implements IWorldGenerator {

    private static final Logger LOGGER = LogManager.getLogger("RTGP-WorldTree");

    /** worldSeed → 计划（进程内缓存；下次进世界重建，结果相同）。 */
    private static final Map<Long, WorldTreePlan> PLANS = new HashMap<Long, WorldTreePlan>();
    /** 放不下（baseY 太高）的种子，别每个区块都重试一遍。 */
    private static final Set<Long> SKIPPED = new HashSet<Long>();
    /** 解析 baseY 时 getChunk 可能递归回调本生成器 → 挡住。 */
    private static final ThreadLocal<Boolean> RESOLVING = new ThreadLocal<Boolean>();

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator chunkGenerator, IChunkProvider chunkProvider) {

        try {
            if (!RTGPWorldTree.enabled || world == null || world.isRemote) return;
            if (world.provider.getDimension() != 0) return;
            if (!SkyRailwaySupport.isActive(world)) return; // 只在 RTGP-SkyRailway 的扩展高度世界

            generateTree(world, chunkX, chunkZ);
        } catch (Throwable t) {
            LOGGER.error("[RTGP-WT] world tree generation failed", t);
        }
    }

    private void generateTree(World world, int chunkX, int chunkZ) {

        final long seed = world.getSeed();
        if (SKIPPED.contains(seed)) return;

        WorldTreePlan plan = PLANS.get(seed);

        if (plan == null) {
            if (Boolean.TRUE.equals(RESOLVING.get())) return; // 递归回调：外层解析完会补画
            RESOLVING.set(Boolean.TRUE);
            try {
                plan = buildPlan(world, seed);
            } finally {
                RESOLVING.set(Boolean.FALSE);
            }
            if (plan == null) {
                SKIPPED.add(seed);
                return;
            }
            PLANS.put(seed, plan);

            // 解析 baseY 时可能把中心区块生成/填充了（它的回调被上面的 guard 挡掉）→ 这里补画一次
            if (chunkX != (plan.cx >> 4) || chunkZ != (plan.cz >> 4)) {
                WorldTreePainter.paintChunk(world, plan.cx >> 4, plan.cz >> 4, plan, RTGPWorldTree.glowFruit);
            }
        }

        if (!plan.intersectsChunk(chunkX, chunkZ)) return;
        WorldTreePainter.paintChunk(world, chunkX, chunkZ, plan, RTGPWorldTree.glowFruit);
    }

    /** 树的中心（cx, cz）：世界出生点 + 种子角度 × distance。不加载区块。 */
    public static int[] treeCenter(World world) {
        final BlockPos spawn = world.getSpawnPoint();
        final Random rnd = new Random(world.getSeed() * 0x9E3779B97F4A7C15L + 0x5EEDL);
        final double angle = rnd.nextDouble() * Math.PI * 2.0;
        final int cx = spawn.getX() + (int) Math.round(Math.cos(angle) * RTGPWorldTree.distance);
        final int cz = spawn.getZ() + (int) Math.round(Math.sin(angle) * RTGPWorldTree.distance);
        return new int[]{cx, cz};
    }

    private WorldTreePlan buildPlan(World world, long seed) {

        final int[] c = treeCenter(world);
        final int cx = c[0];
        final int cz = c[1];

        // 中心区块（可能还没生成 → 这里触发它生成，只发生一次）
        final Chunk center = world.getChunk(cx >> 4, cz >> 4);
        if (center == null) return null;

        final int maxY = WorldHeightAPI.getMaxY();

        int baseY = -1;
        for (int y = maxY - 1; y > 0; y--) {
            if (center.getBlockState(cx & 15, y, cz & 15).getMaterial().isSolid()) {
                baseY = y + 1;
                break;
            }
        }
        if (baseY < 0) baseY = 64;

        if (maxY - 24 - baseY < 40) {
            LOGGER.info("[RTGP-WT] no room for the world tree at x={}, z={} (baseY={}, maxY={})", cx, cz, baseY, maxY);
            return null;
        }

        final WorldTreePlan plan = WorldTreePlan.build(seed, cx, cz, baseY, RTGPWorldTree.height, maxY);
        LOGGER.info("[RTGP-WT] world tree: x={}, z={}, baseY={}, height={}", cx, cz, baseY, plan.height);
        return plan;
    }
}
