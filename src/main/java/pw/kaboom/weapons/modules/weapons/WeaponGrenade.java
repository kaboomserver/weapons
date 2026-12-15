package pw.kaboom.weapons.modules.weapons;

import com.google.errorprone.annotations.DoNotCall;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Egg;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import pw.kaboom.weapons.Main;

import java.util.List;

public final class WeaponGrenade extends WeaponDupingGrenade implements Weapon, Listener {
    @Override
    public String getKey() {
        return "grenade";
    }

    @Override
    public ItemStack getItemStack() {
        final ItemStack weapon = super.getItemStack();
        weapon.editMeta(meta -> {
            meta.displayName(Component.text("Grenade"));
            meta.getPersistentDataContainer().set(
                    Main.getPdcKey(),
                    PersistentDataType.LIST.strings(),
                    List.of(getKey())
            );
        });
        return weapon;
    }

    @Override
    public boolean rightClick(final Player player) {
        final Location eyeLocation = player.getEyeLocation();

        player.launchProjectile(Egg.class, null, entity -> {
            entity.setShooter(player);
            entity.getPersistentDataContainer().set(
                    PROJECTILE_KEY,
                    PersistentDataType.BYTE,
                    (byte) 1
            );
        });

        final World world = player.getWorld();
        final float volume = 1.0F;
        final float pitch = 1.0F;

        world.playSound(eyeLocation, Sound.ENTITY_EGG_THROW, volume, pitch);
        return true;
    }

    @Override
    @EventHandler
    @DoNotCall
    void onProjectileHit(final ProjectileHitEvent event) {
        super.onProjectileHit(event);
        if (isGrenade(event.getEntity())) {
            event.getEntity().remove();
        }
    }
}
