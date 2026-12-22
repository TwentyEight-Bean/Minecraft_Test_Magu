package com.gurafruit.skill;

import com.magufruit.config.MaguConfig;
import com.magufruit.skill.VolcanicTerrainDestroyer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * He thong pha huy dia chat cho Gura Gura no Mi (v3.1):
 *  1) carveMeteorCrater   : Ho cau lom 360 do nhu thien thach dam xuong (R=20b, sau 12b) + vanh mieng ho + dung flag 2 chong lag!
 *  2) carveSeismicCrater  : Ho chan dong lom chom tu nhien cho cac chieu [Z]/[X]/[C]/[G]/[F] Dive.
 *  3) sweepTsunamiPath    : Quet sach toan bo be ngang 20b cho Song Than [V] (don ca cay go, la, co, hoa, hang rao & u dat can duong).
 */
public final class TectonicTerrainDestroyer {
    private TectonicTerrainDestroyer() {}

    /**
     * DAO HO THIEN THACH HINH CAU LOM 360 DO CHO ULTIMATE [R] SHIMA YURASHI:
     *  - Tron deu ca 2 ben Trai & Phai theo phuong trinh ban cau: depth(r) = maxDepth * sqrt(1 - (r/R)^2).
     *  - Don sach toan bo cay coi, doi dat, block phia tren mat san trong ban kinh ho (len +22 block).
     *  - Tao vanh mieng ho nang nhe (+1..2 block da vo) o mep ngoai 0.94R..1.12R giong ho thien thach that.
     *  - Dung setBlock flag 2 de tranh bao neighbor-update khi dao ~8,000 block -> muot khong drop TPS!
     */
    public static void carveMeteorCrater(ServerLevel sl, Vec3 center, double radius, double maxDepth) {
        VolcanicTerrainDestroyer.clearFoliageInRadius(sl, center, radius + 5.0);
        if (!MaguConfig.isMapDestructionEnabled()) return;

        double mult = Mth.clamp(MaguConfig.getEffectiveDestructionMultiplier(), 0.45, 1.55);
        double effR = Mth.clamp(radius * mult, 10.0, 27.0);
        double effDepth = Mth.clamp(maxDepth * mult, 5.5, 16.0);

        RandomSource rand = sl.random;
        int outerInt = Mth.ceil(effR * 1.15) + 1;
        int cx = Mth.floor(center.x);
        int baseY = Mth.floor(center.y) - 1; // Cao do mat dat tai tam va cham
        int cz = Mth.floor(center.z);
        int minWorldY = sl.getMinBuildHeight() + 5;
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();

        for (int dx = -outerInt; dx <= outerInt; dx++) {
            for (int dz = -outerInt; dz <= outerInt; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                double ang = Math.atan2(dz, dx);
                // Ria meo tu nhien nhe (~7%) de khong bi qua cung nhung van tron deu 360 do!
                double rLocal = effR * (1.0 + 0.065 * Math.sin(ang * 7.0 + cx * 0.13) + 0.035 * Math.cos(ang * 13.0));
                double norm = dist / rLocal;
                if (norm > 1.14) continue;

                int wx = cx + dx;
                int wz = cz + dz;

                if (norm <= 1.0) {
                    // --- BEN TRONG LONG HO CAU LOM (Phuong trinh ban cau thien thach!) ---
                    double hemi = Math.sqrt(Math.max(0.0, 1.0 - norm * norm));
                    double jitter = (hashNoise(wx, wz) - 0.5) * 1.35;
                    int carveDepth = Math.max(1, (int) Math.round(effDepth * hemi + jitter));
                    int floorY = Math.max(minWorldY, baseY - carveDepth);

                    // 1) Don sach toan bo block tu floorY + 1 len toi baseY + 22 (pha ca doi nui & cay cao!)
                    for (int y = baseY + 22; y > floorY; y--) {
                        mp.set(wx, y, wz);
                        BlockState st = sl.getBlockState(mp);
                        if (!st.isAir() && !VolcanicTerrainDestroyer.isProtectedBlock(sl, mp, st)) {
                            sl.setBlock(mp, Blocks.AIR.defaultBlockState(), 2);
                        }
                    }

                    // 2) Lat day ho & vach long ho bang da vo dia chat (co khe nong ruc o day sau nhat!)
                    for (int layer = 0; layer <= 1; layer++) {
                        int y = floorY - layer;
                        if (y < minWorldY) break;
                        mp.set(wx, y, wz);
                        BlockState st = sl.getBlockState(mp);
                        if (!VolcanicTerrainDestroyer.isProtectedBlock(sl, mp, st)) {
                            BlockState craterMat = pickMeteorCraterBlock(wx, wz, norm, layer == 0, rand);
                            sl.setBlock(mp, craterMat, 2);
                        }
                    }
                } else {
                    // --- VANH MIENG HO THIEN THACH (0.98R .. 1.14R): Nang nhe 1-2 block da vo & don co/cay! ---
                    BlockPos topSolid = findSolidSurfaceNear(sl, wx, baseY + 3, wz);
                    if (topSolid == null) continue;
                    for (int up = 1; up <= 8; up++) {
                        mp.set(wx, topSolid.getY() + up, wz);
                        BlockState ast = sl.getBlockState(mp);
                        if (VolcanicTerrainDestroyer.isSoftFoliage(ast) || ast.is(BlockTags.LEAVES) || ast.is(BlockTags.LOGS)) {
                            sl.setBlock(mp, Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                    double rimFactor = 1.0 - ((norm - 1.0) / 0.14);
                    int rimH = (rimFactor > 0.45 && rand.nextFloat() < 0.72F) ? (rimFactor > 0.78 ? 2 : 1) : 0;
                    for (int h = 1; h <= rimH; h++) {
                        mp.set(wx, topSolid.getY() + h, wz);
                        BlockState cur = sl.getBlockState(mp);
                        if (!VolcanicTerrainDestroyer.isProtectedBlock(sl, mp, cur)) {
                            sl.setBlock(mp, pickSeismicRemnantBlock(wx, wz, norm, rand), 2);
                        }
                    }
                    if (!VolcanicTerrainDestroyer.isProtectedBlock(sl, topSolid, sl.getBlockState(topSolid))) {
                        sl.setBlock(topSolid, pickSeismicRemnantBlock(wx, wz, norm, rand), 2);
                    }
                }
            }
        }
    }

    public static void carveSeismicCrater(ServerLevel sl, Vec3 center, double radius, double maxDepth) {
        VolcanicTerrainDestroyer.clearFoliageInRadius(sl, center, radius + 2.2);
        if (!MaguConfig.isMapDestructionEnabled()) return;

        double mult = Mth.clamp(MaguConfig.getEffectiveDestructionMultiplier(), 0.25, 2.2);
        radius = Mth.clamp(radius * mult, 1.5, 24.0);
        maxDepth = Mth.clamp(maxDepth * mult, 0.6, 6.0);

        RandomSource rand = sl.random;
        int rInt = Mth.ceil(radius + 1.5);
        int cx = Mth.floor(center.x);
        int cy = Mth.floor(center.y);
        int cz = Mth.floor(center.z);

        for (int dx = -rInt; dx <= rInt; dx++) {
            for (int dz = -rInt; dz <= rInt; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                double ang = Math.atan2(dz, dx);
                double jagged = 1.0 + 0.16 * Math.sin(ang * 6.0 + cx * 0.2) + 0.09 * Math.cos(ang * 11.0);
                double norm = dist / (radius * jagged);
                if (norm > 1.05) continue;

                BlockPos topSolid = findSolidSurfaceNear(sl, cx + dx, cy, cz + dz);
                if (topSolid == null) continue;

                for (int up = 1; up <= 4; up++) {
                    BlockPos ab = topSolid.above(up);
                    BlockState ast = sl.getBlockState(ab);
                    if (VolcanicTerrainDestroyer.isSoftFoliage(ast) || ast.is(BlockTags.LEAVES)) {
                        sl.setBlock(ab, Blocks.AIR.defaultBlockState(), 3);
                    }
                }

                double noise = hashNoise(cx + dx, cz + dz);
                double rawDepth = (1.0 - norm * norm) * maxDepth + (noise - 0.45) * 1.4;
                int carveSteps = norm < 0.88 ? Math.max(0, (int) Math.round(rawDepth)) : 0;
                if (norm < 0.78 && Math.abs(Math.sin(ang * 4.0 + noise * 1.4)) < 0.14) {
                    carveSteps += 1;
                }

                BlockPos floorPos = topSolid;
                for (int d = 0; d < carveSteps; d++) {
                    BlockPos p = topSolid.below(d);
                    BlockState st = sl.getBlockState(p);
                    if (VolcanicTerrainDestroyer.isProtectedBlock(sl, p, st)) break;
                    sl.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                    floorPos = p.below();
                }

                BlockState floorSt = sl.getBlockState(floorPos);
                if (!VolcanicTerrainDestroyer.isProtectedBlock(sl, floorPos, floorSt) && floorSt.getFluidState().isEmpty()) {
                    sl.setBlock(floorPos, pickSeismicRemnantBlock(floorPos.getX(), floorPos.getZ(), norm, rand), 3);
                }
            }
        }
    }

    public static void carveSeismicTrench(ServerLevel sl, Vec3 start, Vec3 horizDir, double length, double halfWidth, double depth) {
        Vec3 dir = new Vec3(horizDir.x, 0, horizDir.z);
        if (dir.lengthSqr() < 1e-5) dir = new Vec3(0, 0, 1);
        dir = dir.normalize();

        int steps = Math.max(2, (int) Math.ceil(length / 2.2));
        for (int i = 1; i <= steps; i++) {
            double frac = i / (double) steps;
            Vec3 p = start.add(dir.scale(frac * length));
            carveSeismicCrater(sl, p, halfWidth * (0.85 + 0.30 * Math.sin(frac * Math.PI)), depth);
        }
    }

    /**
     * QUET SACH TOAN BO BE NGANG SONG THAN [V] (CLEAR MAP CUC SACH, CHONG CAY COI & U DAT XUYEN SONG!):
     *  - Quet doc theo chieu rong width vuong goc voi moveDir, day 3.5 block doc huong tien.
     *  - Don sach 100% co, hoa, la, THAN CAY GO (LOGS), hang rao, tuyet, bui ram.
     *  - Bao nhe cac u dat/co/cat nho cao hon mat dat trung binh de duong song phang muot va ro net!
     *  - TUYET DOI khong dat block nuoc nguon vinh vien gay ngap map; bao ve Bedrock & TileEntity.
     */
    public static void sweepTsunamiPath(ServerLevel sl, Vec3 center, Vec3 moveDir, double width) {
        Vec3 fwd = new Vec3(moveDir.x, 0, moveDir.z);
        if (fwd.lengthSqr() < 1e-5) fwd = new Vec3(0, 0, 1);
        fwd = fwd.normalize();
        Vec3 side = new Vec3(-fwd.z, 0, fwd.x);

        double halfW = width * 0.52;
        int centerY = Mth.floor(center.y);
        boolean allowDestroy = MaguConfig.isMapDestructionEnabled();
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();

        for (double s = -halfW; s <= halfW; s += 1.0) {
            for (double f = -1.5; f <= 2.0; f += 1.0) {
                int wx = Mth.floor(center.x + side.x * s + fwd.x * f);
                int wz = Mth.floor(center.z + side.z * s + fwd.z * f);

                BlockPos ground = findSolidSurfaceNear(sl, wx, centerY, wz);
                int gy = (ground != null) ? ground.getY() : (centerY - 1);

                // Don sach co, hoa, la, hang rao, than cay go phia tren mat dat (len +12 block)
                for (int y = gy + 1; y <= gy + 12; y++) {
                    mp.set(wx, y, wz);
                    BlockState st = sl.getBlockState(mp);
                    if (st.isAir() || VolcanicTerrainDestroyer.isProtectedBlock(sl, mp, st)) continue;
                    if (VolcanicTerrainDestroyer.isSoftFoliage(st)
                            || st.is(BlockTags.LEAVES)
                            || (allowDestroy && (st.is(BlockTags.LOGS) || st.is(BlockTags.FENCES) || st.is(BlockTags.WALLS)))) {
                        sl.setBlock(mp, Blocks.AIR.defaultBlockState(), 2);
                    }
                }

                // Khi bat pha map: bao phang cac u dat/co/cat nho cao hon muc song (1..2 block) & lam uot mat dat
                if (allowDestroy && ground != null) {
                    BlockState gs = sl.getBlockState(ground);
                    boolean isSoftGround = gs.is(Blocks.GRASS_BLOCK) || gs.is(Blocks.DIRT) || gs.is(Blocks.SAND)
                            || gs.is(Blocks.PODZOL) || gs.is(Blocks.MYCELIUM);
                    if (!VolcanicTerrainDestroyer.isProtectedBlock(sl, ground, gs) && isSoftGround) {
                        if (gy > centerY && gy <= centerY + 2) {
                            // Bao phang u dat go ghe can duong song!
                            sl.setBlock(ground, Blocks.AIR.defaultBlockState(), 2);
                            BlockPos under = ground.below();
                            if (!VolcanicTerrainDestroyer.isProtectedBlock(sl, under, sl.getBlockState(under))) {
                                sl.setBlock(under, Blocks.GRAVEL.defaultBlockState(), 2);
                            }
                        } else if (sl.random.nextFloat() < 0.35F) {
                            sl.setBlock(ground, sl.random.nextBoolean() ? Blocks.GRAVEL.defaultBlockState() : Blocks.COARSE_DIRT.defaultBlockState(), 2);
                        }
                    }
                }
            }
        }
    }

    private static BlockState pickMeteorCraterBlock(int x, int z, double norm, boolean surfaceLayer, RandomSource rand) {
        double vein = Math.sin(x * 0.35 + z * 0.29) * Math.cos(x * 0.25 - z * 0.37);
        float r = rand.nextFloat();
        // O day ho sau nhat (norm < 0.32): vai ven obsidian/deepslate chay nong tao cam giac thien thach!
        if (surfaceLayer && norm < 0.30 && vein > 0.45 && r < 0.55F) {
            return r < 0.22F ? Blocks.MAGMA_BLOCK.defaultBlockState() : Blocks.OBSIDIAN.defaultBlockState();
        }
        if (r < 0.32F) return Blocks.COBBLED_DEEPSLATE.defaultBlockState();
        if (r < 0.52F) return Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState();
        if (r < 0.70F) return Blocks.BLACKSTONE.defaultBlockState();
        if (r < 0.84F) return Blocks.BASALT.defaultBlockState();
        if (r < 0.94F) return Blocks.COBBLESTONE.defaultBlockState();
        return Blocks.GRAVEL.defaultBlockState();
    }

    private static BlockState pickSeismicRemnantBlock(int x, int z, double normDist, RandomSource rand) {
        float r = rand.nextFloat();
        if (r < 0.26F) return Blocks.COBBLED_DEEPSLATE.defaultBlockState();
        if (r < 0.46F) return Blocks.COBBLESTONE.defaultBlockState();
        if (r < 0.62F) return Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState();
        if (r < 0.76F) return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        if (r < 0.88F) return Blocks.GRAVEL.defaultBlockState();
        return normDist > 0.7 ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.BASALT.defaultBlockState();
    }

    private static BlockPos findSolidSurfaceNear(ServerLevel sl, int x, int approxY, int z) {
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        for (int y = approxY + 6; y >= approxY - 8; y--) {
            mp.set(x, y, z);
            BlockState st = sl.getBlockState(mp);
            if (st.blocksMotion() && !st.is(BlockTags.LEAVES) && !st.is(BlockTags.LOGS)) {
                BlockState ab = sl.getBlockState(mp.above());
                if (!ab.blocksMotion() || ab.is(BlockTags.LEAVES) || ab.is(BlockTags.LOGS)) {
                    return mp.immutable();
                }
            }
        }
        return null;
    }

    private static double hashNoise(int x, int z) {
        int n = x * 374761393 + z * 668265263;
        n = (n ^ (n >> 13)) * 1274126177;
        return ((n ^ (n >> 16)) & 0x7FFFFFFF) / (double) 0x7FFFFFFF;
    }
}
