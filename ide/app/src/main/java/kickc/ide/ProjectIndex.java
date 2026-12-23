package kickc.ide;

import kickc.ide.language.KickCLanguage;
import kickc.ide.language.KickCLanguage.Document;

import javax.swing.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/** Read the project and SDK off the EDT, then merge with live buffers on the EDT. */
final class ProjectIndex extends SwingWorker<Map<Path, Document>, Void> {
   private final Project project;
   private final Path include;
   private final Consumer<Map<Path, Document>> ready;
   private final Consumer<String> error;
   private final Map<Path, Document> files = new LinkedHashMap<>();
   private int unreadable;

   ProjectIndex(Project project, Path include, Consumer<Map<Path, Document>> ready, Consumer<String> error) {
      this.project = project;
      this.include = include;
      this.ready = ready;
      this.error = error;
   }

   @Override protected Map<Path, Document> doInBackground() throws IOException {
      for(Path path : project.paths()) {
         if(isCancelled()) return files;
         if(!project.directories().contains(path) && Project.source(path)) read(path);
      }
      if(include != null && Files.isDirectory(include)) {
         try(var headers = Files.walk(include)) {
            for(Path path : headers.filter(Project::source).sorted().toList()) {
               if(isCancelled()) break;
               read(path);
            }
         }
      }
      return files;
   }

   private void read(Path path) {
      try {
         files.put(path, KickCLanguage.analyze(path, SourceFile.read(path).text()));
      } catch(IOException ex) {
         unreadable++;
      }
   }

   @Override protected void done() {
      if(isCancelled()) return;
      try {
         ready.accept(get());
         if(unreadable > 0) error.accept("Could not index " + unreadable + " files");
      } catch(Exception ex) {
         error.accept("Indexing failed · " + ex.getMessage());
      }
   }
}
