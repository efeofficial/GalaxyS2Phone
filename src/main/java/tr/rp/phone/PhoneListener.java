package tr.rp.phone;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PhoneListener implements Listener {

    private final JavaPlugin plugin;
    private static final Map<UUID, ItemStack[]> savedInventories = new HashMap<>();

    public PhoneListener(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public PhoneListener() {
        this.plugin = JavaPlugin.getProvidingPlugin(PhoneListener.class);
    }

    // Eldeki telefona sag tiklandiginda /telefon komutunu tetikler
    @EventHandler
    public void onPhoneRightClick(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        ItemStack item = event.getItem();
        if (item == null || item.getType() != Material.PAPER || !item.hasItemMeta()) {
            return;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta.hasCustomModelData()) {
            event.setCancelled(true);
            Player player = event.getPlayer();
            player.performCommand("telefon");
        }
    }

    // Telefon veya uygulama menusu acildiginda alt envanteri otomatik gizle
    @EventHandler(priority = EventPriority.HIGH)
    public void onPhoneOpen(InventoryOpenEvent event) {
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }

        String title = event.getView().getTitle();
        if (title.contains("\uE001") || title.contains("\uE002")) {
            hidePlayerInventory(player);
        }
    }

    // Alt fiziksel tuslara (Slot 47, 49, 51) tiklandiginda islevleri calistir
    @EventHandler(priority = EventPriority.LOW)
    public void onBottomButtonsClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        if (!savedInventories.containsKey(player.getUniqueId())) {
            return;
        }

        event.setCancelled(true);
        int slot = event.getRawSlot();

        if (slot == 49) {
            player.playSound(player.getLocation(), "phone.touch", 1.0f, 1.0f);
            Bukkit.getScheduler().runTask(plugin, () -> player.performCommand("telefon"));
        } else if (slot == 51) {
            player.playSound(player.getLocation(), "phone.lock", 1.0f, 1.0f);
            Bukkit.getScheduler().runTask(plugin, () -> player.performCommand("telefon"));
        } else if (slot == 47) {
            player.playSound(player.getLocation(), "phone.touch", 1.0f, 1.0f);
            Bukkit.getScheduler().runTask(plugin, () -> player.performCommand("telefon"));
        }
    }

    // Telefon tamamen kapatildiginda (ESC ile) oyuncunun envanterini geri yukle
    @EventHandler
    public void onPhoneClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }

        if (event.getReason() == InventoryCloseEvent.Reason.OPEN_NEW) {
            return;
        }

        restorePlayerInventory(player);
    }

    // Oyuncu telefon acikken oyundan cikarsa esyalari kaybolmasin diye geri yukle
    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        restorePlayerInventory(event.getPlayer());
    }

    public static void hidePlayerInventory(Player player) {
        if (!savedInventories.containsKey(player.getUniqueId())) {
            savedInventories.put(player.getUniqueId(), player.getInventory().getContents().clone());
            player.getInventory().clear();
        }
    }

    public static void restorePlayerInventory(Player player) {
        if (savedInventories.containsKey(player.getUniqueId())) {
            player.getInventory().setContents(savedInventories.remove(player.getUniqueId()));
            player.playSound(player.getLocation(), "phone.lock", 1.0f, 1.0f);
        }
    }
}
