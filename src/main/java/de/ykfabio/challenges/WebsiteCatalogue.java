package de.ykfabio.challenges;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class WebsiteCatalogue {
    private final String url;

    public WebsiteCatalogue(String url) {
        this.url = url;
    }

    public List<ChallengeEntry> load() throws IOException {
        Document document = Jsoup.connect(url).userAgent("ykfabioChallenges/0.2.1").timeout(12_000).get();
        Map<String, ChallengeEntry> entries = new LinkedHashMap<>();
        for (Element anchor : document.select("a[href]")) {
            Element entry = parseAnchor(anchor, "Challenges");
            if (entry == null) continue;
            ChallengeEntry challenge = extract(anchor, "Challenges");
            if (challenge != null) entries.putIfAbsent(challenge.name().toLowerCase(java.util.Locale.ROOT), challenge);
        }
        if (entries.isEmpty()) {
            for (Element card : document.select("article, .card, [class*=challenge]")) {
                ChallengeEntry challenge = extract(card, "Challenges");
                if (challenge != null) entries.putIfAbsent(challenge.name().toLowerCase(java.util.Locale.ROOT), challenge);
            }
        }
        return new ArrayList<>(entries.values());
    }

    private Element parseAnchor(Element anchor, String category) {
        if (anchor.selectFirst("img,svg") == null && anchor.text().isBlank()) return null;
        return anchor;
    }

    private ChallengeEntry extract(Element anchor, String category) {
        Element titleElement = anchor.selectFirst("h1,h2,h3,h4,h5,.challenge-title,.card-title,[class*=title]");
        Element descriptionElement = anchor.selectFirst("p,.challenge-description,.card-description,[class*=description]");
        if (titleElement == null || descriptionElement == null) {
            for (Element child : anchor.children()) {
                String classes = child.className().toLowerCase(java.util.Locale.ROOT);
                if (titleElement == null && (classes.contains("title") || classes.contains("name"))) titleElement = child;
                if (descriptionElement == null && (classes.contains("description") || classes.contains("summary"))) descriptionElement = child;
            }
        }
        if (titleElement == null || descriptionElement == null) return null;
        String title = titleElement.text().trim();
        String description = descriptionElement.text().trim();
        if (title.isBlank() || description.isBlank()) return null;
        if (title.length() > 120 || description.length() > 2_000) return null;
        String href = anchor.absUrl("href");
        if (href.isBlank()) href = url;
        return new ChallengeEntry(category, title, description, href);
    }
}
