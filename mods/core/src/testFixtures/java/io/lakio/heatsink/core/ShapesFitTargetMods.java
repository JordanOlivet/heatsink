package io.lakio.heatsink.core;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Each patch's shapes against the targeted mods' own jars: the shapes were written from them, and this
 * holds them to it. A mod's test extends it with its patches. The jars are not in the repository (other mods' code): it runs where a folder of them is
 * named by HEATSINK_MODS_DIR (a modpack's mods folder; nested jars are read too), and is skipped elsewhere.
 */
public abstract class ShapesFitTargetMods {

    private final Collection<Patch> patches;

    protected ShapesFitTargetMods(Collection<Patch> patches) {
        this.patches = patches;
    }

    private static ClassNode find(Path mods, String className) throws IOException {
        String entry = className.replace('.', '/') + ".class";
        try (Stream<Path> jars = Files.list(mods)) {
            for (Path jar : jars.filter(path -> path.toString().endsWith(".jar")).toList()) {
                try (InputStream in = Files.newInputStream(jar)) {
                    ClassNode found = find(new ZipInputStream(in), entry);
                    if (found != null) {
                        return found;
                    }
                }
            }
        }
        return null;
    }

    private static ClassNode find(ZipInputStream zip, String entry) throws IOException {
        for (ZipEntry next = zip.getNextEntry(); next != null; next = zip.getNextEntry()) {
            if (next.getName().equals(entry)) {
                ClassNode node = new ClassNode();
                new ClassReader(zip.readAllBytes()).accept(node, 0);
                return node;
            }
            if (next.getName().startsWith("META-INF/jars/") && next.getName().endsWith(".jar")) {
                ClassNode nested = find(new ZipInputStream(new ByteArrayInputStream(zip.readAllBytes())), entry);
                if (nested != null) {
                    return nested;
                }
            }
        }
        return null;
    }

    @Test
    void eachPatchFitsTheTargetedModsJars() throws IOException {
        String folder = System.getenv("HEATSINK_MODS_DIR");
        assumeTrue(folder != null && Files.isDirectory(Path.of(folder)), "HEATSINK_MODS_DIR names no folder");
        // A pack without one targeted mod still has every other patch checked; none found skips the test.
        int checked = 0;
        for (Patch patch : patches) {
            ClassNode handlerClass = find(Path.of(folder), patch.foreignMixin());
            if (handlerClass == null) {
                System.out.println(patch.mixin() + ": " + patch.foreignMixin() + " is not in " + folder + ", not checked");
                continue;
            }
            checked++;
            List<String> found = new ArrayList<>();
            for (Shape shape : patch.shapes()) {
                for (MethodNode method : handlerClass.methods) {
                    if (method.name.equals(shape.method()) && method.desc.equals(shape.descriptor())) {
                        found.add(method.name + ": " + Shape.tokens(method));
                    }
                }
            }
            assertTrue(patch.fits(handlerClass), patch.mixin() + " does not fit; the methods read: " + found);
            for (String other : patch.elsewhere().keySet()) {
                ClassNode otherClass = find(Path.of(folder), other);
                assertTrue(otherClass != null, patch.mixin() + ": " + other + " is not in " + folder);
                List<String> read = new ArrayList<>();
                for (Shape shape : patch.elsewhere().get(other)) {
                    for (MethodNode method : otherClass.methods) {
                        if (method.name.equals(shape.method()) && method.desc.equals(shape.descriptor())) {
                            read.add(method.name + ": " + Shape.tokens(method));
                        }
                    }
                }
                assertTrue(patch.fitsElsewhere(other, otherClass), patch.mixin() + " does not fit " + other + "; the methods read: " + read);
            }
        }
        assumeTrue(checked > 0, "none of the targeted mods is in " + folder);
    }
}
