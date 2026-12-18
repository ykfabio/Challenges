package de.ykfabio.challenges;

import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class ChannelChallengeCatalogue {
    private ChannelChallengeCatalogue() {
    }

    public static List<ChallengeEntry> load(JavaPlugin plugin) {
        try (InputStream input = plugin.getResource("bastighg-challenges.yml")) {
            if (input == null) {
                plugin.getLogger().severe("Missing bastighg-challenges.yml in the plugin JAR.");
                return List.of();
            }

            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(input, StandardCharsets.UTF_8));
            List<ChallengeEntry> entries = new ArrayList<>();
            Set<String> seenNames = new HashSet<>();

            for (Map<?, ?> row : yaml.getMapList("challenges")) {
                String category = stringValue(row.get("category"));
                String name = stringValue(row.get("name"));
                String description = stringValue(row.get("description"));
                String sourceUrl = stringValue(row.get("sourceUrl"));

                if (category.isBlank() || name.isBlank() || description.isBlank()
                        || !isYouTubeUrl(sourceUrl)) {
                    plugin.getLogger().warning("Skipping invalid BastiGHG challenge entry: " + name);
                    continue;
                }

                String key = name.toLowerCase(Locale.ROOT);
                if (!seenNames.add(key)) {
                    plugin.getLogger().warning("Skipping duplicate challenge entry: " + name);
                    continue;
                }

                entries.add(new ChallengeEntry(category, name, description, sourceUrl));
            }

            return List.copyOf(entries);
        } catch (Exception exception) {
            plugin.getLogger().severe("Could not load BastiGHG challenge catalogue: "
                    + exception.getMessage());
            return List.of();
        }
    }

    private static String stringValue(Object value) {
        return value instanceof String text ? text.trim() : "";
    }

    private static boolean isYouTubeUrl(String value) {
        try {
            URI uri = URI.create(value);
            String host = uri.getHost();
            if (host == null || !"https".equalsIgnoreCase(uri.getScheme())) {
                return false;
            }
            String normalizedHost = host.toLowerCase(Locale.ROOT);
            return normalizedHost.equals("youtube.com")
                    || normalizedHost.equals("www.youtube.com")
                    || normalizedHost.equals("youtu.be");
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}
