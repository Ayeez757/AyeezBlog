package cn.ayeez.blogserver;

import cn.ayeez.blogserver.runtime.RuntimeConfigLoader;
import cn.ayeez.blogserver.runtime.RuntimeConfigManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RuntimeConfigManagerTest {

    @TempDir
    Path directory;

    @Test
    void appliesOnlyValidatedConfigAndItsDigest() throws IOException {
        String property = "runtime.config.path";
        String previous = System.getProperty(property);
        Path file = directory.resolve("runtime-config.yml");
        System.setProperty(property, file.toString());
        try {
            Files.writeString(file, "postPageSize: 12\n");
            RuntimeConfigManager manager = new RuntimeConfigManager(new RuntimeConfigLoader());
            manager.initialize();
            var initial = manager.getSnapshot();

            Files.writeString(file, "postPageSize: 0\n");
            assertFalse(manager.reload());
            assertSame(initial, manager.getSnapshot());

            Files.writeString(file, "postPageSizes: 25\n");
            assertFalse(manager.reload());
            assertSame(initial, manager.getSnapshot());

            Files.writeString(file, "postPageSize: 25\n");
            assertTrue(manager.reload());
            assertEquals(25, manager.getCurrent().getPostPageSize());
            assertNotEquals(initial.sha256(), manager.getSnapshot().sha256());
        } finally {
            if (previous == null) {
                System.clearProperty(property);
            } else {
                System.setProperty(property, previous);
            }
        }
    }
}
