package com.mycompany.hospitalsystem;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AppDataPathsTest {

    @TempDir
    Path tempDir;

    @Test
    void migratesLegacyFilesWithoutReplacingExistingAppData() throws IOException {
        Path workingDirectory = tempDir.resolve("working");
        Path dataDirectory = tempDir.resolve("appdata").resolve("JAM Hospital Management");
        Path legacyFile = workingDirectory.resolve("hospital-data").resolve("users.dat");
        Path existingFile = dataDirectory.resolve("billing-data").resolve("invoices.dat");
        Files.createDirectories(legacyFile.getParent());
        Files.createDirectories(workingDirectory.resolve("billing-data"));
        Files.createDirectories(existingFile.getParent());
        Files.writeString(legacyFile, "legacy users");
        Files.writeString(existingFile, "current invoices");
        Files.writeString(workingDirectory.resolve("billing-data").resolve("invoices.dat"),
                "legacy invoices");

        AppDataPaths.migrateLegacyData(dataDirectory, workingDirectory);

        assertEquals("legacy users", Files.readString(
                dataDirectory.resolve("hospital-data").resolve("users.dat")));
        assertEquals("current invoices", Files.readString(existingFile));
    }
}
