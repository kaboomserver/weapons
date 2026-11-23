package pw.kaboom.weapons.utils;

import org.bukkit.*;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.inventory.meta.SpawnEggMeta;
import org.bukkit.util.Vector;

import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;

public final class DispensationUtils {
    private DispensationUtils() {
    }

    private sealed interface Action {
        record LaunchProjectile<T extends Projectile>(
                Class<T> type,
                BiConsumer<T, ItemStack> init
        ) implements Action {
            LaunchProjectile(final Class<T> type) {
                this(type, (_, _) -> {
                });
            }
        }

        record SpawnSnapshot(EntitySnapshot snapshot) implements Action {
        }

        record SpawnEntity(EntityType type) implements Action {
        }

        record LaunchBlock(BlockData data) implements Action {
        }

        record DropItem() implements Action {
        }
    }

    // disgusting hax
    private static final Map<Material, Action> PROJECTILES = Map.ofEntries(
            Map.entry(Material.ARROW, new Action.LaunchProjectile<>(Arrow.class)),
            Map.entry(Material.SPECTRAL_ARROW, new Action.LaunchProjectile<>(SpectralArrow.class)),
            Map.entry(Material.TIPPED_ARROW, new Action.LaunchProjectile<>(Arrow.class, (arrow,
                    item) -> {
                if (item.getItemMeta() instanceof PotionMeta meta) {
                    arrow.setBasePotionType(meta.getBasePotionType());
                    meta.getCustomEffects().forEach(e -> arrow.addCustomEffect(e, true));
                    if (meta.hasColor()) arrow.setColor(meta.getColor());
                }
            })),
            Map.entry(Material.FIREWORK_ROCKET, new Action.LaunchProjectile<>(
                    Firework.class, (fw, item) -> {
                if (item.getItemMeta() instanceof FireworkMeta meta) fw.setFireworkMeta(meta);
            }
            )),
            Map.entry(Material.SNOWBALL, new Action.LaunchProjectile<>(Snowball.class,
                    (p, i) -> p.setItem(i.asOne()))),
            Map.entry(Material.EGG, new Action.LaunchProjectile<>(Egg.class,
                    (p, i) -> p.setItem(i.asOne()))),
            Map.entry(Material.ENDER_PEARL, new Action.LaunchProjectile<>(EnderPearl.class, (p,
                    i) -> p.setItem(i.asOne()))),
            Map.entry(Material.EXPERIENCE_BOTTLE,
                    new Action.LaunchProjectile<>(ThrownExpBottle.class,
                            (p, i) -> p.setItem(i.asOne()))),
            Map.entry(Material.SPLASH_POTION, new Action.LaunchProjectile<>(ThrownPotion.class,
                    (p, i) -> p.setItem(i.asOne()))),
            Map.entry(Material.LINGERING_POTION, new Action.LaunchProjectile<>(ThrownPotion.class
                    , (p, i) -> p.setItem(i.asOne()))),
            Map.entry(Material.FIRE_CHARGE, new Action.LaunchProjectile<>(SmallFireball.class)),
            Map.entry(Material.WIND_CHARGE, new Action.LaunchProjectile<>(WindCharge.class)),
            Map.entry(Material.TRIDENT, new Action.LaunchProjectile<>(Trident.class))
    );

    public static void dispense(final Player player, final ItemStack item, final double speed) {
        final World world = player.getWorld();
        final Vector direction = player.getEyeLocation().getDirection().normalize();
        final Vector velocity = direction.clone().multiply(speed);
        final Location spawnLoc = player.getEyeLocation().add(direction.multiply(0.8));

        switch (resolve(item)) {
            case final Action.LaunchProjectile<?> proj -> {
                launchProjectile(player, item, velocity, proj);
                world.playSound(spawnLoc, Sound.BLOCK_DISPENSER_LAUNCH, SoundCategory.PLAYERS, 1,
                        1.2F);
            }
            case Action.SpawnSnapshot(final EntitySnapshot snapshot) -> {
                snapshot.createEntity(spawnLoc).setVelocity(velocity);
                world.playSound(spawnLoc, Sound.BLOCK_DISPENSER_LAUNCH, SoundCategory.PLAYERS, 1,
                        1.2F);
            }
            case Action.SpawnEntity(final EntityType type) -> {
                world.spawnEntity(spawnLoc, type).setVelocity(velocity);
                world.playSound(spawnLoc, Sound.BLOCK_DISPENSER_LAUNCH, SoundCategory.PLAYERS, 1,
                        1.2F);
            }
            case Action.LaunchBlock(final BlockData data) -> {
                world.spawn(spawnLoc, FallingBlock.class, block -> {
                    block.setBlockData(data);
                    block.setVelocity(velocity);
                });
                world.playSound(spawnLoc, Sound.BLOCK_DISPENSER_LAUNCH, SoundCategory.PLAYERS, 1,
                        1.2F);
            }
            case Action.DropItem() -> {
                world.dropItem(spawnLoc, item.asOne()).setVelocity(velocity);
                world.playSound(spawnLoc, Sound.BLOCK_DISPENSER_DISPENSE, SoundCategory.PLAYERS,
                        1, 1);
            }
        }
    }

    private static <T extends Projectile> void launchProjectile(
            final Player player,
            final ItemStack item,
            final Vector velocity,
            final Action.LaunchProjectile<T> action
    ) {
        final T entity = player.launchProjectile(action.type(), velocity);
        action.init().accept(entity, item);
    }

    private static Action resolve(final ItemStack item) {
        final Material type = item.getType();
        if (PROJECTILES.containsKey(type)) return PROJECTILES.get(type);

        if (item.getItemMeta() instanceof final SpawnEggMeta eggMeta &&
                eggMeta.getSpawnedEntity() != null) {
            return new Action.SpawnSnapshot(eggMeta.getSpawnedEntity());
        }

        final EntityType entity = resolveDefaultEntity(type);
        if (entity != null) return new Action.SpawnEntity(entity);
        if (type.isBlock()) return new Action.LaunchBlock(type.createBlockData());
        return new Action.DropItem();
    }

    private static EntityType resolveDefaultEntity(final Material type) {
        return switch (type) {
            case TNT -> EntityType.TNT;
            case ARMOR_STAND -> EntityType.ARMOR_STAND;
            case END_CRYSTAL -> EntityType.END_CRYSTAL;
            default -> {
                final String name = type.name();
                if (name.endsWith("_SPAWN_EGG")) {
                    yield lookupEntity(name.replace("_SPAWN_EGG", ""));
                }
                if (name.endsWith("_BOAT") || name.endsWith("_RAFT") || name.endsWith("MINECART")) {
                    yield lookupEntity(name);
                }
                yield null;
            }
        };
    }

    private static EntityType lookupEntity(final String name) {
        return Registry.ENTITY_TYPE.get(
                NamespacedKey.minecraft(name.toLowerCase(Locale.ROOT))
        );
    }
}
