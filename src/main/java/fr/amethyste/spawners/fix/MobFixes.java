package fr.amethyste.spawners.fix;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Correctifs de mobs intégrés à AmethysteSpawners :
 *  - poussée de l'eau pour les mobs aquatiques ;
 *  - anti-suffocation au spawn (déplacement vers un espace libre).
 * Configuration : section "mob-fixes" de config.yml (valeurs par défaut si absente).
 */
public final class MobFixes {

    private static final List<String> DEFAULT_FLUID_TYPES = List.of(
            "COD", "SALMON", "TROPICAL_FISH", "PUFFERFISH", "TADPOLE",
            "SQUID", "GLOW_SQUID", "DOLPHIN", "GUARDIAN", "ELDER_GUARDIAN");
    private static final List<String> DEFAULT_EXCLUDED = List.of("SHULKER");
    private static final List<String> DEFAULT_IGNORED_REASONS = List.of("SPAWNER_EGG", "DISPENSE_EGG", "COMMAND");

    private final JavaPlugin plugin;
    private BukkitTask fluidTask;

    public MobFixes(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        FileConfiguration cfg = plugin.getConfig();

        if (cfg.getBoolean("mob-fixes.fluid-push.enabled", true)) {
            Set<EntityType> types = parseEnums(EntityType.class, list(cfg, "mob-fixes.fluid-push.types", DEFAULT_FLUID_TYPES));
            int interval = Math.max(1, cfg.getInt("mob-fixes.fluid-push.interval-ticks", 1));
            double strength = cfg.getDouble("mob-fixes.fluid-push.strength", 0.014) * interval;
            fluidTask = new FluidPushTask(types, strength).runTaskTimer(plugin, 20L, interval);
        }

        if (cfg.getBoolean("mob-fixes.spawn-safety.enabled", true)) {
            plugin.getServer().getPluginManager().registerEvents(new SpawnSafetyListener(plugin, this), plugin);
        }
    }

    public void stop() {
        if (fluidTask != null) {
            fluidTask.cancel();
            fluidTask = null;
        }
    }

    static List<String> list(FileConfiguration cfg, String path, List<String> def) {
        return cfg.contains(path) ? cfg.getStringList(path) : def;
    }

    static List<String> defaultExcluded() {
        return DEFAULT_EXCLUDED;
    }

    static List<String> defaultIgnoredReasons() {
        return DEFAULT_IGNORED_REASONS;
    }

    <E extends Enum<E>> Set<E> parseEnums(Class<E> clazz, List<String> names) {
        Set<E> set = EnumSet.noneOf(clazz);
        for (String name : names) {
            try {
                set.add(Enum.valueOf(clazz, name.trim().toUpperCase()));
            } catch (IllegalArgumentException ex) {
                plugin.getLogger().warning("Valeur inconnue ignorée : " + name + " (" + clazz.getSimpleName() + ")");
            }
        }
        return set;
    }
}
