package pl.mobywatel.incidentreporting.institution.infrastructure.file;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;

record FileVersion(long modifiedAt, long size) {

    static final FileVersion MISSING = new FileVersion(-1, -1);

    static FileVersion of(Path file) {
        try {
            return of(Files.readAttributes(file, BasicFileAttributes.class));
        } catch (IOException e) {
            return MISSING;
        }
    }

    boolean changedSince(FileVersion previous) {
        return previous != null && !equals(previous) && !equals(MISSING);
    }

    private static FileVersion of(BasicFileAttributes attributes) {
        return new FileVersion(attributes.lastModifiedTime().toMillis(), attributes.size());
    }
}