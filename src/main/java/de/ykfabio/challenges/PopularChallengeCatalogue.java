package de.ykfabio.challenges;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Loads the 12 entries listed in the official Community-Favorites section. */
public final class PopularChallengeCatalogue {
    private PopularChallengeCatalogue() { }

    public static List<ChallengeEntry> load(JavaPlugin plugin) {
        try (InputStream input = plugin.getResource("popular-challenges.yml")) {
            if (input == null) {
                plugin.getLogger().severe("Missing popular-challenges.yml resource.");
                return List.of();
            }
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(input, StandardCharsets.UTF_8));
            List<ChallengeEntry> entries = new ArrayList<>();
            for (Map<?, ?> section : yaml.getMapList("challenges")) {
                Object category = section.get("category");
                Object name = section.get("name");
                Object description = section.get("description");
                Object sourceUrl = section.get("sourceUrl");
                if (!(category instanceof String c) || !(name instanceof String n)
                        || !(description instanceof String d) || !(sourceUrl instanceof String u)
                        || n.isBlank() || d.isBlank()) {
                    plugin.getLogger().warning("Skipping invalid entry in popular-challenges.yml");
                    continue;
                }
                entries.add(new ChallengeEntry(c, n, d, u));
            }
            return List.copyOf(entries);
        } catch (Exception exception) {
            plugin.getLogger().severe("Could not load popular challenge catalogue: " + exception.getMessage());
            return List.of();
        }
    }
}
