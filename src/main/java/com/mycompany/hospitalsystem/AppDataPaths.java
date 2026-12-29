package com.mycompany.hospitalsystem;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

public final class AppDataPaths {

    private static final String[] DATA_DIRECTORIES = {
        "hospital-data",
        "billing-data",
        "pharmacy-data"
    };

    private AppDataPaths() {
    }

    public static Path getDataDirectory() {
        String appData = System.getenv("APPDATA");
        Path roamingDirectory = appData == null || appData.isBlank()
                ? Path.of(System.getProperty("user.home"), "AppData", "Roaming")
                : Path.of(appData);
        Path dataDirectory = roamingDirectory.resolve("JAM Hospital Management")
                .toAbsolutePath().normalize();

        try {
            Files.createDirectories(dataDirectory);
            migrateLegacyData(dataDirectory, Path.of("").toAbsolutePath().normalize());
        } catch (IOException e) {
            throw new IllegalStateException("Could not prepare AppData storage directory: "
                    + dataDirectory, e);
        }
        return dataDirectory;
    }

    public static Path getDataFile(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            throw new IllegalArgumentException("Data file path is required");
        }

        Path dataDirectory = getDataDirectory();
        Path relativeFile = Path.of(relativePath);
        if (relativeFile.isAbsolute()) {
            throw new IllegalArgumentException("Data file path must be relative");
        }
        Path dataFile = dataDirectory.resolve(relativeFile).normalize();
        if (!dataFile.startsWith(dataDirectory)) {
            throw new IllegalArgumentException("Data file path must stay inside AppData");
        }

        try {
            Files.createDirectories(dataFile.getParent());
        } catch (IOException e) {
            throw new IllegalStateException("Could not create data directory for: "
                    + dataFile, e);
        }
        return dataFile;
    }

    static void migrateLegacyData(Path dataDirectory, Path workingDirectory)
            throws IOException {
        for (String directoryName : DATA_DIRECTORIES) {
            Path legacyDirectory = workingDirectory.resolve(directoryName).normalize();
            Path targetDirectory = dataDirectory.resolve(directoryName).normalize();
            if (legacyDirectory.equals(targetDirectory) || !Files.isDirectory(legacyDirectory)) {
                continue;
            }

            try (Stream<Path> paths = Files.walk(legacyDirectory)) {
                for (Path legacyFile : (Iterable<Path>) paths::iterator) {
                    if (!Files.isRegularFile(legacyFile)) {
                        continue;
                    }

                    Path targetFile = targetDirectory.resolve(
                            legacyDirectory.relativize(legacyFile));
                    if (!Files.exists(targetFile)) {
                        Files.createDirectories(targetFile.getParent());
                        Files.copy(legacyFile, targetFile);
                    }
                }
            }
        }
    }
}
