package fr.amethyste.spawners.fix;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.VoxelShape;

import java.util.Set;

/**
 * Si la hitbox d'un mob fraîchement apparu chevauche des blocs, le déplace vers
 * la position libre la plus proche (ou le supprime si aucune n'existe).
 */
public final class SpawnSafetyListener implements Listener {

    private static final double STEP = 0.5;

    private final JavaPlugin plugin;
    private final Set<EntityType> types;
    private final Set<EntityType> excluded;
    private final Set<SpawnReason> ignoredReasons;
    private final double radius;
    private final double up;
    private final double down;
    private final boolean removeOnFailure;

    public SpawnSafetyListener(JavaPlugin plugin, MobFixes fixes) {
        this.plugin = plugin;
        FileConfiguration cfg = plugin.getConfig();
        String base = "mob-fixes.spawn-safety.";
        this.types = fixes.parseEnums(EntityType.class, MobFixes.list(cfg, base + "types", java.util.List.of()));
        this.excluded = fixes.parseEnums(EntityType.class, MobFixes.list(cfg, base + "excluded-types", MobFixes.defaultExcluded()));
        this.ignoredReasons = fixes.parseEnums(SpawnReason.class, MobFixes.list(cfg, base + "ignored-reasons", MobFixes.defaultIgnoredReasons()));
        this.radius = cfg.getDouble(base + "search-radius", 3.0);
        this.up = cfg.getDouble(base + "search-up", 3.0);
        this.down = cfg.getDouble(base + "search-down", 1.0);
        this.removeOnFailure = !"KEEP".equalsIgnoreCase(cfg.getString(base + "on-failure", "REMOVE"));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        LivingEntity entity = event.getEntity();
        if (ignoredReasons.contains(event.getSpawnReason())) return;
        if (excluded.contains(entity.getType())) return;
        if (!types.isEmpty() && !types.contains(entity.getType())) return;
        // L'entité n'est pas encore dans le monde pendant l'event : on vérifie au tick suivant.
        Bukkit.getScheduler().runTask(plugin, () -> fix(entity));
    }

    private void fix(LivingEntity entity) {
        if (!entity.isValid()) return;
        World world = entity.getWorld();
        BoundingBox bb = entity.getBoundingBox();
        if (!collides(world, bb)) return;

        Location origin = entity.getLocation();
        double bestDist = Double.MAX_VALUE;
        double bx = 0, by = 0, bz = 0;
        boolean found = false;

        for (double dx = -radius; dx <= radius; dx += STEP) {
            for (double dz = -radius; dz <= radius; dz += STEP) {
                for (double dy = -down; dy <= up; dy += STEP) {
                    double dist = dx * dx + dy * dy + dz * dz;
                    if (dist >= bestDist) continue;
                    BoundingBox moved = bb.clone().shift(dx, dy, dz);
                    if (collides(world, moved)) continue;
                    bestDist = dist;
                    bx = dx;
                    by = dy;
                    bz = dz;
                    found = true;
                }
            }
        }

        if (found) {
            entity.teleport(origin.clone().add(bx, by, bz));
        } else if (removeOnFailure) {
            entity.remove();
        }
    }

    private static boolean collides(World world, BoundingBox original) {
        BoundingBox bb = original.clone().expand(-1.0E-3);
        int minX = (int) Math.floor(bb.getMinX());
        int maxX = (int) Math.floor(bb.getMaxX());
        int minY = (int) Math.floor(bb.getMinY());
        int maxY = (int) Math.floor(bb.getMaxY());
        int minZ = (int) Math.floor(bb.getMinZ());
        int maxZ = (int) Math.floor(bb.getMaxZ());

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (!world.isChunkLoaded(x >> 4, z >> 4)) return true;
                for (int y = minY; y <= maxY; y++) {
                    Block block = world.getBlockAt(x, y, z);
                    if (block.isPassable()) continue;
                    VoxelShape shape = block.getCollisionShape();
                    for (BoundingBox part : shape.getBoundingBoxes()) {
                        if (part.shift(x, y, z).overlaps(bb)) return true;
                    }
                }
            }
        }
        return false;
    }
}
