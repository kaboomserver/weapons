package pw.kaboom.weapons.modules.weapons;

import com.google.errorprone.annotations.DoNotCall;
import net.kyori.adventure.text.Component;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import pw.kaboom.weapons.Main;
import pw.kaboom.weapons.utils.DispensationUtils;

import java.util.List;
import java.util.Optional;

public final class WeaponCannon implements Weapon, Listener {
    private static final NamespacedKey CANNON_INV_KEY =
            new NamespacedKey(Main.plugin(), "cannon");

    @Override
    public String getKey() {
        return "cannon";
    }

    @Override
    public ItemStack getItemStack() {
        final ItemStack weapon = ItemStack.of(Material.DISPENSER);
        weapon.editMeta(meta -> {
            meta.customName(Component.text("Cannon"));
            meta.getPersistentDataContainer()
                    .set(Main.getPdcKey(), PersistentDataType.LIST.strings(), List.of(getKey()));
        });
        return weapon;
    }

    @Override
    public boolean rightClick(final Player player) {
        final ItemStack cannon = getHeldCannon(player).orElse(null);
        if (cannon == null) {
            // huh?????
            return false;
        }
        final byte[] itemBytes = cannon.getPersistentDataContainer()
                .get(CANNON_INV_KEY, PersistentDataType.BYTE_ARRAY);
        if (player.isSneaking()) {
            // if sneaking then open menu
            final InventoryHolder holder = new WeaponCannonInventoryHolder();
            final Inventory cannonInv = holder.getInventory();
            if (itemBytes != null) {
                final ItemStack[] contents = ItemStack.deserializeItemsFromBytes(itemBytes);
                cannonInv.setContents(contents);
            }
            player.openInventory(holder.getInventory());
        } else {
            if (itemBytes == null) {
                player.playSound(
                        player.getLocation(),
                        Sound.BLOCK_DISPENSER_FAIL,
                        SoundCategory.PLAYERS,
                        1,
                        1
                );
                return true;
            }
            final ItemStack[] contents = ItemStack.deserializeItemsFromBytes(itemBytes);

            ItemStack toDispense = null;
            for (final ItemStack content : contents) {
                if (!content.getType().isAir()) {
                    toDispense = content;
                    break;
                }
            }
            if (toDispense == null) {
                player.playSound(player.getLocation(), Sound.BLOCK_DISPENSER_FAIL,
                        SoundCategory.PLAYERS, 1.0f, 1.2f);
                return true;
            }

            DispensationUtils.dispense(player, toDispense, 2);
            if (toDispense.getAmount() > 1) {
                toDispense.setAmount(toDispense.getAmount() - 1);
            }

        }
        return true;
    }


    @EventHandler
    @DoNotCall
    public void onInventoryClose(final InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof WeaponCannonInventoryHolder)) {
            return;
        }
        // Bukkit wtf why is this a HumanEntity
        final ItemStack cannon = getHeldCannon(event.getPlayer())
                .orElseThrow(() -> new IllegalStateException("couldn't find cannon??"));
        cannon.editMeta(meta -> meta.getPersistentDataContainer().set(
                CANNON_INV_KEY,
                PersistentDataType.BYTE_ARRAY,
                ItemStack.serializeItemsAsBytes(event.getInventory().getContents())
        ));
    }

    private Optional<ItemStack> getHeldCannon(final HumanEntity maybeCannonHolder) {
        final ItemStack cannonMain = maybeCannonHolder.getInventory().getItemInMainHand();
        if (isItemHasPdc(cannonMain)) {
            return Optional.of(cannonMain);
        }
        final ItemStack cannonOff = maybeCannonHolder.getInventory().getItemInOffHand();
        if (isItemHasPdc(cannonOff)) {
            return Optional.of(cannonOff);
        }
        return Optional.empty();
    }

    private boolean isItemHasPdc(final ItemStack maybeItem) {
        final List<String> maybePdc = maybeItem.getPersistentDataContainer()
                .get(Main.getPdcKey(), PersistentDataType.LIST.strings());
        if (maybePdc == null) {
            return false;
        }
        return maybePdc.contains(getKey());
    }

    private static final class WeaponCannonInventoryHolder implements InventoryHolder {
        private final Inventory inventory;

        private WeaponCannonInventoryHolder() {
            this.inventory = Bukkit.createInventory(
                    this,
                    InventoryType.DISPENSER,
                    Component.text("Cannon")
            );
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
}
