package com.minefield.database;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.AclEntryType;
import java.nio.file.attribute.AclFileAttributeView;
import java.nio.file.attribute.UserPrincipal;

/** Kiểm ACL trước khi một tệp tạm nhận dữ liệu người dùng. */
final class ProtectedArchiveDirectory {
    private ProtectedArchiveDirectory() {}

    static UserPrincipal owner(Path directory) throws IOException {
        if (!Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) throw new Unprotected();
        var view = attributes(directory);
        var owner = view.getOwner();
        verify(view, owner);
        return owner;
    }

    static void verifyFile(Path file, UserPrincipal owner) throws IOException {
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) throw new Unprotected();
        verify(attributes(file), owner);
    }

    private static AclFileAttributeView attributes(Path path) throws IOException {
        var view = Files.getFileAttributeView(path, AclFileAttributeView.class, LinkOption.NOFOLLOW_LINKS);
        if (view == null) throw new Unprotected();
        return view;
    }

    private static void verify(AclFileAttributeView view, UserPrincipal owner) throws IOException {
        if (!owner.equals(view.getOwner())) throw new Unprotected();
        boolean ownerAccess = false;
        for (var entry : view.getAcl()) {
            if (entry.type() != AclEntryType.ALLOW) continue;
            if (!owner.equals(entry.principal())) throw new Unprotected();
            ownerAccess = true;
        }
        if (!ownerAccess) throw new Unprotected();
    }

    static final class Unprotected extends IOException {
        private static final long serialVersionUID = 1L;
        private Unprotected() { super("MySQL archive destination requires an owner-only Windows ACL"); }
    }
}
