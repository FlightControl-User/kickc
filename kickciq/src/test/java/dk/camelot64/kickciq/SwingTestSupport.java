package dk.camelot64.kickciq;

import javax.swing.*;
import java.awt.*;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.stream.Stream;
import static org.junit.jupiter.api.Assertions.*;

final class SwingTestSupport {
   private SwingTestSupport() {}

   static Stream<Component> components(Container c) {
      return Stream.of(c.getComponents()).flatMap(item -> item instanceof Container nested
            ? Stream.concat(Stream.of(item), components(nested)) : Stream.of(item));
   }

   static JTable table(Container ui, String title) {
      return components(ui).filter(JTable.class::isInstance).map(JTable.class::cast)
            .filter(t -> title.equals(t.getColumnName(0))).findFirst().orElseThrow();
   }

   static void menu(Workbench ui, String name) {
      for(Component comp : ui.menu().getComponents())
         if(comp instanceof JMenu menu)
            for(Component item : menu.getMenuComponents())
               if(item instanceof JMenuItem option && name.equals(option.getText())) {
                  assertTrue(option.isEnabled(), name);
                  option.doClick(0);
                  return;
               }
      fail("Missing menu item " + name);
   }

   /** Answer only the file dialog owned by this test's window, on Swing's modal event loop. */
   static void choose(Workbench ui, String command, Path path) {
      Window owner = SwingUtilities.getWindowAncestor(ui);
      var selected = new CompletableFuture<Path>();
      Timer timer = new Timer(50, event -> {
         for(Window dialog : owner.getOwnedWindows()) {
            if(!dialog.isShowing() || !(dialog instanceof JDialog)) continue;
            components(dialog).filter(JFileChooser.class::isInstance).map(JFileChooser.class::cast)
                  .findFirst().ifPresent(chooser -> {
                     chooser.setSelectedFile(path.toAbsolutePath().toFile());
                     selected.complete(chooser.getSelectedFile().toPath());
                     chooser.approveSelection();
                  });
         }
      });
      Timer timeout = new Timer(10000, event -> {
         for(Window dialog : owner.getOwnedWindows()) if(dialog instanceof JDialog && dialog.isShowing()) dialog.dispose();
      });
      try {
         timer.start();
         timeout.start();
         menu(ui, command);
         assertEquals(path.toAbsolutePath(), selected.getNow(null), command);
      } finally {
         timer.stop();
         timeout.stop();
      }
   }

   static <T> T edt(Callable<T> action) throws Exception {
      FutureTask<T> task = new FutureTask<>(action);
      SwingUtilities.invokeAndWait(task);
      return task.get();
   }
}
