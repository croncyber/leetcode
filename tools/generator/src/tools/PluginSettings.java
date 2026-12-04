package tools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Reads the LeetCode Editor plugin's TempFilePath from the IDE settings, so the generator writes
 * where the plugin reads. The plugin (free and Pro) saves its settings in an XML file whose name
 * contains "leetcode" in the IDE's {@code options} folder, as {@code <option name="filePath" value="..."/>}.
 */
final class PluginSettings {

    private static final Pattern FILE_PATH = Pattern.compile("<option name=\"filePath\" value=\"([^\"]+)\"");

    private PluginSettings() {
    }

    /** {TempFilePath, settings file} from the most recently saved plugin settings, if any. */
    static Optional<String[]> find() throws IOException {
        record Hit(String value, Path file, FileTime time) { }
        List<Hit> hits = new ArrayList<>();
        for (Path root : ideConfigRoots()) {
            if (!Files.isDirectory(root)) {
                continue;
            }
            try (Stream<Path> files = Files.walk(root, 4)) {
                for (Path file : files.filter(PluginSettings::isPluginSettingsFile).toList()) {
                    Matcher m = FILE_PATH.matcher(Files.readString(file, StandardCharsets.UTF_8));
                    if (m.find()) {
                        hits.add(new Hit(unescape(m.group(1)), file, Files.getLastModifiedTime(file)));
                    }
                }
            } catch (IOException | RuntimeException e) {
                // an unreadable IDE folder is not an error: fall back to the other sources
            }
        }
        return hits.stream()
                .max(Comparator.comparing(Hit::time))
                .map(h -> new String[]{h.value(), h.file().toString()});
    }

    private static boolean isPluginSettingsFile(Path file) {
        String name = file.getFileName().toString().toLowerCase();
        return name.endsWith(".xml") && name.contains("leetcode")
                && file.getParent() != null && file.getParent().getFileName().toString().equals("options");
    }

    /** JetBrains config folders on macOS, Linux and Windows. */
    private static List<Path> ideConfigRoots() {
        String home = System.getProperty("user.home");
        List<Path> roots = new ArrayList<>();
        roots.add(Path.of(home, "Library", "Application Support", "JetBrains"));
        roots.add(Path.of(home, "Library", "Application Support", "Google"));   // Android Studio
        String xdg = System.getenv("XDG_CONFIG_HOME");
        roots.add(xdg != null ? Path.of(xdg, "JetBrains") : Path.of(home, ".config", "JetBrains"));
        String appData = System.getenv("APPDATA");
        if (appData != null) {
            roots.add(Path.of(appData, "JetBrains"));
        }
        return roots;
    }

    private static String unescape(String value) {
        return value.replace("$USER_HOME$", System.getProperty("user.home"))
                .replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
                .replace("&apos;", "'").replace("&amp;", "&");
    }
}
