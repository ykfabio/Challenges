package de.ykfabio.challenges;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

public final class YkfabioChallenges extends JavaPlugin
        implements CommandExecutor, TabCompleter, Listener {

    private static final int MENU_SIZE = 54;
    private static final int ITEMS_PER_PAGE = 45;
    private static final String MENU_TITLE = ChatColor.DARK_PURPLE + "BastiGHG Challenges";

    private List<ChallengeEntry> challenges = List.of();

    @Override
    public void onEnable() {
        saveDefaultConfig();

        if (getResource("bastighg-challenges.yml") == null) {
            getLogger().severe("bastighg-challenges.yml is missing from the plugin JAR.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        challenges = ChannelChallengeCatalogue.load(this);
        if (challenges.isEmpty()) {
            getLogger().severe("No valid BastiGHG challenge entries were loaded; disabling plugin.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        PluginCommand command = getCommand("challenges");
        if (command == null) {
            getLogger().severe("Command 'challenges' is missing from plugin.yml.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        command.setExecutor(this);
        command.setTabCompleter(this);
        getServer().getPluginManager().registerEvents(this, this);

        getLogger().info("Loaded " + challenges.size() + " BastiGHG challenge entries.");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("challenges")) {
            return false;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Dieser Befehl kann nur im Spiel verwendet werden.");
            return true;
        }

        int requestedPage = 1;
        if (args.length > 1) {
            player.sendMessage(ChatColor.RED + "Verwendung: /challenges [Seite]");
            return true;
        }
        if (args.length == 1) {
            try {
                requestedPage = Integer.parseInt(args[0]);
            } catch (NumberFormatException exception) {
                player.sendMessage(ChatColor.RED + "Bitte gib eine gültige Seitennummer an.");
                return true;
            }
        }

        int pageCount = pageCount();
        if (requestedPage < 1 || requestedPage > pageCount) {
            player.sendMessage(ChatColor.RED + "Die Seite muss zwischen 1 und " + pageCount + " liegen.");
            return true;
        }

        openMenu(player, requestedPage - 1);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1 || !command.getName().equalsIgnoreCase("challenges")) {
            return List.of();
        }

        List<String> pages = new ArrayList<>();
        for (int page = 1; page <= pageCount(); page++) {
            String value = Integer.toString(page);
            if (value.startsWith(args[0])) {
                pages.add(value);
            }
        }
        return pages;
    }

    private int pageCount() {
        return Math.max(1, (challenges.size() + ITEMS_PER_PAGE - 1) / ITEMS_PER_PAGE);
    }

    private void openMenu(Player player, int page) {
        ChallengesMenu holder = new ChallengesMenu(page);
        Inventory inventory = holder.getInventory();

        int firstIndex = page * ITEMS_PER_PAGE;
        int lastIndex = Math.min(firstIndex + ITEMS_PER_PAGE, challenges.size());

        for (int index = firstIndex; index < lastIndex; index++) {
            ChallengeEntry challenge = challenges.get(index);
            inventory.setItem(index - firstIndex, createChallengeItem(challenge));
        }

        if (page > 0) {
            inventory.setItem(45, createButton(Material.ARROW, ChatColor.YELLOW + "Vorherige Seite"));
        }
        inventory.setItem(49, createButton(Material.BOOK, ChatColor.GOLD + "Seite "
                + (page + 1) + "/" + pageCount()));
        if (page + 1 < pageCount()) {
            inventory.setItem(53, createButton(Material.ARROW, ChatColor.YELLOW + "Nächste Seite"));
        }

        player.openInventory(inventory);
    }

    private ItemStack createChallengeItem(ChallengeEntry challenge) {
        ItemStack item = new ItemStack(iconFor(challenge.category()));
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }

        meta.setDisplayName(ChatColor.YELLOW + challenge.name());
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.DARK_GRAY + challenge.category());
        lore.add("");
        for (String line : wrap(challenge.description(), 42)) {
            lore.add(ChatColor.GRAY + line);
        }
        lore.add("");
        lore.add(ChatColor.RED + "Regelstatus: Kurzbeschreibung anhand des Titels.");
        lore.add(ChatColor.RED + "Vollständige Spielregeln im Video prüfen.");
        lore.add(ChatColor.BLUE + challenge.sourceUrl());
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private static Material iconFor(String category) {
        String normalized = category.toLowerCase(java.util.Locale.ROOT);
        if (normalized.contains("randomizer")) {
            return Material.REDSTONE;
        }
        if (normalized.contains("battle")) {
            return Material.SPAWNER;
        }
        if (normalized.contains("projekt")) {
            return Material.COMPASS;
        }
        if (normalized.contains("bewegung")) {
            return Material.LEATHER_BOOTS;
        }
        if (normalized.contains("langzeit")) {
            return Material.CLOCK;
        }
        return Material.BOOK;
    }

    private static ItemStack createButton(Material material, String displayName) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(displayName);
            item.setItemMeta(meta);
        }
        return item;
    }

    private static List<String> wrap(String text, int width) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();

        for (String word : text.split("\\s+")) {
            if (line.length() == 0) {
                line.append(word);
            } else if (line.length() + 1 + word.length() <= width) {
                line.append(' ').append(word);
            } else {
                lines.add(line.toString());
                line.setLength(0);
                line.append(word);
            }
        }

        if (line.length() > 0) {
            lines.add(line.toString());
        }
        return lines;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof ChallengesMenu menu)) {
            return;
        }

        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)
                || event.getClickedInventory() == null
                || event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }

        int rawSlot = event.getRawSlot();
        if (rawSlot == 45 && menu.page > 0) {
            openMenu(player, menu.page - 1);
            return;
        }
        if (rawSlot == 53 && menu.page + 1 < pageCount()) {
            openMenu(player, menu.page + 1);
            return;
        }

        if (rawSlot >= 0 && rawSlot < ITEMS_PER_PAGE) {
            int index = menu.page * ITEMS_PER_PAGE + rawSlot;
            if (index < challenges.size()) {
                ChallengeEntry selected = challenges.get(index);
                player.sendMessage(ChatColor.GOLD + selected.name());
                player.sendMessage(ChatColor.GRAY + selected.description());
                player.sendMessage(ChatColor.BLUE + selected.sourceUrl());
            }
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof ChallengesMenu) {
            event.setCancelled(true);
        }
    }

    private static final class ChallengesMenu implements InventoryHolder {
        private final int page;
        private final Inventory inventory;

        private ChallengesMenu(int page) {
            this.page = page;
            this.inventory = Bukkit.createInventory(this, MENU_SIZE, MENU_TITLE);
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
}
