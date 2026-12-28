package rtgpworldtree;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import net.celestiald.cavebiomes.api.WorldHeightAPI;

/** 把 {@link WorldTreePlan} 画进一个区块（只动空气/树叶）。 */
public final class WorldTreePainter {

    private WorldTreePainter() {
    }

    private static final IBlockState LOG = Blocks.LOG.getDefaultState();
    private static final IBlockState LEAVES = Blocks.LEAVES.getDefaultState()
            .withProperty(BlockLeaves.CHECK_DECAY, Boolean.FALSE)
            .withProperty(BlockLeaves.DECAYABLE, Boolean.FALSE);
    private static final IBlockState GLOW = Blocks.GLOWSTONE.getDefaultState();

    public static void paintChunk(World world, int chunkX, int chunkZ, WorldTreePlan p, boolean glowFruit) {
        final int x0 = chunkX << 4;
        final int z0 = chunkZ << 4;
        final int x1 = x0 + 15;
        final int z1 = z0 + 15;

        paintTrunk(world, p, x0, z0, x1, z1);
        for (int i = 0; i < p.segments.size(); i++) {
            paintSegment(world, p.segments.get(i), x0, z0, x1, z1);
        }
        for (int i = 0; i < p.blobs.size(); i++) {
            paintBlob(world, p.blobs.get(i), x0, z0, x1, z1, glowFruit);
        }
    }

    private static void paintTrunk(World world, WorldTreePlan p, int x0, int z0, int x1, int z1) {
        final int maxY = WorldHeightAPI.getMaxY();
        for (int y = p.baseY; y <= p.topY && y < maxY; y++) {
            final double t = (y - p.baseY) / (double) p.height;
            final double r = p.trunkRadius(t);
            final double r2 = r * r;
            final int bx0 = Math.max(x0, (int) Math.floor(p.cx - r));
            final int bx1 = Math.min(x1, (int) Math.ceil(p.cx + r));
            final int bz0 = Math.max(z0, (int) Math.floor(p.cz - r));
            final int bz1 = Math.min(z1, (int) Math.ceil(p.cz + r));
            for (int x = bx0; x <= bx1; x++) {
                final double dx = x - p.cx;
                for (int z = bz0; z <= bz1; z++) {
                    final double dz = z - p.cz;
                    if (dx * dx + dz * dz <= r2) {
                        place(world, x, y, z, LOG);
                    }
                }
            }
        }
    }

    private static void paintSegment(World world, WorldTreePlan.Segment s, int x0, int z0, int x1, int z1) {
        final int maxY = WorldHeightAPI.getMaxY();
        final double dx = s.x1 - s.x0;
        final double dy = s.y1 - s.y0;
        final double dz = s.z1 - s.z0;
        final double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        final int steps = Math.max(1, (int) Math.ceil(len / 0.6));
        for (int i = 0; i <= steps; i++) {
            final double u = i / (double) steps;
            final double x = s.x0 + dx * u;
            final double y = s.y0 + dy * u;
            final double z = s.z0 + dz * u;
            final double r = s.r0 + (s.r1 - s.r0) * u;
            final double r2 = r * r;
            final int bx0 = Math.max(x0, (int) Math.floor(x - r));
            final int bx1 = Math.min(x1, (int) Math.ceil(x + r));
            final int by0 = Math.max(0, (int) Math.floor(y - r));
            final int by1 = Math.min(maxY - 1, (int) Math.ceil(y + r));
            final int bz0 = Math.max(z0, (int) Math.floor(z - r));
            final int bz1 = Math.min(z1, (int) Math.ceil(z + r));
            if (bx0 > bx1 || by0 > by1 || bz0 > bz1) continue;
            for (int xx = bx0; xx <= bx1; xx++) {
                final double ddx = xx - x;
                for (int yy = by0; yy <= by1; yy++) {
                    final double ddy = yy - y;
                    for (int zz = bz0; zz <= bz1; zz++) {
                        final double ddz = zz - z;
                        if (ddx * ddx + ddy * ddy + ddz * ddz <= r2) {
                            place(world, xx, yy, zz, LOG);
                        }
                    }
                }
            }
        }
    }

    private static void paintBlob(World world, WorldTreePlan.Blob b, int x0, int z0, int x1, int z1, boolean glowFruit) {
        final int maxY = WorldHeightAPI.getMaxY();
        final int bx0 = Math.max(x0, (int) Math.floor(b.x - b.rx));
        final int bx1 = Math.min(x1, (int) Math.ceil(b.x + b.rx));
        final int bz0 = Math.max(z0, (int) Math.floor(b.z - b.rz));
        final int bz1 = Math.min(z1, (int) Math.ceil(b.z + b.rz));
        final int by0 = Math.max(0, (int) Math.floor(b.y - b.ry));
        final int by1 = Math.min(maxY - 1, (int) Math.ceil(b.y + b.ry));
        if (bx0 > bx1 || by0 > by1 || bz0 > bz1) return;

        final double invRx = 1.0 / b.rx;
        final double invRy = 1.0 / b.ry;
        final double invRz = 1.0 / b.rz;

        for (int x = bx0; x <= bx1; x++) {
            final double nx = (x - b.x) * invRx;
            for (int z = bz0; z <= bz1; z++) {
                final double nz = (z - b.z) * invRz;
                final double nxz = nx * nx + nz * nz;
                if (nxz > 1.0) continue;
                for (int y = by0; y <= by1; y++) {
                    final double ny = (y - b.y) * invRy;
                    if (nxz + ny * ny > 1.0) continue;
                    final int h = hash(x, y, z, b.salt);
                    if ((h & 7) == 0) continue; // 12.5% 空洞 —— 树冠更毛、更自然
                    if (glowFruit && (h & 0x7FF) == 77) {
                        place(world, x, y, z, GLOW);
                    } else {
                        place(world, x, y, z, LEAVES);
                    }
                }
            }
        }
    }

    private static void place(World world, int x, int y, int z, IBlockState state) {
        final BlockPos pos = new BlockPos(x, y, z);
        final Block cur = world.getBlockState(pos).getBlock();
        if (cur == Blocks.AIR || cur == Blocks.LEAVES) {
            world.setBlockState(pos, state, 2);
        }
    }

    private static int hash(int x, int y, int z, int salt) {
        int h = (x * 73856093) ^ (y * 19349663) ^ (z * 83492791) ^ salt;
        h ^= (h >>> 13);
        h *= 0x5bd1e995;
        h ^= (h >>> 15);
        return h;
    }
}
