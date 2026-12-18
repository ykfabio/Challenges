package de.ykfabio.challenges;

import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AdminModeManager {
    private final JavaPlugin plugin;
    private final Set<UUID> activePlayers = ConcurrentHashMap.newKeySet();
    private final Map<UUID, PermissionAttachment> attachments = new ConcurrentHashMap<>();

    public AdminModeManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean isActive(Player player) {
        return activePlayers.contains(player.getUniqueId());
    }

    public void activate(Player player) {
        UUID uuid = player.getUniqueId();
        if (!activePlayers.add(uuid)) {
            return;
        }

        PermissionAttachment attachment = player.addAttachment(plugin);
        attachment.setPermission("ykfabio.admin", true);
        attachment.setPermission("ykfabio.admin.command", true);
        attachments.put(uuid, attachment);
    }

    public void deactivate(Player player) {
        UUID uuid = player.getUniqueId();
        activePlayers.remove(uuid);
        PermissionAttachment attachment = attachments.remove(uuid);
        if (attachment != null) {
            player.removeAttachment(attachment);
        }
    }

    public void clear(Player player) {
        deactivate(player);
    }
}
