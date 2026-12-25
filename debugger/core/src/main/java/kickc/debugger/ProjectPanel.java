package kickc.debugger;

import kickc.ide.ui.Ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.nio.file.Path;
import java.util.function.Consumer;
import static kickc.ide.ui.Ui.*;

/** A directory of existing build outputs. Opening or refreshing never invokes a build. */
final class ProjectPanel extends JPanel {
   private final JLabel folder = label("No project folder", DIM);
   private final JList<Path> programs = new JList<>();
   private final Action open;
   private final Action refresh;
   private ProjectFolder project;
   private boolean busy;

   ProjectPanel(Consumer<Path> load, Consumer<Path> scan) {
      super(new BorderLayout());
      open = Ui.action("Open", null, () -> load.accept(project.root().resolve(programs.getSelectedValue())));
      refresh = Ui.action("Rescan", null, () -> scan.accept(project.root()));
      JPanel bar = new JPanel(new BorderLayout());
      bar.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 4));
      bar.add(folder);
      JPanel tools = new JPanel(new FlowLayout(FlowLayout.RIGHT, 3, 0));
      tools.add(button(refresh));
      tools.add(button(open));
      bar.add(tools, BorderLayout.EAST);
      add(bar, BorderLayout.NORTH);
      programs.setBackground(BG);
      onChange(programs, () -> {
         programs.setFont(MONO.deriveFont(MONO.getSize2D() - 1));
         programs.setFixedCellHeight(Math.max(24, programs.getFontMetrics(programs.getFont()).getHeight() + 6));
      });
      programs.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
      programs.addListSelectionListener(event -> update());
      programs.addMouseListener(new MouseAdapter() {
         @Override public void mouseClicked(MouseEvent event) {
            if(event.getClickCount() != 2 || !open.isEnabled()) return;
            int index = programs.getSelectedIndex();
            if(programs.getCellBounds(index, index).contains(event.getPoint())) open.actionPerformed(null);
         }
      });
      programs.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "load");
      programs.getActionMap().put("load", open);
      add(scroll(programs));
      update();
   }

   Path root() { return project == null ? null : project.root(); }

   void showProject(ProjectFolder next, Path current) {
      project = next;
      folder.setText(next == null ? "No project folder" : next.root().getFileName() + "  ·  " + next.programs().size());
      folder.setToolTipText(next == null ? null : next.root().toString());
      programs.setListData(next == null ? new Path[0] :
            next.programs().stream().map(next.root()::relativize).toArray(Path[]::new));
      if(next != null && !next.programs().isEmpty()) {
         programs.setSelectedIndex(0);
         if(current != null) programs.setSelectedValue(next.root().relativize(current), true);
      }
      update();
   }

   void setBusy(boolean value) {
      busy = value;
      update();
   }

   private void update() {
      refresh.setEnabled(project != null && !busy);
      open.setEnabled(refresh.isEnabled() && programs.getSelectedIndex() >= 0);
   }
}
