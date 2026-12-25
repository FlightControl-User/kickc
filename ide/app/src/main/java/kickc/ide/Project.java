package kickc.ide;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;

/** A directory is a project. No metadata is required to open existing sources. */
record Project(Path root, List<Path> paths, List<Path> entries, Set<Path> directories, String savedTarget) {
   static final String DEFAULT_TARGET = "rt";
   static final String SETTINGS = "kickc-iq.properties";
   private static final Set<String> SKIP = Set.of(".git", ".svn", ".hg", ".idea");

   static Path rootForFile(Path file) {
      Path parent = file.toAbsolutePath().normalize().getParent();
      for(Path dir = parent; dir != null; dir = dir.getParent())
         if(Files.isRegularFile(dir.resolve(SETTINGS))) return dir;
      // Older projects may have a src/ and include/ layout without settings.
      if(parent.endsWith("src") && Files.isDirectory(parent.resolveSibling("include"))) return parent.getParent();
      return parent;
   }

   static Project scan(Path directory) throws IOException {
      Path root = directory.toAbsolutePath().normalize();
      var paths = new ArrayList<Path>();
      var entries = new ArrayList<Path>();
      var directories = new HashSet<Path>();
      Files.walkFileTree(root, new SimpleFileVisitor<>() {
         @Override public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
            if(!dir.equals(root)) {
               if(SKIP.contains(dir.getFileName().toString())) return FileVisitResult.SKIP_SUBTREE;
               paths.add(dir);
               directories.add(dir);
            }
            return FileVisitResult.CONTINUE;
         }

         @Override public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
            if(attrs.isRegularFile()) {
               paths.add(file);
               if(file.toString().endsWith(".c")) entries.add(root.relativize(file));
            }
            return FileVisitResult.CONTINUE;
         }
      });
      paths.sort(Comparator.comparing((Path path) -> !directories.contains(path)).thenComparing(Comparator.naturalOrder()));
      entries.sort(Comparator.comparing((Path path) -> !path.getFileName().toString().equals("main.c"))
            .thenComparingInt(Path::getNameCount).thenComparing(Comparator.naturalOrder()));
      String target = settings(root).getProperty("target", "").strip();
      return new Project(root, paths, entries, directories, target);
   }

   boolean overrideTarget() { return !savedTarget.isEmpty(); }

   String target() { return overrideTarget() ? savedTarget : DEFAULT_TARGET; }

   private static Properties settings(Path root) throws IOException {
      Properties properties = new Properties();
      Path file = root.resolve(SETTINGS);
      if(Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
         try(var reader = Files.newBufferedReader(file)) {
            properties.load(reader);
         } catch(IllegalArgumentException ex) {
            throw new IOException("Cannot read " + file + ". " + ex.getMessage(), ex);
         }
      }
      return properties;
   }

   Project withTarget(String name) throws IOException {
      Properties properties = settings(root);
      if(name.isEmpty()) properties.remove("target");
      else properties.setProperty("target", name);
      try(var writer = Files.newBufferedWriter(root.resolve(SETTINGS), StandardOpenOption.CREATE,
            StandardOpenOption.TRUNCATE_EXISTING, LinkOption.NOFOLLOW_LINKS)) {
         properties.store(writer, "KickC-IQ");
      }
      return new Project(root, paths, entries, directories, name);
   }

   static boolean source(Path file) {
      String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
      return name.endsWith(".c") || name.endsWith(".h") || name.endsWith(".i");
   }

   static Path create(Path directory, String target) throws IOException {
      Files.createDirectory(directory);
      Files.writeString(directory.resolve(SETTINGS), "target=" + target + "\n", StandardOpenOption.CREATE_NEW);
      Files.createDirectory(directory.resolve("src"));
      Files.createDirectory(directory.resolve("include"));
      Files.createDirectory(directory.resolve("lib"));
      Files.writeString(directory.resolve("include/screen.h"), """
            #if defined(__RT__) || defined(__C64__)
            // Screen memory shared by RT and C64.
            char * const SCREEN = (char*)0x0400;
            #elif defined(__CBM2__)
            #include <cbm2.h>
            #elif defined(__VIC20__)
            #include <vic20.h>
            #define SCREEN DEFAULT_SCREEN
            #elif defined(__PLUS4__) || defined(__C16__)
            // TED displays character codes here on both the Plus/4 and the C16.
            char * const SCREEN = (char*)0x0c00;
            #elif defined(__PET__)
            // Both the 40- and 80-column PETs have video RAM here.
            char * const SCREEN = (char*)0x8000;
            #else
            // Use an ordinary buffer on machines with different display hardware.
            volatile char SCREEN[26];
            #endif
            """, StandardOpenOption.CREATE_NEW);
      return Files.writeString(directory.resolve("src/main.c"), """
            #if !defined(__NES__) && !defined(__ATARI2600__)
            #include "screen.h"
            #endif

            void main() {
            #if defined(__NES__) || defined(__ATARI2600__)
                // A cartridge has no operating system to return to.
                while (1) {}
            #else
                // Write the alphabet to the screen buffer.
                for (char i = 0; i < 26; i++) {
            #ifdef __CBM2__
                    cbm2_poke(15, CBM2_SCREEN + i, i + 1);
            #else
                    SCREEN[i] = i + 1;
            #endif
                }
            #endif
            }

            #ifdef __NES__
            #pragma data_seg(Vectors)
            __export void (*VECTORS[])() = { 0, &main, 0 };
            #endif
            """, StandardOpenOption.CREATE_NEW);
   }

   static Path createItem(Path parent, String name, boolean folder) throws IOException {
      Path path = parent.resolve(name).normalize();
      if(name.isBlank() || !parent.equals(path.getParent()) || !path.getFileName().toString().equals(name))
         throw new IOException("Enter a single file or folder name.");
      return folder ? Files.createDirectory(path) : Files.createFile(path);
   }
}
