package fr.amethyste.spawners.fix;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Levelled;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;

import java.util.Set;

/**
 * Reproduit la poussée de l'eau vanilla (FlowingFluid#getFlow) pour les mobs
 * qui n'y sont pas soumis par défaut (poissons, calmars...).
 */
public final class FluidPushTask extends BukkitRunnable {

    private static final BlockFace[] HORIZONTAL = {
            BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST
    };
    private static final double FULL_HEIGHT = 8.0 / 9.0;

    private final Set<EntityType> types;
    private final double strength;

    public FluidPushTask(Set<EntityType> types, double strength) {
        this.types = types;
        this.strength = strength;
    }

    @Override
    public void run() {
        if (types.isEmpty()) return;
        for (World world : Bukkit.getWorlds()) {
            for (LivingEntity entity : world.getLivingEntities()) {
                if (!types.contains(entity.getType()) || entity.isDead() || entity.isInsideVehicle()) continue;
                Vector flow = entityFlow(entity);
                if (flow == null) continue;
                entity.setVelocity(entity.getVelocity().add(flow.multiply(strength)));
            }
        }
    }

    private Vector entityFlow(LivingEntity entity) {
        World world = entity.getWorld();
        BoundingBox bb = entity.getBoundingBox();
        int minX = (int) Math.floor(bb.getMinX());
        int maxX = (int) Math.floor(bb.getMaxX() - 1.0E-7);
        int minY = (int) Math.floor(bb.getMinY());
        int maxY = (int) Math.floor(bb.getMaxY() - 1.0E-7);
        int minZ = (int) Math.floor(bb.getMinZ());
        int maxZ = (int) Math.floor(bb.getMaxZ() - 1.0E-7);

        Vector total = new Vector();
        boolean any = false;

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;
                for (int y = minY; y <= maxY; y++) {
                    Block block = world.getBlockAt(x, y, z);
                    if (!isWater(block)) continue;
                    double surface = y + height(block);
                    if (surface < bb.getMinY()) continue;
                    total.add(flowAt(block));
                    any = true;
                }
            }
        }

        if (!any || total.lengthSquared() < 1.0E-8) return null;
        return total.normalize();
    }

    private Vector flowAt(Block block) {
        double h = height(block);
        double fx = 0;
        double fz = 0;

        for (BlockFace face : HORIZONTAL) {
            Block n = block.getRelative(face);
            double nh = isWater(n) ? height(n) : 0;
            double d = 0;
            if (nh == 0) {
                if (n.isPassable()) {
                    Block below = n.getRelative(BlockFace.DOWN);
                    if (isWater(below)) {
                        double bh = height(below);
                        if (bh > 0) d = h - (bh - FULL_HEIGHT);
                    }
                }
            } else {
                d = h - nh;
            }
            if (d != 0) {
                fx += face.getModX() * d;
                fz += face.getModZ() * d;
            }
        }

        Vector v = new Vector(fx, 0, fz);

        if (isFalling(block)) {
            for (BlockFace face : HORIZONTAL) {
                Block n = block.getRelative(face);
                if (!n.isPassable() || !n.getRelative(BlockFace.UP).isPassable()) {
                    if (v.lengthSquared() > 0) v.normalize();
                    v.add(new Vector(0, -6, 0));
                    break;
                }
            }
        }

        if (v.lengthSquared() > 0) v.normalize();
        return v;
    }

    private static boolean isWater(Block block) {
        Material type = block.getType();
        if (type == Material.WATER || type == Material.KELP || type == Material.KELP_PLANT
                || type == Material.SEAGRASS || type == Material.TALL_SEAGRASS
                || type == Material.BUBBLE_COLUMN) {
            return true;
        }
        BlockData data = block.getBlockData();
        return data instanceof Waterlogged w && w.isWaterlogged();
    }

    private static double height(Block block) {
        if (block.getType() == Material.WATER) {
            int level = ((Levelled) block.getBlockData()).getLevel();
            if (level >= 8) return FULL_HEIGHT;
            return (8 - level) / 9.0;
        }
        return FULL_HEIGHT;
    }

    private static boolean isFalling(Block block) {
        return block.getType() == Material.WATER
                && ((Levelled) block.getBlockData()).getLevel() >= 8;
    }
}
