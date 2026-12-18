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
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class YkfabioChallenges extends JavaPlugin
        implements CommandExecutor, TabCompleter, Listener {

    private static final String BRANDING = "Made by ykfabio";
    private static final int MENU_SIZE = 54;
    private static final int ITEMS_PER_PAGE = 45;
    private static final String MENU_TITLE = ChatColor.DARK_PURPLE + "BastiGHG Challenges";
    private static final String ADMIN_PREFIX =
            ChatColor.RED + "" + ChatColor.BOLD + "ᴀᴅᴍɪɴ" + ChatColor.RESET + " ﾒ ";

    private List<ChallengeEntry> challenges = List.of();
    private AdminModeManager adminModes;
    private DatabaseManager database;
    private CompletableFuture<Void> databaseReady;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        adminModes = new AdminModeManager(this);

        challenges = ChannelChallengeCatalogue.load(this);
        if (challenges.isEmpty()) {
            getLogger().severe("No valid BastiGHG challenge entries were loaded; disabling plugin.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        if (!registerCommand("challenges") || !registerCommand("admin")) {
            getLogger().severe("A required command is missing from plugin.yml; disabling plugin.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        getServer().getPluginManager().registerEvents(this, this);

        initializeDatabase();

        getLogger().info(BRANDING);
        getLogger().info("Server: " + getConfig().getString("server.name", configuredServerId())
                + " | ID: " + configuredServerId() + " | Role: "
                + getConfig().getString("server.role", "challenge"));
        getLogger().info("Loaded " + challenges.size() + " BastiGHG challenge entries.");
    }

    private boolean registerCommand(String name) {
        PluginCommand command = getCommand(name);
        if (command == null) {
            getLogger().severe("Command '" + name + "' is missing from plugin.yml.");
            return false;
        }
        command.setExecutor(this);
        command.setTabCompleter(this);
        return true;
    }

    private void initializeDatabase() {
        String host = getConfig().getString("database.host", "127.0.0.1");
        String databaseName = getConfig().getString("database.name", "minecraft");
        String username = getConfig().getString("database.username", "minecraft");
        String password = getConfig().getString("database.password", "");
        if (password.isBlank() || password.equalsIgnoreCase("CHANGE_ME")) {
            getLogger().warning("Admin ranks are unavailable: configure database.password in config.yml.");
            return;
        }

        try {
            database = new DatabaseManager(
                    host,
                    getConfig().getInt("database.port", 3306),
                    databaseName,
                    username,
                    password,
                    getConfig().getString("database.parameters", ""),
                    getConfig().getInt("database.pool-size", 8),
                    getConfig().getString("database.table-prefix", "ykfabio_")
            );
            databaseReady = database.initializeSchema();
            databaseReady.whenComplete((ignored, error) -> {
                if (error != null) {
                    getLogger().severe("Could not initialize the MariaDB schema: " + rootMessage(error));
                } else if (isEnabled()) {
                    getLogger().info("MariaDB connection and schema are ready.");
                }
            });
        } catch (RuntimeException exception) {
            getLogger().severe("Invalid database configuration: " + exception.getMessage());
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("admin")) {
            return handleAdminCommand(sender, args);
        }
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

    private boolean handleAdminCommand(CommandSender sender, String[] args) {
        if (args.length > 1) {
            sender.sendMessage(ChatColor.RED + "Verwendung: /admin [Spieler]");
            return true;
        }

        String serverId = configuredServerId();
        String activationServer = getConfig().getString("admin.activation-server", "challenge-1");
        if (!serverId.equalsIgnoreCase(activationServer)) {
            sender.sendMessage(ChatColor.RED + "/admin ist nur auf " + activationServer + " verfügbar.");
            return true;
        }
        if (!sender.hasPermission("ykfabio.admin.activation")) {
            sender.sendMessage(ChatColor.RED + "Dafür hast du keine Berechtigung.");
            return true;
        }

        if (args.length == 1) {
            grantAdminToOnlinePlayer(sender, args[0]);
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Dieser Befehl kann nur von Spielern verwendet werden.");
            return true;
        }

        String lobbyServer = getConfig().getString("admin.lobby-server",
                getConfig().getString("server.lobby", "lobby"));

        // An existing admin rank is always restored in the lobby and cannot be toggled off there.
        if (serverId.equalsIgnoreCase(lobbyServer)) {
            if (adminModes.isActive(player)) {
                player.sendMessage(ADMIN_PREFIX + ChatColor.GRAY
                        + "Der Adminmodus bleibt in der Lobby dauerhaft aktiv.");
                return true;
            }
            lookupAdminRank(player, false);
            return true;
        }

        if (adminModes.isActive(player)) {
            adminModes.deactivate(player);
            player.sendMessage(ADMIN_PREFIX + ChatColor.GRAY + "Adminmodus deaktiviert.");
            return true;
        }

        // Operators can activate their own persistent rank; targeting other players is not supported.
        lookupAdminRank(player, true);
        return true;
    }


    private void grantAdminToOnlinePlayer(CommandSender sender, String targetName) {
        Player target = Bukkit.getOnlinePlayers().stream()
                .filter(player -> player.getName().equalsIgnoreCase(targetName))
                .findFirst()
                .orElse(null);
        if (target == null) {
            sender.sendMessage(ChatColor.RED + "Spieler '" + targetName + "' ist nicht online.");
            return;
        }
        if (database == null || databaseReady == null) {
            sender.sendMessage(ChatColor.RED + "Die Admin-Datenbank ist nicht konfiguriert. Prüfe config.yml.");
            return;
        }

        databaseReady.thenCompose(ignored ->
                database.grantAdminRank(target.getUniqueId(), target.getName()))
                .whenComplete((ignored, error) -> {
                    Runnable senderMessage = () -> sender.sendMessage(error == null
                            ? ChatColor.GREEN + "Admin-Rang wurde an " + target.getName() + " vergeben."
                            : ChatColor.RED + "Der Admin-Rang konnte nicht gespeichert werden.");
                    if (sender instanceof Player senderPlayer) {
                        runForPlayer(senderPlayer, senderMessage);
                    } else {
                        senderMessage.run();
                    }

                    if (error == null) {
                        runForPlayer(target, () -> {
                            target.sendMessage(ADMIN_PREFIX + ChatColor.GRAY
                                    + "Dir wurde der permanente Admin-Rang gegeben.");
                            String lobbyServer = getConfig().getString("admin.lobby-server",
                                    getConfig().getString("server.lobby", "lobby"));
                            if (configuredServerId().equalsIgnoreCase(lobbyServer)) {
                                adminModes.activate(target);
                            }
                        });
                    } else {
                        getLogger().warning("Could not grant admin rank to " + target.getName()
                                + ": " + rootMessage(error));
                    }
                });
    }

    private void lookupAdminRank(Player player, boolean allowGrant) {
        if (database == null || databaseReady == null) {
            player.sendMessage(ChatColor.RED + "Die Admin-Datenbank ist nicht konfiguriert. Prüfe config.yml.");
            return;
        }

        databaseReady.thenCompose(ignored -> database.isAdmin(player.getUniqueId()))
                .thenCompose(hasRank -> {
                    if (hasRank || !allowGrant) {
                        return CompletableFuture.completedFuture(hasRank);
                    }
                    return database.grantAdminRank(player.getUniqueId(), player.getName())
                            .thenApply(ignored -> true);
                })
                .whenComplete((hasRank, error) -> runForPlayer(player, () -> {
                    if (error != null) {
                        getLogger().warning("Admin lookup failed for " + player.getName() + ": " + rootMessage(error));
                        player.sendMessage(ChatColor.RED + "Die Admin-Datenbank ist momentan nicht erreichbar.");
                        return;
                    }
                    if (!hasRank) {
                        player.sendMessage(ChatColor.RED + "Du hast keinen Admin-Rang. Er kann nur auf "
                                + getConfig().getString("admin.activation-server", "challenge-1") + " vergeben werden.");
                        return;
                    }
                    adminModes.activate(player);
                    player.sendMessage(ADMIN_PREFIX + ChatColor.GRAY + "Adminmodus aktiviert.");
                }));
    }

    private void loadLobbyAdmin(Player player) {
        if (database == null || databaseReady == null) {
            return;
        }
        databaseReady.thenCompose(ignored -> database.isAdmin(player.getUniqueId()))
                .whenComplete((hasRank, error) -> {
                    if (error != null) {
                        getLogger().warning("Could not load lobby admin rank for " + player.getName()
                                + ": " + rootMessage(error));
                        return;
                    }
                    if (Boolean.TRUE.equals(hasRank)) {
                        runForPlayer(player, () -> {
                            adminModes.activate(player);
                            player.sendMessage(ADMIN_PREFIX + ChatColor.GRAY + "Adminmodus ist in der Lobby aktiv.");
                        });
                    }
                });
    }

    private void runForPlayer(Player player, Runnable action) {
        player.getScheduler().run(this, task -> {
            if (player.isOnline()) {
                action.run();
            }
        }, () -> { });
    }

    private String configuredServerId() {
        return getConfig().getString("server.id", "challenge-1").trim();
    }

    private static String rootMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        return current.getMessage() == null ? current.getClass().getSimpleName() : current.getMessage();
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        String lobbyServer = getConfig().getString("admin.lobby-server",
                getConfig().getString("server.lobby", "lobby"));
        if (configuredServerId().equalsIgnoreCase(lobbyServer)) {
            loadLobbyAdmin(event.getPlayer());
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        adminModes.clear(event.getPlayer());
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (command.getName().equalsIgnoreCase("admin")) {
            if (args.length != 1 || !sender.hasPermission("ykfabio.admin.activation")) {
                return List.of();
            }
            String prefix = args[0].toLowerCase(java.util.Locale.ROOT);
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase(java.util.Locale.ROOT).startsWith(prefix))
                    .sorted(String.CASE_INSENSITIVE_ORDER)
                    .toList();
        }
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
        inventory.setItem(48, createButton(Material.NAME_TAG, ChatColor.GRAY + BRANDING));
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

    @Override
    public void onDisable() {
        if (database != null) {
            database.close();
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
