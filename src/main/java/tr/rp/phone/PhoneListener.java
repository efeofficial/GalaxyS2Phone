package com.galaxys2.phone.listeners;

import com.galaxys2.phone.GalaxyS2Phone;
import com.galaxys2.phone.gui.PhoneGUI;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PhoneListener implements Listener {

    private final GalaxyS2Phone plugin;
    // Telefon acikken oyuncunun kendi envanterini guvenle saklayan hafiza
    private final Map<UUID, ItemStack[]> savedInventories = new HashMap<>();

    public PhoneListener(GalaxyS2Phone plugin) {
        this.plugin = plugin;
    }

    // Sag tik ile telefonu acma
    @EventHandler
    public void onPhoneInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        ItemStack item = event.getItem();
        if (item == null || item.getType() != Material.PAPER || !item.hasItemMeta()) {
            return;
        }

        ItemMeta meta = item.getItemMeta();
        // Galaxy S2 CustomModelData kontrolu (1001)
        if (meta.hasCustomModelData() && meta.getCustomModelData() == 1001) {
            event.setCancelled(true);
            Player player = event.getPlayer();
            hidePlayerInventory(player);
            PhoneGUI.openHomeScreen(player);
            player.playSound(player.getLocation(), "phone.touch", 1.0f, 1.0f);
        }
    }

    // Telefon ekranindaki uygulamalara ve alt fiziksel tuslara tiklama
    @EventHandler
    public void onPhoneClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        // Eger oyuncunun envanteri telefon icin gizlendiyse tum tiklamalari kilitle (esya calinmasini onler)
        if (!savedInventories.containsKey(player.getUniqueId())) {
            return;
        }

        event.setCancelled(true);
        int slot = event.getRawSlot();

        // 1. ALT FIZIKSEL TUSLAR (6. Satir)
        if (slot == 47) {
            // Sol Tus: Secenekler / Ayarlar
            PhoneGUI.openSettingsApp(player);
            player.playSound(player.getLocation(), "phone.touch", 1.0f, 1.0f);
            return;
        } else if (slot == 49) {
            // Orta Tus: Ana Ekran (Home)
            PhoneGUI.openHomeScreen(player);
            player.playSound(player.getLocation(), "phone.touch", 1.0f, 1.0f);
            return;
        } else if (slot == 51) {
            // Sag Tus: Geri Don / Ana Ekrana Don
            PhoneGUI.openHomeScreen(player);
            player.playSound(player.getLocation(), "phone.lock", 1.0f, 1.0f);
            return;
        }

        // 2. ANA EKRAN UYGULAMA IKONLARI (Ust satir: 11-15, Alt satir: 20-22)
        switch (slot) {
            case 11 -> {
                PhoneGUI.openMessagesApp(player);
                player.playSound(player.getLocation(), "phone.touch", 1.0f, 1.0f);
            }
            case 12 -> {
                PhoneGUI.openAdsApp(player);
                player.playSound(player.getLocation(), "phone.touch", 1.0f, 1.0f);
            }
            case 13 -> {
                PhoneGUI.openSocialApp(player);
                player.playSound(player.getLocation(), "phone.touch", 1.0f, 1.0f);
            }
            case 14 -> {
                PhoneGUI.openMapsApp(player);
                player.playSound(player.getLocation(), "phone.touch", 1.0f, 1.0f);
            }
            case 15 -> {
                PhoneGUI.openMusicApp(player);
                player.playSound(player.getLocation(), "phone.touch", 1.0f, 1.0f);
            }
            case 20 -> {
                PhoneGUI.openSnakeApp(player);
                player.playSound(player.getLocation(), "phone.touch", 1.0f, 1.0f);
            }
            case 21 -> {
                PhoneGUI.openBankApp(player);
                player.playSound(player.getLocation(), "phone.touch", 1.0f, 1.0f);
            }
            case 22 -> {
                PhoneGUI.openSettingsApp(player);
                player.playSound(player.getLocation(), "phone.touch", 1.0f, 1.0f);
            }
        }
    }

    // Telefon tamamen kapatildiginda (ESC ile) oyuncunun envanterini geri yukle
    @EventHandler
    public void onPhoneClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }

        // Uygulama arasi gecislerde (OPEN_NEW) envanteri geri yukleme, sadece tamamen kapatilinca geri yukle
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

    // Yardimci Metotlar: Envanteri Gizle ve Geri Yukle
    public void hidePlayerInventory(Player player) {
        if (!savedInventories.containsKey(player.getUniqueId())) {
            savedInventories.put(player.getUniqueId(), player.getInventory().getContents().clone());
            player.getInventory().clear();
        }
    }

    public void restorePlayerInventory(Player player) {
        if (savedInventories
