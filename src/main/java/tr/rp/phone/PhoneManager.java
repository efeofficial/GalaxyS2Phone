package tr.rp.phone;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class PhoneListener implements Listener {

    private static final Map<UUID, ItemStack[]> savedInventories = new HashMap<>();
    private final GalaxyS2Plugin plugin;

    public PhoneListener(GalaxyS2Plugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPhoneUse(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        ItemStack item = event.getItem();
        if (item == null || item.getType() != Material.PAPER || !item.hasItemMeta()) return;
        if (!item.getItemMeta().hasCustomModelData() || item.getItemMeta().getCustomModelData() != 1001) return;

        event.setCancelled(true);
        Player player = event.getPlayer();
        if (!plugin.getDatabase().isSilent(player.getUniqueId())) {
            player.playSound(player.getLocation(), "phone.lock", 1.0f, 1.0f);
        }
        plugin.getPhoneManager().openHomeScreen(player);
    }

    @EventHandler
    public void onPhoneOpenHide(InventoryOpenEvent event) {
        if (event.getPlayer() instanceof Player player) {
            String title = PlainTextComponentSerializer.plainText().serialize(event.getView().title());
            if (title.contains("\uE001") || title.contains("\uE002")) {
                if (!savedInventories.containsKey(player.getUniqueId())) {
                    savedInventories.put(player.getUniqueId(), player.getInventory().getContents().clone());
                    player.getInventory().clear();
                }
            }
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        String title = PlainTextComponentSerializer.plainText().serialize(event.getView().title());
        if (!title.contains("\uE001") && !title.contains("\uE002")) return;

        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= 54) return;

        PhoneManager pm = plugin.getPhoneManager();
        String app = pm.getCurrentApp(player.getUniqueId());

        // Hardware Bottom Buttons (PhoneManager ile birebir uyumlu: 48, 49, 50)
        if (slot == 48) {
            pm.playTouchSound(player);
            pm.openSettingsApp(player);
            return;
        }
        if (slot == 49 || slot == 50) {
            pm.playTouchSound(player);
            pm.openHomeScreen(player);
            return;
        }

        if ("HOME".equals(app)) {
            pm.playTouchSound(player);
            switch (slot) {
                case 11 -> pm.openMessagesApp(player);
                case 12 -> pm.openAdsApp(player);
                case 13 -> pm.openSocialApp(player);
                case 14 -> pm.openSnakeApp(player);
                case 15 -> pm.openMusicApp(player);
                case 20 -> pm.openMapsApp(player);
                case 21 -> pm.openBankApp(player);
                case 22 -> pm.openSettingsApp(player);
            }
        } else if ("MESSAGES".equals(app) && slot == 13) {
            pm.playTouchSound(player);
            pm.setChatInputMode(player.getUniqueId(), "MSG");
            player.closeInventory();
            player.sendMessage(Component.text("[Telefon] Alıcı numarasını ve mesajını yaz (Örn: 555-1234 Merhaba):", NamedTextColor.GREEN));
        } else if ("ADS".equals(app) && slot == 13) {
            pm.playTouchSound(player);
            pm.setChatInputMode(player.getUniqueId(), "AD");
            player.closeInventory();
            player.sendMessage(Component.text("[Sarı Sayfalar] Yayınlamak istediğin ilanı yaz (Ücret: $250):", NamedTextColor.YELLOW));
        } else if ("SOCIAL".equals(app)) {
            if (slot == 13) {
                pm.playTouchSound(player);
                pm.setChatInputMode(player.getUniqueId(), "SOCIAL");
                player.closeInventory();
                player.sendMessage(Component.text("[FotoGram] Paylaşmak istediğin durumu yaz:", NamedTextColor.LIGHT_PURPLE));
            } else {
                List<String[]> posts = plugin.getDatabase().getPosts();
                int[] slots = {20, 21, 22, 23, 24, 29, 30, 31, 32, 33};
                for (int i = 0; i < Math.min(posts.size(), slots.length); i++) {
                    if (slots[i] == slot) {
                        pm.playTouchSound(player);
                        plugin.getDatabase().likePost(Integer.parseInt(posts.get(i)[0]));
                        pm.openSocialApp(player);
                        break;
                    }
                }
            }
        } else if ("MUSIC".equals(app)) {
            if (slot == 21) {
                pm.playTouchSound(player);
                player.playSound(player.getLocation(), "phone.music_1", 1.0f, 1.0f);
                player.sendMessage(Component.text("[Müzik] Parça 1 çalınıyor...", NamedTextColor.AQUA));
            } else if (slot == 23) {
                pm.playTouchSound(player);
                player.stopSound("phone.music_1");
                player.sendMessage(Component.text("[Müzik] Durduruldu.", NamedTextColor.RED));
            }
        } else if ("BANK".equals(app) && slot == 22) {
            pm.playTouchSound(player);
            pm.setChatInputMode(player.getUniqueId(), "BANK");
            player.closeInventory();
            player.sendMessage(Component.text("[Banka] Alıcı oyuncu adını ve tutarı yaz (Örn: Ahmet 500):", NamedTextColor.GOLD));
        } else if ("SETTINGS".equals(app) && slot == 23) {
            pm.playTouchSound(player);
            plugin.getDatabase().toggleSilent(player.getUniqueId());
            pm.openSettingsApp(player);
        } else if ("SNAKE".equals(app)) {
            pm.handleSnakeControl(player.getUniqueId(), slot);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        plugin.getPhoneManager().stopSnake(event.getPlayer().getUniqueId());
        if (event.getReason() == InventoryCloseEvent.Reason.OPEN_NEW) return;
        if (event.getPlayer() instanceof Player player && savedInventories.containsKey(player.getUniqueId())) {
            player.getInventory().setContents(savedInventories.remove(player.getUniqueId()));
        }
    }

    @EventHandler
    public void onQuitRestore(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        if (savedInventories.containsKey(player.getUniqueId())) {
            player.getInventory().setContents(savedInventories.remove(player.getUniqueId()));
        }
    }

    @EventHandler
    public void onChatInput(AsyncChatEvent event) {
        Player player = event.getPlayer();
        String mode = plugin.getPhoneManager().getChatInputMode(player.getUniqueId());
        if (mode == null) return;

        event.setCancelled(true);
        plugin.getPhoneManager().setChatInputMode(player.getUniqueId(), null);
        String msg = PlainTextComponentSerializer.plainText().serialize(event.message());

        Bukkit.getScheduler().runTask(plugin, () -> {
            if ("MSG".equals(mode)) {
                String[] parts = msg.split(" ", 2);
                if (parts.length < 2) {
                    player.sendMessage(Component.text("Hatalı format! Örnek: 555-1234 Selam", NamedTextColor.RED));
                    return;
                }
                String myNum = plugin.getDatabase().getOrCreatePhoneNumber(player.getUniqueId(), player.getName());
                plugin.getDatabase().saveMessage(myNum, parts[0], parts[1]);
                player.sendMessage(Component.text("SMS gönderildi -> " + parts[0], NamedTextColor.GREEN));
                for (Player target : Bukkit.getOnlinePlayers()) {
                    String tNum = plugin.getDatabase().getOrCreatePhoneNumber(target.getUniqueId(), target.getName());
                    if (tNum.equals(parts[0])) {
                        target.sendMessage(Component.text("[SMS] " + myNum + ": " + parts[1], NamedTextColor.AQUA));
                        if (!plugin.getDatabase().isSilent(target.getUniqueId())) {
                            target.playSound(target.getLocation(), "phone.whistle", 1.0f, 1.0f);
                        }
                    }
                }
                plugin.getPhoneManager().openMessagesApp(player);
            } else if ("AD".equals(mode)) {
                if (plugin.getEconomy().getBalance(player) < 250) {
                    player.sendMessage(Component.text("Yetersiz bakiye! İlan ücreti $250.", NamedTextColor.RED));
                    return;
                }
                plugin.getEconomy().withdrawPlayer(player, 250);
                plugin.getDatabase().saveAd(player.getName(), msg, 250.0);
                Bukkit.broadcast(Component.text("[Sarı Sayfalar] " + player.getName() + ": " + msg, NamedTextColor.YELLOW));
                plugin.getPhoneManager().openAdsApp(player);
            } else if ("SOCIAL".equals(mode)) {
                plugin.getDatabase().savePost(player.getName(), msg);
                player.sendMessage(Component.text("[FotoGram] Gönderin paylaşıldı!", NamedTextColor.LIGHT_PURPLE));
                plugin.getPhoneManager().openSocialApp(player);
            } else if ("BANK".equals(mode)) {
                String[] parts = msg.split(" ");
                if (parts.length < 2) {
                    player.sendMessage(Component.text("Hatalı format! Örnek: Ahmet 500", NamedTextColor.RED));
                    return;
                }
                Player target = Bukkit.getPlayerExact(parts[0]);
                if (target == null) {
                    player.sendMessage(Component.text("Oyuncu çevrimiçi değil!", NamedTextColor.RED));
                    return;
                }
                try {
                    double amount = Double.parseDouble(parts[1]);
                    if (amount <= 0 || plugin.getEconomy().getBalance(player) < amount) {
                        player.sendMessage(Component.text("Geçersiz tutar veya yetersiz bakiye!", NamedTextColor.RED));
                        return;
                    }
                    plugin.getEconomy().withdrawPlayer(player, amount);
                    plugin.getEconomy().depositPlayer(target, amount);
                    player.sendMessage(Component.text("[Banka] " + target.getName() + " hesabına $" + amount + " gönderildi.", NamedTextColor.GREEN));
                    target.sendMessage(Component.text("[Banka] " + player.getName() + " hesabınıza $" + amount + " gönderdi.", NamedTextColor.GREEN));
                    plugin.getPhoneManager().openBankApp(player);
                } catch (NumberFormatException e) {
                    player.sendMessage(Component.text("Lütfen geçerli bir sayı girin!", NamedTextColor.RED));
                }
            }
        });
    }
}
