package pw.kaboom.weapons.modules.weapons;

import com.google.errorprone.annotations.DoNotCall;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;
import pw.kaboom.weapons.Main;

import java.util.List;

public final class WeaponGrasper implements Weapon, Listener {
    private static final NamespacedKey ATTACH_KEY = new NamespacedKey(
            Main.plugin(),
            "grasper_attach"
    );
    private static final NamespacedKey HOOK_KEY = new NamespacedKey(
            Main.plugin(),
            "grasper_hook"
    );

    @Override
    public String getKey() {
        return "grasper";
    }

    @Override
    public ItemStack getItemStack() {
        final ItemStack weapon = ItemStack.of(Material.FISHING_ROD);
        weapon.editMeta(meta -> {
            meta.displayName(Component.text("Grasper"));
            meta.setUnbreakable(true); // can be broken by using it too hard
            meta.getPersistentDataContainer().set(
                    Main.getPdcKey(),
                    PersistentDataType.LIST.strings(),
                    List.of(getKey())
            );
        });
        return weapon;
    }

    @EventHandler
    @DoNotCall
    public void onPlayerFish(final PlayerFishEvent event) {
        final FishHook hook = event.getHook();
        if (event.getState() == PlayerFishEvent.State.FISHING) {
            assert event.getHand() != null : "hand is null in FISHING state?";
            final ItemStack maybeRod = event.getPlayer().getInventory().getItem(event.getHand());
            if (isGrapplerItem(maybeRod)) {
                // it's not a fishing tool
                hook.setApplyLure(false);
                hook.setWaitTime(Integer.MAX_VALUE, Integer.MAX_VALUE);
                // throw it with some extra force
                hook.setVelocity(hook.getVelocity().multiply(2));
                // set a PDC for later
                hook.getPersistentDataContainer().set(
                        HOOK_KEY,
                        PersistentDataType.BYTE,
                        (byte)1
                );
            }
        }
        if (event.getState() == PlayerFishEvent.State.CAUGHT_ENTITY) {
            if (!(isGrapplerHook(hook)) || hook.hasGravity()) {
                return;
            }
            final Player player = event.getPlayer();
            final Location playerLoc = player.getLocation();
            final Location hookLoc = hook.getLocation();
            final Vector direction = hookLoc.toVector().subtract(playerLoc.toVector());
            final double distance = direction.length();
            final Vector velocity = direction.normalize().multiply(Math.min(distance * 0.25, 2.5));
            velocity.setY(Math.max(velocity.getY() + 0.35, 0.4));
            player.setVelocity(velocity);

            final Entity maybeArmorStand = hook.getHookedEntity();
            if (maybeArmorStand != null &&
                    maybeArmorStand.getPersistentDataContainer().has(ATTACH_KEY)) {
                maybeArmorStand.remove();
            }
        }
    }

    @EventHandler
    @DoNotCall
    public void onProjectileHit(final ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof final FishHook hook) ||
                event.getHitBlock() == null ||
                !isGrapplerHook(hook)
        ) {
            return;
        }
        hook.setGravity(false);
        hook.setVelocity(new Vector(0, 0, 0));
        hook.teleport(hook.getLocation());
        final ArmorStand attach = hook.getWorld()
                .spawn(hook.getLocation(), ArmorStand.class, entity -> {
                    entity.setMarker(true);
                    entity.setInvisible(true);
                    entity.getPersistentDataContainer()
                            .set(ATTACH_KEY, PersistentDataType.BYTE, (byte) 1);
                });
        hook.setHookedEntity(attach);
    }

    private boolean isGrapplerHook(final FishHook hook) {
        return hook.getPersistentDataContainer().has(HOOK_KEY, PersistentDataType.BYTE);
    }

    private boolean isGrapplerItem(final ItemStack item) {
        final List<String> maybePdcKey = item.getPersistentDataContainer()
                .get(Main.getPdcKey(), PersistentDataType.LIST.strings());
        return maybePdcKey != null && maybePdcKey.contains(getKey());
    }
}
