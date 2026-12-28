package rtgpworldtree;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 世界树的确定性几何（同一世界种子 → 同一棵树）。
 * 由 {@link WorldTreeGenerator} 在第一次靠近时构建一次，之后这片区域的所有区块共用。
 */
public final class WorldTreePlan {

    /** 一段枝条（圆柱线段）。 */
    public static final class Segment {
        public final double x0, y0, z0, x1, y1, z1, r0, r1;

        Segment(double x0, double y0, double z0, double x1, double y1, double z1, double r0, double r1) {
            this.x0 = x0; this.y0 = y0; this.z0 = z0;
            this.x1 = x1; this.y1 = y1; this.z1 = z1;
            this.r0 = r0; this.r1 = r1;
        }
    }

    /** 一团树叶（椭球）。 */
    public static final class Blob {
        public final int x, y, z;
        public final double rx, ry, rz;
        public final int salt;

        Blob(int x, int y, int z, double rx, double ry, double rz, int salt) {
            this.x = x; this.y = y; this.z = z;
            this.rx = rx; this.ry = ry; this.rz = rz; this.salt = salt;
        }
    }

    public final int cx, cz, baseY, height, topY;
    public final double trunkR0;

    public final List<Segment> segments = new ArrayList<Segment>();
    public final List<Blob> blobs = new ArrayList<Blob>();

    public int boundMinX, boundMaxX, boundMinZ, boundMaxZ, boundMinY, boundMaxY;

    private WorldTreePlan(int cx, int cz, int baseY, int height) {
        this.cx = cx;
        this.cz = cz;
        this.baseY = baseY;
        this.height = height;
        this.topY = baseY + height;
        this.trunkR0 = Math.max(5.0, Math.min(12.0, height / 26.0));
    }

    /** 主干在高度比例 t（0 = 底，1 = 顶）处的半径。 */
    public double trunkRadius(double t) {
        if (t < 0.0) t = 0.0;
        if (t > 1.0) t = 1.0;
        double r = 1.4 + trunkR0 * Math.pow(1.0 - t, 1.6);
        if (t < 0.05) {
            r += trunkR0 * 0.5 * (1.0 - t / 0.05); // 根部外扩
        }
        return r;
    }

    public boolean intersectsChunk(int chunkX, int chunkZ) {
        final int x0 = chunkX << 4;
        final int z0 = chunkZ << 4;
        return !(x0 + 15 < boundMinX || x0 > boundMaxX || z0 + 15 < boundMinZ || z0 > boundMaxZ);
    }

