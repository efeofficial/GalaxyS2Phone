package tr.rp.phone;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

public class PhoneManager {

    private final GalaxyS2Plugin plugin;
    private final Map<UUID, String> currentApp = new HashMap<>();
    private final Map<UUID, String> chatInputMode = new HashMap<>();
    private final Map<UUID, BukkitTask> snakeTasks = new HashMap<>();
    private final Map<UUID, SnakeSession> snakeSessions = new HashMap<>();

    public PhoneManager(GalaxyS2Plugin plugin) {
        this.plugin = plugin;
    }

    public String getCurrentApp(UUID uuid) {
        return currentApp.getOrDefault(uuid, "HOME");
    }

    public String getChatInputMode(UUID uuid) {
        return chatInputMode.get(uuid);
    }

    public void setChatInputMode(UUID uuid, String mode) {
        if (mode == null) chatInputMode.remove(uuid);
        else chatInputMode.put(uuid, mode);
    }

    public void playTouchSound(Player player) {
        if (!plugin.getDatabase().isSilent(player.getUniqueId())) {
            player.playSound(player.getLocation(), "phone.touch", 1.0f, 1.0f);
        }
    }

    private ItemStack createIcon(int cmd, String name, String... loreLines) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(name));
        meta.setCustomModelData(cmd);
        if (loreLines.length > 0) {
            List<Component> lore = new ArrayList<>();
            for (String line : loreLines) lore.add(Component.text(line));
            meta.lore(lore);
        }
        item.setItemMeta(meta);
        return item;
    }

    private void addHardwareButtons(Inventory inv) {
        inv.setItem(47, createIcon(1000, "§7Seçenekler / Menü"));
        inv.setItem(49, createIcon(1000, "§bAna Ekran (Home)"));
        inv.setItem(51, createIcon(1000, "§cGeri Dön"));
    }

    public void openHomeScreen(Player player) {
        stopSnake(player.getUniqueId());
        currentApp.put(player.getUniqueId(), "HOME");
        String number = plugin.getDatabase().getOrCreatePhoneNumber(player.getUniqueId(), player.getName());

        Component title = Component.text("", NamedTextColor.WHITE);
        Inventory inv = Bukkit.createInventory(null, 54, title);

        // Status info on top invisible slot
        inv.setItem(4, createIcon(1000, "§bGalaxy S II", "§7Numaran: §f" + number, "§7Bakiye: §a$" + plugin.getEconomy().getBalance(player)));

        // App Row 1
        inv.setItem(11, createIcon(1002, "§aMesajlar", "§7SMS gönder ve gelen kutunu oku"));
        inv.setItem(12, createIcon(1003, "§eSarı Sayfalar (İlan)", "§7Ücretli ilan ver ve ilanları gör"));
        inv.setItem(13, createIcon(1004, "§dFotoGram", "§7Durum paylaş, gönderileri beğen"));
        inv.setItem(14, createIcon(1005, "§2Yılan Oyunu", "§7Klasik Snake mini oyunu"));
        inv.setItem(15, createIcon(1006, "§9Müzik Çalar", "§7Dönem müziklerini dinle"));

        // App Row 2
        inv.setItem(20, createIcon(1007, "§3Harita & GPS", "§7Konum ve şehir rehberi"));
        inv.setItem(21, createIcon(1008, "§6Mobil Banka", "§7Bakiye ve para transferi"));
        inv.setItem(22, createIcon(1009, "§7Ayarlar", "§7Hat bilgisi ve sessiz mod"));

        addHardwareButtons(inv);
        player.openInventory(inv);
    }

    public void openMessagesApp(Player player) {
        currentApp.put(player.getUniqueId(), "MESSAGES");
        Inventory inv = Bukkit.createInventory(null, 54, Component.text("", NamedTextColor.WHITE));

        inv.setItem(13, createIcon(1002, "§aYeni Mesaj Gönder", "§7Tıkla ve sohbete:", "§e<Numara> <Mesaj> §7yaz"));

        List<String> msgs = plugin.getDatabase().getMessagesFor(plugin.getDatabase().getOrCreatePhoneNumber(player.getUniqueId(), player.getName()));
        int[] slots = {20, 21, 22, 23, 24, 29, 30, 31, 32, 33};
        for (int i = 0; i < Math.min(msgs.size(), slots.length); i++) {
            inv.setItem(slots[i], createIcon(1002, "§fGelen Mesaj #" + (i + 1), msgs.get(i)));
        }

        addHardwareButtons(inv);
        player.openInventory(inv);
    }

    public void openAdsApp(Player player) {
        currentApp.put(player.getUniqueId(), "ADS");
        Inventory inv = Bukkit.createInventory(null, 54, Component.text("", NamedTextColor.WHITE));

        inv.setItem(13, createIcon(1003, "§eYeni İlan Yayınla (§a$250§e)", "§7Tıkla ve sohbete ilan metnini yaz"));

        List<String> ads = plugin.getDatabase().getAds();
        int[] slots = {20, 21, 22, 23, 24, 29, 30, 31, 32, 33};
        for (int i = 0; i < Math.min(ads.size(), slots.length); i++) {
            inv.setItem(slots[i], createIcon(1003, "§6İlan #" + (i + 1), ads.get(i)));
        }

        addHardwareButtons(inv);
        player.openInventory(inv);
    }

    public void openSocialApp(Player player) {
        currentApp.put(player.getUniqueId(), "SOCIAL");
        Inventory inv = Bukkit.createInventory(null, 54, Component.text("", NamedTextColor.WHITE));

        inv.setItem(13, createIcon(1004, "§dYeni Gönderi Paylaş", "§7Tıkla ve sohbete durumunu yaz"));

        List<String[]> posts = plugin.getDatabase().getPosts();
        int[] slots = {20, 21, 22, 23, 24, 29, 30, 31, 32, 33};
        for (int i = 0; i < Math.min(posts.size(), slots.length); i++) {
            String[] p = posts.get(i);
            inv.setItem(slots[i], createIcon(1004, "§d@" + p[1] + " §7(#" + p[0] + ")", "§f" + p[2], "§c❤ " + p[3] + " Beğeni §7(Beğenmek için tıkla)"));
        }

        addHardwareButtons(inv);
        player.openInventory(inv);
    }

    public void openMusicApp(Player player) {
        currentApp.put(player.getUniqueId(), "MUSIC");
        Inventory inv = Bukkit.createInventory(null, 54, Component.text("", NamedTextColor.WHITE));

        inv.setItem(21, createIcon(1006, "§a▶ Parça 1 Başlat", "§7Samsung Galaxy S II Müzik"));
        inv.setItem(23, createIcon(1006, "§c■ Müziği Durdur", "§7Çalan parçayı kapat"));

        addHardwareButtons(inv);
        player.openInventory(inv);
    }

    public void openMapsApp(Player player) {
        currentApp.put(player.getUniqueId(), "MAPS");
        Inventory inv = Bukkit.createInventory(null, 54, Component.text("", NamedTextColor.WHITE));

        Location loc = player.getLocation();
        inv.setItem(13, createIcon(1007, "§3Mevcut Konumun", "§7X: §f" + loc.getBlockX() + " §7Y: §f" + loc.getBlockY() + " §7Z: §f" + loc.getBlockZ()));
        inv.setItem(21, createIcon(1007, "§bŞehir Merkezi (Spawn)", "§7Koordinat: §f0, 64, 0"));
        inv.setItem(22, createIcon(1007, "§9Polis Departmanı", "§7Koordinat: §f120, 64, -85"));
        inv.setItem(23, createIcon(1007, "§cHastane", "§7Koordinat: §f-95, 64, 140"));

        addHardwareButtons(inv);
        player.openInventory(inv);
    }

    public void openBankApp(Player player) {
        currentApp.put(player.getUniqueId(), "BANK");
        Inventory inv = Bukkit.createInventory(null, 54, Component.text("", NamedTextColor.WHITE));

        double bal = plugin.getEconomy().getBalance(player);
        inv.setItem(13, createIcon(1008, "§6Hesap Bakiyesi", "§a$" + String.format("%.2f", bal)));
        inv.setItem(22, createIcon(1008, "§ePara Transferi Yap", "§7Tıkla ve sohbete:", "§e<OyuncuAdı> <Miktar> §7yaz"));

        addHardwareButtons(inv);
        player.openInventory(inv);
    }

    public void openSettingsApp(Player player) {
        currentApp.put(player.getUniqueId(), "SETTINGS");
        Inventory inv = Bukkit.createInventory(null, 54, Component.text("", NamedTextColor.WHITE));

        String num = plugin.getDatabase().getOrCreatePhoneNumber(player.getUniqueId(), player.getName());
        boolean silent = plugin.getDatabase().isSilent(player.getUniqueId());

        inv.setItem(21, createIcon(1009, "§bSIM Kart & Hat Bilgisi", "§7Sahip: §f" + player.getName(), "§7Numara: §a" + num));
        inv.setItem(23, createIcon(1009, "§eSes Profili", "§7Durum: " + (silent ? "§cSessiz Mod" : "§aSesli (TouchWiz)"), "§7Değiştirmek için tıkla"));

        addHardwareButtons(inv);
        player.openInventory(inv);
    }

    // --- SNAKE MINI-GAME ---
    public void openSnakeApp(Player player) {
        stopSnake(player.getUniqueId());
        currentApp.put(player.getUniqueId(), "SNAKE");
        Inventory inv = Bukkit.createInventory(null, 54, Component.text("", NamedTextColor.WHITE));

        SnakeSession session = new SnakeSession();
        snakeSessions.put(player.getUniqueId(), session);

        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!player.isOnline() || !"SNAKE".equals(getCurrentApp(player.getUniqueId()))) {
                stopSnake(player.getUniqueId());
                return;
            }
            if (!session.tick()) {
                plugin.getDatabase().updateSnakeScore(player.getUniqueId(), player.getName(), session.score);
                player.sendMessage(Component.text("Yılan Oyunu Bitti! Skorun: " + session.score, NamedTextColor.RED));
                stopSnake(player.getUniqueId());
                openHomeScreen(player);
                return;
            }
            renderSnake(inv, session, plugin.getDatabase().getSnakeHighScore(player.getUniqueId()));
        }, 0L, 8L);

        snakeTasks.put(player.getUniqueId(), task);
        player.openInventory(inv);
    }

    private void renderSnake(Inventory inv, SnakeSession s, int highScore) {
        for (int i = 0; i < 45; i++) inv.setItem(i, null);

        // Playfield: rows 1-3, cols 2-6 (slots 11..15, 20..24, 29..33)
        inv.setItem(4, createIcon(1005, "§2Skor: §a" + s.score, "§7Rekor: §e" + highScore));
        inv.setItem(s.appleSlot(), createIcon(1004, "§cElma"));

        for (int part : s.body) {
            inv.setItem(part, createIcon(1005, "§aYılan"));
        }

        // Controls on row 5
        inv.setItem(38, createIcon(1000, "§e◀ SOL"));
        inv.setItem(39, createIcon(1000, "§e▲ YUKARI"));
        inv.setItem(41, createIcon(1000, "§e▼ AŞAĞI"));
        inv.setItem(42, createIcon(1000, "§e▶ SAĞ"));

        addHardwareButtons(inv);
    }

    public void handleSnakeControl(UUID uuid, int slot) {
        SnakeSession s = snakeSessions.get(uuid);
        if (s == null) return;
        if (slot == 38) s.setDir(-1, 0);
        else if (slot == 39) s.setDir(0, -1);
        else if (slot == 41) s.setDir(0, 1);
        else if (slot == 42) s.setDir(1, 0);
    }

    public void stopSnake(UUID uuid) {
        BukkitTask t = snakeTasks.remove(uuid);
        if (t != null) t.cancel();
        snakeSessions.remove(uuid);
    }

    private static class SnakeSession {
        LinkedList<Integer> body = new LinkedList<>();
        int dx = 1, dy = 0;
        int appleX = 4, appleY = 2;
        int score = 0;

        SnakeSession() {
            body.add(toSlot(2, 2));
        }

        void setDir(int ndx, int ndy) {
            if (this.dx + ndx != 0 || this.dy + ndy != 0) {
                this.dx = ndx;
                this.dy = ndy;
            }
        }

        boolean tick() {
            int head = body.getFirst();
            int hx = (head % 9) + dx;
            int hy = (head / 9) + dy;

            if (hx < 2 || hx > 6 || hy < 1 || hy > 3) return false;
            int nextSlot = toSlot(hx, hy);
            if (body.contains(nextSlot)) return false;

            body.addFirst(nextSlot);
            if (hx == appleX && hy == appleY) {
                score += 10;
                Random r = new Random();
                appleX = 2 + r.nextInt(5);
                appleY = 1 + r.nextInt(3);
            } else {
                body.removeLast();
            }
            return true;
        }

        int appleSlot() { return toSlot(appleX, appleY); }
        static int toSlot(int x, int y) { return y * 9 + x; }
    }
}
