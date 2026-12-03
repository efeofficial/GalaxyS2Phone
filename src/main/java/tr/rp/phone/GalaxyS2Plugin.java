package tr.rp.phone;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public class GalaxyS2Plugin extends JavaPlugin {

    private static GalaxyS2Plugin instance;
    private Economy economy;
    private DatabaseManager databaseManager;
    private PhoneManager phoneManager;

    @Override
    public void onEnable() {
        instance = this;
        if (!setupEconomy()) {
            getLogger().severe("Vault bulunamadi! Eklenti devre disi birakiliyor.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        this.databaseManager = new DatabaseManager(this);
        this.phoneManager = new PhoneManager(this);

        getServer().getPluginManager().registerEvents(new PhoneListener(this), this);
        getLogger().info("Samsung Galaxy S II Telefon Sistemi aktif!");
    }

    @Override
    public void onDisable() {
        if (databaseManager != null) databaseManager.close();
    }

    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) return false;
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) return false;
        economy = rsp.getProvider();
        return economy != null;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (sender instanceof Player player && command.getName().equalsIgnoreCase("telefon")) {
            player.getInventory().addItem(createPhoneItem());
            player.sendMessage(Component.text("Samsung Galaxy S II envanterine eklendi!", NamedTextColor.GREEN));
            return true;
        }
        return false;
    }

    public ItemStack createPhoneItem() {
        ItemStack phone = new ItemStack(Material.PAPER);
        ItemMeta meta = phone.getItemMeta();
        meta.displayName(Component.text("Samsung Galaxy S II", NamedTextColor.AQUA));
        meta.setCustomModelData(1001);
        phone.setItemMeta(meta);
        return phone;
    }

    public static GalaxyS2Plugin getInstance() { return instance; }
    public Economy getEconomy() { return economy; }
    public DatabaseManager getDatabase() { return databaseManager; }
    public PhoneManager getPhoneManager() { return phoneManager; }
}
