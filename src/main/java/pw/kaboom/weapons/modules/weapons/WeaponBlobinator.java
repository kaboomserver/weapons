package pw.kaboom.weapons.modules.weapons;

import net.kyori.adventure.text.Component;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Snowball;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;
import pw.kaboom.weapons.Main;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public final class WeaponBlobinator implements Weapon, Listener {
    private static final NamespacedKey PROJECTILE_KEY = new NamespacedKey(
            Main.plugin(),
            "blobinator_projectile"
    );
    private static final Set<BlockFace> BLOCK_FACES = Set.of(
            BlockFace.NORTH,
            BlockFace.SOUTH,
            BlockFace.WEST,
            BlockFace.EAST,
            BlockFace.UP,
            BlockFace.DOWN

    );
    private static final List<Material> COLORS = List.of(
            Material.BLACK_WOOL,
            Material.BLUE_WOOL,
            Material.BROWN_WOOL,
            Material.CYAN_WOOL,
            Material.GRAY_WOOL,
            Material.GREEN_WOOL,
            Material.LIGHT_BLUE_WOOL,
            Material.LIGHT_GRAY_WOOL,
            Material.LIME_WOOL,
            Material.MAGENTA_WOOL,
            Material.ORANGE_WOOL,
            Material.PINK_WOOL,
            Material.PURPLE_WOOL,
            Material.RED_WOOL,
            Material.WHITE_WOOL,
            Material.YELLOW_WOOL
    );
    private static final int RADIUS = 4;

    @Override
    public String getKey() {
        return "blobinator";
    }

    @Override
    public ItemStack getItemStack() {
        final ItemStack weapon = ItemStack.of(Material.MAGMA_CREAM);
        weapon.editMeta(meta -> {
            meta.displayName(Component.text("Blobinator"));
            meta.getPersistentDataContainer().set(
                    Main.getPdcKey(),
                    PersistentDataType.LIST.strings(),
                    List.of(getKey())
            );
        });
        return weapon;
    }

    @Override
    public boolean leftClick(final Player player) {
        final Location eyeLocation = player.getEyeLocation();
        final Vector velocity = eyeLocation.getDirection().multiply(8);

        player.launchProjectile(Snowball.class, null, snowball -> {
            snowball.getPersistentDataContainer()
                    .set(PROJECTILE_KEY, PersistentDataType.BYTE, (byte) 1);
            snowball.setShooter(player);
            snowball.setVelocity(velocity);
        });

        final World world = player.getWorld();
        final float volume = 1.0F;
        final float pitch = 0.8F;

        world.playSound(eyeLocation, Sound.ITEM_BOTTLE_EMPTY, volume, pitch);
        return true;
    }

    private void createBlobSplash(final World world, final int x, final int y, final int z,
            final Block hitBlock, final Material color) {
        final Location blockLocation = hitBlock.getLocation().add(x, y, z);

        if (blockLocation.distance(hitBlock.getLocation()) <= RADIUS) {
            final Block block = world.getBlockAt(blockLocation);

            if (block.getType() != Material.AIR
                    && block.getType() != Material.CAVE_AIR) {
                for (final BlockFace face : BLOCK_FACES) {
                    if (block.getRelative(face).getType() == Material.AIR
                            || block.getRelative(face).getType() == Material.CAVE_AIR) {
                        block.setType(color);
                    }
                }
            }
        }
    }

    @EventHandler
    private void onProjectileHit(final ProjectileHitEvent event) {
        if (event.getEntityType() != EntityType.SNOWBALL) {
            return;
        }

        final Block hitBlock = event.getHitBlock();
        final Projectile projectile = event.getEntity();

        if (!projectile.getPersistentDataContainer().has(PROJECTILE_KEY)) {
            return;
        }

        if (hitBlock != null) {
            final World world = projectile.getWorld();
            final Material color = COLORS.get(ThreadLocalRandom.current().nextInt(COLORS.size()));

            for (int x = -RADIUS; x < RADIUS; x++) {
                for (int y = -RADIUS; y < RADIUS; y++) {
                    for (int z = -RADIUS; z < RADIUS; z++) {
                        createBlobSplash(world, x, y, z, hitBlock, color);
                    }
                }
            }
        }

        event.setCancelled(true);
    }
}
