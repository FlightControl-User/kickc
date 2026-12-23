package dk.camelot64.kickciq;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class ProjectFolderTest {
   @TempDir Path temp;

   private Path file(String name) throws IOException {
      Path path = temp.resolve(name);
      Files.createDirectories(path.getParent());
      return Files.createFile(path);
   }

   @Test
   void prioritizesMatchingSidecarsThenSortsByRelativePath() throws IOException {
      Path plain = file("alpha.prg");
      Path other = file("test/demo.v1.prg");
      Path release = file("target/demo.v1.PRG");
      Path nested = file(".target/rt/Loop.PrG");
      file("target/demo.v1.dbg");
      file(".target/rt/Loop.DBG");
      file("alpha.prg.bak");
      file("test/unrelated.dbg");
      ProjectFolder project = ProjectFolder.scan(temp.resolve("target/.."));
      assertEquals(temp.toAbsolutePath().normalize(), project.root());
      assertEquals(List.of(nested, release, plain, other), project.programs());
      assertEquals(project, ProjectFolder.scan(temp));
   }

   @Test
   void skipsHiddenFilesAndUnrelatedTrees() throws IOException {
      file(".git/index.prg");
      file("target/.cache/old.prg");
      file("src/.hidden.prg");
      file("ui/node_modules/sample.prg");
      file("scripts/__pycache__/example.prg");
      file("src/counter.c");
      Path nested = file("src/a folder/counter.prg");
      assertEquals(List.of(nested), ProjectFolder.scan(temp).programs());
      assertThrows(IOException.class, () -> ProjectFolder.scan(nested));
   }

   @Test
   void skipsSymbolicLinksToDirectoriesAndFiles() throws IOException {
      Path program = file("outside/demo.prg");
      Path root = Files.createDirectory(temp.resolve("project"));
      try {
         Files.createSymbolicLink(root.resolve("external"), program.getParent());
         Files.createSymbolicLink(root.resolve("linked.prg"), program);
      } catch(IOException | UnsupportedOperationException | SecurityException ex) {
         assumeTrue(false, "Cannot create test symlinks on this filesystem");
      }
      assertTrue(ProjectFolder.scan(root).programs().isEmpty());
   }
}
