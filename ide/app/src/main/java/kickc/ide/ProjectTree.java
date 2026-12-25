package kickc.ide;

import kickc.ide.ui.ToolRow;
import kickc.ide.ui.Ui;

import javax.swing.*;
import javax.swing.tree.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.function.Consumer;

import static kickc.ide.ui.Ui.*;

/** Displays the last project scan. Expanding a folder never touches the file system. */
final class ProjectTree extends JPanel {
   private final JTree tree = new JTree((TreeModel)null);
   private final JPanel tools = new ToolRow(2, 3);
   private Path root;

   ProjectTree(Consumer<Path> open, Runnable refresh, Runnable newFile, Runnable newFolder) {
      super(new BorderLayout());
      tools.add(button(Ui.action("New file", null, newFile)));
      tools.add(button(Ui.action("New folder", null, newFolder)));
      tools.add(button(Ui.action("Refresh", null, refresh)));
      add(tools, BorderLayout.NORTH);
      tree.setBackground(BG);
      Ui.onChange(tree, () -> {
         tree.setFont(FONT);
         tree.setRowHeight(Math.max(24, tree.getFontMetrics(FONT).getHeight() + 6));
      });
      tree.setShowsRootHandles(true);
      tree.putClientProperty("JTree.lineStyle", "None");
      tree.getSelectionModel().setSelectionMode(TreeSelectionModel.SINGLE_TREE_SELECTION);
      tree.setCellRenderer(new Renderer());
      ToolTipManager.sharedInstance().registerComponent(tree);
      tree.addMouseListener(new MouseAdapter() {
         @Override public void mouseClicked(MouseEvent event) {
            if(event.getClickCount() != 2 || !SwingUtilities.isLeftMouseButton(event)) return;
            TreePath path = tree.getPathForLocation(event.getX(), event.getY());
            if(path != null && path.getLastPathComponent() instanceof Node node && !node.getAllowsChildren())
               open.accept(node.file);
         }
      });
      tree.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "open");
      tree.getActionMap().put("open", Ui.action("Open", null, () -> {
         if(!(tree.getLastSelectedPathComponent() instanceof Node node)) return;
         if(!node.getAllowsChildren()) open.accept(node.file);
         else if(tree.isExpanded(tree.getSelectionPath())) tree.collapsePath(tree.getSelectionPath());
         else tree.expandPath(tree.getSelectionPath());
      }));
      add(scroll(tree));
      showProject(null);
   }

   Path selectedDirectory() {
      if(!(tree.getLastSelectedPathComponent() instanceof Node node)) return root;
      return node.getAllowsChildren() ? node.file : node.file.getParent();
   }

   void showProject(Project project) {
      for(Component button : tools.getComponents()) button.setEnabled(project != null);
      if(project == null) {
         root = null;
         tree.setModel(null);
         return;
      }

      var expanded = new HashSet<Path>();
      Path selected = null;
      if(project.root().equals(root)) {
         if(tree.getLastSelectedPathComponent() instanceof Node node) selected = node.file;
         var paths = tree.getExpandedDescendants(new TreePath(tree.getModel().getRoot()));
         if(paths != null) paths.asIterator().forEachRemaining(path -> expanded.add(((Node)path.getLastPathComponent()).file));
      } else {
         root = project.root();
         expanded.add(root);
         expanded.add(root.resolve("src"));
         expanded.add(root.resolve("include"));
      }

      // The scan lists directories before files and parents before children.
      var nodes = new HashMap<Path, Node>();
      nodes.put(root, new Node(root, true));
      for(Path path : project.paths()) {
         Node node = new Node(path, project.directories().contains(path));
         nodes.get(path.getParent()).add(node);
         nodes.put(path, node);
      }
      tree.setModel(new DefaultTreeModel(nodes.get(root)));
      for(Path path : expanded) {
         Node node = nodes.get(path);
         if(node != null) tree.expandPath(new TreePath(node.getPath()));
      }
      if(nodes.containsKey(selected)) tree.setSelectionPath(new TreePath(nodes.get(selected).getPath()));
   }

   private static final class Node extends DefaultMutableTreeNode {
      final Path file;

      Node(Path file, boolean directory) {
         super(file, directory);
         this.file = file;
      }

      @Override public String toString() {
         return file.getFileName() == null ? file.toString() : file.getFileName().toString();
      }
   }

   private static final class Renderer extends DefaultTreeCellRenderer {
      private final Icon folder = icon(GOLD, g -> {
         g.drawRoundRect(2, 5, 14, 10, 2, 2);
         g.drawLine(3, 3, 8, 3);
      });
      private final Icon source = icon(MINT, g -> {
         g.drawPolyline(new int[]{6, 2, 6}, new int[]{5, 9, 13}, 3);
         g.drawPolyline(new int[]{12, 16, 12}, new int[]{5, 9, 13}, 3);
      });
      private final Icon file = icon(MUTED, g -> g.drawRoundRect(4, 2, 10, 14, 2, 2));

      Renderer() {
         setBackgroundNonSelectionColor(BG);
         setBackgroundSelectionColor(SELECT);
         setBorderSelectionColor(null);
         setTextSelectionColor(TEXT);
         setTextNonSelectionColor(TEXT);
         putClientProperty("html.disable", true);
      }

      @Override public Component getTreeCellRendererComponent(JTree tree, Object value, boolean selected,
                                                               boolean expanded, boolean leaf, int row, boolean focus) {
         super.getTreeCellRendererComponent(tree, value, selected, expanded, leaf, row, focus);
         Node node = (Node)value;
         setIcon(node.getAllowsChildren() ? folder : Project.source(node.file) ? source : file);
         setFont(node.isRoot() ? FONT.deriveFont(Font.BOLD) : FONT);
         setToolTipText(node.file.toString());
         return this;
      }
   }
}
