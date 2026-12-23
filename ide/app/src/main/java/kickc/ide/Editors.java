package kickc.ide;

import kickc.ide.language.KickCLanguage.Document;
import kickc.ide.ui.Docking;
import kickc.ide.ui.Ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

import static kickc.ide.ui.Ui.*;

/** Tab lifecycle, including dirty buffers when the user switches projects or exits. */
final class Editors extends JPanel implements Docking.FocusableView {
   private final Map<Path, Document> index = new LinkedHashMap<>();
   private final JTabbedPane tabs = new JTabbedPane(JTabbedPane.TOP, JTabbedPane.SCROLL_TAB_LAYOUT);
   private final CardLayout layout = new CardLayout();
   private final Consumer<Editor> active;
   private final Consumer<String> message;

   Editors(Action create, Action open, Consumer<Editor> active, Consumer<String> message) {
      this.active = active;
      this.message = message;
      setLayout(layout);
      JPanel empty = new JPanel(new GridBagLayout());
      empty.setBackground(BG);
      JPanel start = new JPanel();
      start.setLayout(new BoxLayout(start, BoxLayout.Y_AXIS));
      start.setBackground(BG);
      JLabel name = label(KickCIQ.PRODUCT, TEXT);
      name.setIcon(new ImageIcon(mark().getScaledInstance(42, 42, Image.SCALE_SMOOTH)));
      name.setIconTextGap(12);
      name.setFont(FONT.deriveFont(Font.BOLD, 30f));
      name.setBorder(new EmptyBorder(0, 0, 18, 0));
      start.add(name);
      start.add(label("Write, build and debug KickC programs", DIM));
      start.add(Box.createVerticalStrut(24));
      for(Action action : new Action[]{create, open}) {
         JButton b = button(action);
         b.setAlignmentX(LEFT_ALIGNMENT);
         start.add(b);
         start.add(Box.createVerticalStrut(8));
      }
      empty.add(start);
      add(empty, "start");
      add(tabs, "tabs");
      tabs.addChangeListener(e -> active.accept(current()));
   }

   Editor current() { return editor(tabs.getSelectedIndex()); }

   Editor find(Path path) {
      for(int i = 0; i < tabs.getTabCount(); i++)
         if(editor(i).path().equals(path)) return editor(i);
      return null;
   }

   private Editor editor(int i) {
      return i < 0 ? null : (Editor)((JScrollPane)tabs.getComponentAt(i)).getViewport().getView();
   }

   void indexed(Map<Path, Document> files) {
      index.clear();
      index.putAll(files);
      for(int i = 0; i < tabs.getTabCount(); i++) {
         Editor tab = editor(i);
         index.put(tab.path(), tab.document());
      }
   }

   Editor open(Path path) throws IOException {
      for(int i = 0; i < tabs.getTabCount(); i++) {
         if(editor(i).path().equals(path)) {
            tabs.setSelectedIndex(i);
            focusCode();
            return current();
         }
      }
      var editor = new Editor(SourceFile.read(path), index, this::changed);
      editor.addCaretListener(e -> { if(current() == editor) active.accept(editor); });
      JScrollPane pane = editor.pane();
      tabs.addTab(path.getFileName().toString(), null, pane, path.toString());
      tabs.setSelectedComponent(pane);
      layout.show(this, "tabs");
      focusCode();
      return editor;
   }

   private void changed(Editor tab) {
      for(int i = 0; i < tabs.getTabCount(); i++) {
         if(editor(i) == tab) {
            tabs.setTitleAt(i, (tab.dirty() ? "●  " : "") + tab.path().getFileName());
            tabs.setForegroundAt(i, tab.dirty() ? GOLD : TEXT);
            break;
         }
      }
      if(tab == current()) active.accept(tab);
   }

   @Override public void focusCode() {
      if(current() != null) current().requestFocusInWindow();
   }

   boolean save(boolean all) {
      try {
         for(int i = 0; i < tabs.getTabCount(); i++) {
            if(all || current() == editor(i)) editor(i).save();
         }
         return true;
      } catch(IOException ex) {
         message.accept(ex.getMessage());
         return false;
      }
   }

   boolean close(boolean all) {
      for(int i = tabs.getTabCount() - 1; i >= 0; i--) {
         Editor tab = editor(i);
         if(!all && current() != tab) continue;
         if(tab.dirty()) {
            int answer = JOptionPane.showConfirmDialog(this, "Save changes to " + tab.path().getFileName() + "?",
                  KickCIQ.PRODUCT, JOptionPane.YES_NO_CANCEL_OPTION);
            if(answer == JOptionPane.YES_OPTION) {
               tabs.setSelectedIndex(i);
               if(!save(false)) return false;
            } else if(answer != JOptionPane.NO_OPTION) return false;
         }
         tab.close();
         tabs.removeTabAt(i);
         if(!all) break;
      }
      if(all) index.clear();
      if(tabs.getTabCount() == 0) layout.show(this, "start");
      return true;
   }
}
