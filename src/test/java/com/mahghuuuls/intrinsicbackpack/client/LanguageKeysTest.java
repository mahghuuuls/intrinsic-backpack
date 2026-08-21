package com.mahghuuuls.intrinsicbackpack.client;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every translation key this mod asks for, checked against the language file that has to answer.
 *
 * <p>A missing key is not a compile error and not a crash. Minecraft renders the key itself, so the
 * player sees `intrinsicbackpack.gui.title` under their cursor and the mod carries on as though
 * nothing were wrong. Nothing else in this project would catch it.
 *
 * <p>This is not hypothetical. The button bar work shipped exactly that bug — a tooltip written
 * against a key that had never existed — and it was found by reading the language file rather than
 * by any check. This is the check.
 *
 * <p>It reads source rather than calling anything, because the keys are string literals and there is
 * no Minecraft language system in the suite to ask. Keys assembled at runtime from an enum are
 * listed explicitly below; the test fails if that list stops matching what the enums contain.
 */
class LanguageKeysTest {

    private static final String NAMESPACE = "intrinsicbackpack";
    private static final Path SOURCES = Paths.get("src", "main", "java");
    private static final Path LANGUAGE =
            Paths.get("src", "main", "resources", "assets", NAMESPACE, "lang", "en_us.lang");

    /** Any string literal that looks like one of this mod's keys. */
    private static final Pattern LITERAL_KEY =
            Pattern.compile("\"((?:" + NAMESPACE + "|key)\\.[a-z0-9_.]+)\"");

    /**
     * Keys the code never writes out in full, because it appends a lowercased enum name to a prefix.
     * A grep cannot see these, so they are named here and the prefixes are checked against the enums
     * themselves, which is what keeps this list from going stale as the enums grow.
     */
    private static final String[][] COMPOSED = {
            {"intrinsicbackpack.tier.", "none", "common", "uncommon", "rare", "epic"},
            {"intrinsicbackpack.view.", "items", "upgrade", "autopick"},
            {"intrinsicbackpack.filter.mode.", "whitelist", "blacklist"},
            {"intrinsicbackpack.transfer.", "send_everything", "send_matching", "take_everything",
                    "take_matching"},
    };

    @Test
    @DisplayName("every key the source asks for is in en_us.lang")
    void noKeyIsMissing() throws IOException {
        Set<String> translated = keysDefinedInTheLanguageFile();
        Set<String> missing = new TreeSet<String>();

        for (String key : keysAskedForInSource()) {
            if (!translated.contains(key)) {
                missing.add(key);
            }
        }
        for (String[] group : COMPOSED) {
            for (int value = 1; value < group.length; value++) {
                String key = group[0] + group[value];
                if (!translated.contains(key)) {
                    missing.add(key);
                }
                if (!translated.contains(key + ".tip") && translated.contains(group[0] + "tip")) {
                    missing.add(key + ".tip");
                }
            }
        }

        assertEquals(new TreeSet<String>(), missing,
                "These keys are asked for but not translated. Minecraft renders a missing key as "
                        + "its own name, so the player would read this text under their cursor.");
    }

    @Test
    @DisplayName("the composed key lists still match the enums that build them")
    void theComposedListsHaveNotGoneStale() {
        assertEnumMatches("intrinsicbackpack.tier.",
                com.mahghuuuls.intrinsicbackpack.backpack.Tier.values());
        assertEnumMatches("intrinsicbackpack.view.",
                com.mahghuuuls.intrinsicbackpack.inventory.BackpackView.values());
        assertEnumMatches("intrinsicbackpack.transfer.",
                com.mahghuuuls.intrinsicbackpack.inventory.QuickTransferKind.values());
    }

    private static void assertEnumMatches(String prefix, Enum<?>[] values) {
        Set<String> listed = new TreeSet<String>();
        for (String[] group : COMPOSED) {
            if (group[0].equals(prefix)) {
                for (int value = 1; value < group.length; value++) {
                    listed.add(group[value]);
                }
            }
        }
        Set<String> actual = new TreeSet<String>();
        for (Enum<?> value : values) {
            actual.add(value.name().toLowerCase(java.util.Locale.ROOT));
        }
        assertEquals(actual, listed, "The list in COMPOSED for " + prefix + " no longer matches the "
                + "enum. Add the new values here, and to en_us.lang.");
    }

    private static Set<String> keysAskedForInSource() throws IOException {
        assertTrue(Files.isDirectory(SOURCES), "Expected " + SOURCES.toAbsolutePath()
                + ". Run the suite from the project root; this test reads source files.");
        List<Path> files = new ArrayList<Path>();
        try (Stream<Path> walk = Files.walk(SOURCES)) {
            walk.filter(path -> path.toString().endsWith(".java")).forEach(files::add);
        }
        assertTrue(files.size() > 10, "Only found " + files.size() + " source files.");

        Set<String> keys = new HashSet<String>();
        for (Path file : files) {
            Matcher match = LITERAL_KEY.matcher(
                    new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
            while (match.find()) {
                String key = match.group(1);
                // A literal ending in a dot is one of the prefixes an enum name is appended to, not
                // a key. Those are covered by COMPOSED instead.
                if (!key.endsWith(".")) {
                    keys.add(key);
                }
            }
        }
        // A registry name such as "intrinsicbackpack.textures..." would never match the pattern, but
        // a key list that somehow found nothing at all must not pass silently.
        assertTrue(keys.size() > 5, "Only found " + keys.size() + " translation keys in the source, "
                + "which suggests this test has stopped reading what it thinks it is reading.");
        return keys;
    }

    private static Set<String> keysDefinedInTheLanguageFile() throws IOException {
        assertTrue(Files.isRegularFile(LANGUAGE), "Expected " + LANGUAGE.toAbsolutePath());
        Set<String> defined = new HashSet<String>();
        for (String line : Files.readAllLines(LANGUAGE, StandardCharsets.UTF_8)) {
            int equals = line.indexOf('=');
            if (equals > 0 && !line.startsWith("#")) {
                defined.add(line.substring(0, equals).trim());
            }
        }
        return defined;
    }
}
