package dk.camelot64.kickciq;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NotDirectoryException;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.DosFileAttributes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

/** Snapshot of runnable files in a project, including KickC's target and .target directories. */
record ProjectFolder(Path root, List<Path> programs) {
   static ProjectFolder scan(Path directory) throws IOException {
      Path root = directory.toAbsolutePath().normalize();
      if(!Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)) throw new NotDirectoryException(root.toString());

      // Collect both extensions in one walk. No extra filesystem queries during sorting.
      var programs = new ArrayList<Path>();
      var debug = new HashSet<Path>();
      Files.walkFileTree(root, new SimpleFileVisitor<>() {
         @Override public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
            if(dir.equals(root)) return FileVisitResult.CONTINUE;
            String name = dir.getFileName().toString();
            if(name.equalsIgnoreCase(".target")) return FileVisitResult.CONTINUE;
            if(hidden(name, attrs) || name.equalsIgnoreCase("node_modules") || name.equalsIgnoreCase("__pycache__"))
               return FileVisitResult.SKIP_SUBTREE;
            return FileVisitResult.CONTINUE;
         }

         @Override public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
            if(!attrs.isRegularFile()) return FileVisitResult.CONTINUE;
            String name = file.getFileName().toString();
            if(!hidden(name, attrs)) {
               int suffix = name.length() - 4;
               if(name.regionMatches(true, suffix, ".prg", 0, 4)) programs.add(file);
               else if(name.regionMatches(true, suffix, ".dbg", 0, 4)) debug.add(stem(file));
            }
            return FileVisitResult.CONTINUE;
         }

         @Override public FileVisitResult visitFileFailed(Path file, IOException error) throws IOException {
            if(file.equals(root)) throw error;
            // A build may replace files while this scan is in progress.
            return FileVisitResult.CONTINUE;
         }
      });

      record Entry(Path file, String relative, boolean missingDebug) {}
      List<Path> sorted = programs.stream()
            .map(file -> new Entry(file, root.relativize(file).toString(), !debug.contains(stem(file))))
            .sorted(Comparator.comparing(Entry::missingDebug)
                  .thenComparing(Entry::relative, String.CASE_INSENSITIVE_ORDER).thenComparing(Entry::relative))
            .map(Entry::file).toList();
      return new ProjectFolder(root, sorted);
   }

   private static boolean hidden(String name, BasicFileAttributes attrs) {
      return name.startsWith(".") || (attrs instanceof DosFileAttributes dos && dos.isHidden());
   }

   private static Path stem(Path file) {
      String name = file.getFileName().toString();
      return file.resolveSibling(name.substring(0, name.length() - 4));
   }
}
