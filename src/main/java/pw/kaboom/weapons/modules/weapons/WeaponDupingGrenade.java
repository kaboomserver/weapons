package pw.kaboom.weapons.modules.weapons;

import net.kyori.adventure.text.Component;
import org.bukkit.*;
import org.bukkit.entity.Egg;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerEggThrowEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import pw.kaboom.weapons.Main;

public sealed class WeaponDupingGrenade implements Weapon, Listener permits WeaponGrenade {
    protected static final NamespacedKey PROJECTILE_KEY = new NamespacedKey(
            Main.plugin(),
            "dupinggrenade_projectile"
    );
    private static final float EXPLOSION_POWER = 6;

    @Override
    public String getKey() {
        return "dupinggrenade";
    }

    @Override
    public ItemStack getItemStack() {
        final ItemStack weapon = ItemStack.of(Material.EGG);
        weapon.editMeta(meta -> {
            meta.displayName(Component.text("Duplicating Grenade"));
            meta.getPersistentDataContainer().set(
                    PROJECTILE_KEY,
                    PersistentDataType.BYTE,
                    (byte) 1
            );
        });
        return weapon;
    }

    @Override
    public boolean rightClick(final Player player) {
        final Location eyeLocation = player.getEyeLocation();

        player.launchProjectile(Egg.class, null, egg -> {
            egg.getPersistentDataContainer().set(PROJECTILE_KEY, PersistentDataType.BYTE, (byte) 1);
            egg.setShooter(player);
        });

        final World world = player.getWorld();
        final float volume = 1.0F;
        final float pitch = 1.0F;

        world.playSound(eyeLocation, Sound.ENTITY_EGG_THROW, volume, pitch);
        return true;
    }

    @EventHandler
    void onPlayerEggThrow(final PlayerEggThrowEvent event) {
        if (isGrenade(event.getEgg())) {
            event.setHatching(false);
        }
    }

    @EventHandler
    void onProjectileHit(final ProjectileHitEvent event) {
        final Projectile projectile = event.getEntity();
        if (isGrenade(projectile)) {
            final Location location = projectile.getLocation();
            final World world = location.getWorld();

            world.createExplosion(location, EXPLOSION_POWER);
        }
    }

    protected boolean isGrenade(final Projectile projectile) {
        return projectile.getPersistentDataContainer().has(PROJECTILE_KEY, PersistentDataType.BYTE);
    }
}
