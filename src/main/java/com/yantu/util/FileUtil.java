package com.yantu.util;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public final class FileUtil {
    private FileUtil() {
    }

    public static String extensionOf(String filename) {
        if (filename == null) {
            return "";
        }
        int dotIndex = filename.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == filename.length() - 1) {
            return "";
        }
        return filename.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
    }

    public static boolean hasAllowedExtension(String filename, Set<String> allowedExtensions) {
        return allowedExtensions.contains(extensionOf(filename));
    }

    public static String uuidFilename(String originalName) {
        String extension = extensionOf(originalName);
        if (extension.isEmpty()) {
            return UUID.randomUUID().toString();
        }
        return UUID.randomUUID() + "." + extension;
    }

    public static boolean isInsideRoot(Path root, Path candidate) {
        Path normalizedRoot = root.toAbsolutePath().normalize();
        Path normalizedCandidate = candidate.toAbsolutePath().normalize();
        return normalizedCandidate.startsWith(normalizedRoot);
    }
}
