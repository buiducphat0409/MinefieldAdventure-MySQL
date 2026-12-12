package com.minefield.database;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.AclEntry;
import java.nio.file.attribute.AclEntryPermission;
import java.nio.file.attribute.AclEntryType;
import java.nio.file.attribute.AclFileAttributeView;
import java.util.ArrayList;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

@EnabledOnOs(OS.WINDOWS)
class ProtectedArchiveDirectoryTest {
    @TempDir Path work;

    @Test void supportsOperatorProvisioningAndRefusesAnotherPrincipalBeforeWriting() throws Exception {
        var directory = work.resolve("archive");
        var process = new ProcessBuilder("powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File",
                Path.of("scripts", "protect-mysql-archive-directory.ps1").toAbsolutePath().toString(),
                "-Directory", directory.toString()).redirectErrorStream(true).start();
        if (!process.waitFor(20, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            fail("Timed out provisioning the isolated ACL fixture");
        }
        assertEquals(0, process.exitValue(), new String(process.getInputStream().readAllBytes()));
        var owner = ProtectedArchiveDirectory.owner(directory);
        var staged = Files.createTempFile(directory, ".minefield-mysql-", ".partial");
        assertEquals(0, Files.size(staged));
        assertDoesNotThrow(() -> ProtectedArchiveDirectory.verifyFile(staged, owner));
        var archive = Files.move(staged, directory.resolve("sample.mfmysql"), java.nio.file.StandardCopyOption.ATOMIC_MOVE);
        assertDoesNotThrow(() -> ProtectedArchiveDirectory.verifyFile(archive, owner));

        var principals = directory.getFileSystem().getUserPrincipalLookupService();
        var external = principals.lookupPrincipalByGroupName("Everyone");
        var externalRead = AclEntry.newBuilder().setType(AclEntryType.ALLOW).setPrincipal(external)
                .setPermissions(AclEntryPermission.READ_DATA).build();
        var fileAcl = Files.getFileAttributeView(archive, AclFileAttributeView.class);
        var acl = new ArrayList<>(fileAcl.getAcl());
        acl.add(externalRead);
        fileAcl.setAcl(acl);
        assertThrows(ProtectedArchiveDirectory.Unprotected.class, () -> ProtectedArchiveDirectory.verifyFile(archive, owner));

        var directoryAcl = Files.getFileAttributeView(directory, AclFileAttributeView.class);
        acl = new ArrayList<>(directoryAcl.getAcl());
        acl.add(externalRead);
        directoryAcl.setAcl(acl);
        assertThrows(ProtectedArchiveDirectory.Unprotected.class, () -> ProtectedArchiveDirectory.owner(directory));
        assertFalse(Files.exists(work.resolve("absent")));
        assertThrows(ProtectedArchiveDirectory.Unprotected.class, () -> ProtectedArchiveDirectory.owner(work.resolve("absent")));
    }
}