    public static WorldTreePlan build(long seed, int cx, int cz, int baseY, int wantedHeight, int worldMaxY) {

        int h = Math.min(wantedHeight, worldMaxY - 24 - baseY);
        if (h < 40) h = 40;

        final WorldTreePlan p = new WorldTreePlan(cx, cz, baseY, h);
        final Random rnd = new Random(seed ^ 0x5EEDBEEFL);

        final double tr = p.trunkRadius(0.0);
        p.boundMinX = (int) Math.floor(cx - tr);
        p.boundMaxX = (int) Math.ceil(cx + tr);
        p.boundMinZ = (int) Math.floor(cz - tr);
        p.boundMaxZ = (int) Math.ceil(cz + tr);
        p.boundMinY = baseY;
        p.boundMaxY = p.topY;

        // ---- 枝条：6 层，每层 2~3 根 ----
        final int tiers = 6;
        final double golden = 2.399963229728653;
        for (int i = 0; i < tiers; i++) {
            final double t = 0.30 + 0.52 * i / (tiers - 1);
            final double y0 = baseY + t * p.height;
            final int count = (i % 2 == 0) ? 3 : 2;
            final double baseAng = rnd.nextDouble() * Math.PI * 2.0 + i * golden;

            for (int j = 0; j < count; j++) {
                final double ang = baseAng + j * (Math.PI * 2.0 / count) + (rnd.nextDouble() - 0.5) * 0.4;
                final double len = p.height * (0.12 + 0.10 * rnd.nextDouble());
                final double rise = len * (0.40 + 0.25 * rnd.nextDouble());
                final double dirX = Math.cos(ang);
                final double dirZ = Math.sin(ang);

                final double ex = cx + dirX * len;
                final double ey = y0 + rise;
                final double ez = cz + dirZ * len;

                final double rStart = Math.max(1.2, p.trunkRadius(t) * 0.55);
                final double rEnd = 1.0;

                // 二次贝塞尔（中段略上翘）→ 4 段
                final double mx = cx + dirX * len * 0.5;
                final double my = y0 + rise * 0.15;
                final double mz = cz + dirZ * len * 0.5;

                final int nSeg = 4;
                double px = cx, py = y0, pz = cz;
                for (int k = 1; k <= nSeg; k++) {
                    final double u = k / (double) nSeg;
                    final double v = 1.0 - u;
                    final double qx = v * v * cx + 2.0 * v * u * mx + u * u * ex;
                    final double qy = v * v * y0 + 2.0 * v * u * my + u * u * ey;
                    final double qz = v * v * cz + 2.0 * v * u * mz + u * u * ez;
                    final double ra = rStart + (rEnd - rStart) * ((k - 1) / (double) nSeg);
                    final double rb = rStart + (rEnd - rStart) * (k / (double) nSeg);
                    p.segments.add(new Segment(px, py, pz, qx, qy, qz, ra, rb));
                    p.growBounds(px, py, pz, ra);
                    p.growBounds(qx, qy, qz, rb);
                    px = qx; py = qy; pz = qz;
                }

                // 枝梢叶球
                final double br = Math.min(11.0, len * 0.30 + 2.0);
                p.addBlob((int) Math.floor(ex), (int) Math.floor(ey + 1.0), (int) Math.floor(ez),
                        br, br * 0.65, br, rnd.nextInt());
            }
        }

        // ---- 顶冠 ----
        final double crown = p.height * 0.11;
        p.addBlob(cx, p.topY - 4, cz, crown, crown * 0.62, crown, rnd.nextInt());
        for (int i = 0; i < 3; i++) {
            final double ang = rnd.nextDouble() * Math.PI * 2.0;
            final double off = crown * 0.55;
            final int bx = cx + (int) Math.round(Math.cos(ang) * off);
            final int bz = cz + (int) Math.round(Math.sin(ang) * off);
            final int by = p.topY - 8 - (int) (Math.abs(rnd.nextGaussian()) * 4.0);
            final double r = crown * 0.5;
            p.addBlob(bx, by, bz, r, r * 0.6, r, rnd.nextInt());
        }

        return p;
    }

    private void addBlob(int x, int y, int z, double rx, double ry, double rz, int salt) {
        blobs.add(new Blob(x, y, z, rx, ry, rz, salt));
        boundMinX = Math.min(boundMinX, (int) Math.floor(x - rx));
        boundMaxX = Math.max(boundMaxX, (int) Math.ceil(x + rx));
        boundMinZ = Math.min(boundMinZ, (int) Math.floor(z - rz));
        boundMaxZ = Math.max(boundMaxZ, (int) Math.ceil(z + rz));
        boundMinY = Math.min(boundMinY, (int) Math.floor(y - ry));
        boundMaxY = Math.max(boundMaxY, (int) Math.ceil(y + ry));
    }

    private void growBounds(double x, double y, double z, double r) {
        boundMinX = Math.min(boundMinX, (int) Math.floor(x - r));
        boundMaxX = Math.max(boundMaxX, (int) Math.ceil(x + r));
        boundMinZ = Math.min(boundMinZ, (int) Math.floor(z - r));
        boundMaxZ = Math.max(boundMaxZ, (int) Math.ceil(z + r));
        boundMinY = Math.min(boundMinY, (int) Math.floor(y - r));
        boundMaxY = Math.max(boundMaxY, (int) Math.ceil(y + r));
    }
}
