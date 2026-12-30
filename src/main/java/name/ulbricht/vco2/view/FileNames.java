package name.ulbricht.vco2.view;

import java.nio.file.Files;
import java.nio.file.Path;

/// Names of files.
final class FileNames {

    private FileNames() {
    }

    /// Adds the extension to a file name without it.
    ///
    /// @param path      the file
    /// @param extension the extension with its dot
    /// @return the file with the extension, or the same one if the longer name exists: nobody has asked whether to
    ///         replace that file
    static Path extend(final Path path, final String extension) {
        if (hasExtension(path.getFileName().toString(), extension)) {
            return path;
        }
        final var extended = path.resolveSibling(path.getFileName() + extension);
        return Files.exists(extended) ? path : extended;
    }

    /// Returns the name of a file without its folder and its extension.
    ///
    /// @param path      the file
    /// @param extension the extension with its dot
    /// @return the name
    static String plain(final Path path, final String extension) {
        final var name = path.getFileName().toString();
        return hasExtension(name, extension) ? name.substring(0, name.length() - extension.length()) : name;
    }

    /// Makes a file name of a title, which may contain characters that file names must not contain.
    ///
    /// @param title     the title
    /// @param extension the extension with its dot
    /// @return the name of the file
    static String suggest(final String title, final String extension) {
        return title.replaceAll("[\\\\/:*?\"<>|]", "_") + extension;
    }

    private static boolean hasExtension(final String name, final String extension) {
        return name.regionMatches(true, name.length() - extension.length(), extension, 0, extension.length());
    }
}
