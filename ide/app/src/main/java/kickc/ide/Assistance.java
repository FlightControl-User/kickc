package kickc.ide;

import kickc.ide.language.KickCLanguage;
import kickc.ide.language.KickCLanguage.Document;
import kickc.ide.language.KickCLanguage.Symbol;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.text.BadLocationException;
import java.awt.*;
import java.awt.event.*;
import java.util.Collection;
import java.util.List;

import static kickc.ide.ui.Ui.*;

/** A non-focusable popup keeps normal typing, IME input and editing in the source area. */
final class Assistance extends KeyAdapter {
   private final Editor editor;
   private final Collection<Document> project;
   private final JList<Symbol> choices = new JList<>();
   private final JLabel detail = label("", DIM);
   private Popup popup;

   Assistance(Editor editor, Collection<Document> project) {
      this.editor = editor;
      this.project = project;
      editor.addKeyListener(this);
      choices.setFocusable(false);
      choices.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
      choices.setBackground(BG);
      onChange(choices, () -> {
         choices.setFont(EDITOR);
         choices.setFixedCellHeight(choices.getFontMetrics(EDITOR).getHeight() + 4);
         detail.setFont(FONT);
      });
      choices.setCellRenderer(new DefaultListCellRenderer() {
         @Override public Component getListCellRendererComponent(JList<?> list, Object value, int i, boolean selected, boolean focus) {
            Symbol item = (Symbol)value;
            super.getListCellRendererComponent(list, item.name() + "   " + item.kind().name().toLowerCase(java.util.Locale.ROOT), i, selected, false);
            setBorder(new EmptyBorder(2, 8, 2, 8));
            setForeground(selected ? MINT : TEXT);
            return this;
         }
      });
      choices.addListSelectionListener(e -> {
         if(choices.getSelectedValue() != null) detail.setText(description(choices.getSelectedValue()));
      });
      choices.addMouseListener(new MouseAdapter() {
         @Override public void mouseClicked(MouseEvent e) {
            if(e.getClickCount() == 2) accept();
         }
      });
      detail.setBorder(new EmptyBorder(6, 9, 6, 9));
   }

   static String description(Symbol item) {
      String doc = item.documentation();
      return "<html><body width='340'><b>" + escape(item.signature()) + "</b>"
            + (doc == null || doc.isBlank() ? "" : "<br>" + escape(doc))
            + (item.path() == null ? "" : "<br>" + escape(item.path().getFileName().toString()) + " · " + item.line())
            + "</body></html>";
   }

   private static String escape(String text) {
      return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
   }

   void suggest(boolean explicit) {
      hide();
      if(!editor.isEditable() || !editor.isShowing()) return;
      Document doc = editor.document();
      int at = editor.getCaretPosition();
      String text = doc.text();
      int start = KickCLanguage.prefixStart(text, at);
      String prefix = text.substring(start, at);
      String line = text.substring(text.lastIndexOf('\n', at - 1) + 1, at);
      if(explicit || prefix.length() >= 2 || prefix.startsWith("#") || line.endsWith(".") || line.endsWith("->")
            || line.matches("\\s*#(?:include|import)\\s*[<\"][^>\"]*") || line.matches("\\s*#pragma\\s+")) {
         List<Symbol> matches = KickCLanguage.complete(doc, at, project);
         if(!matches.isEmpty() && (explicit || matches.size() > 1 || !matches.getFirst().name().equals(prefix))) {
            choices.setListData(matches.toArray(Symbol[]::new));
            choices.setSelectedIndex(0);
            JScrollPane list = scroll(choices);
            list.setPreferredSize(new Dimension(380, Math.min(8, matches.size()) * choices.getFixedCellHeight()));
            show(list);
            return;
         }
      }
      KickCLanguage.callInfo(doc, at, project).ifPresent(this::describe);
   }

   void describe() {
      editor.symbol().or(() -> KickCLanguage.callInfo(editor.document(), editor.getCaretPosition(), project))
            .ifPresent(this::describe);
   }

   private void describe(Symbol symbol) {
      hide();
      detail.setText(description(symbol));
      show(null);
   }

   private void show(JScrollPane list) {
      if(!editor.isShowing()) return;
      JPanel panel = new JPanel(new BorderLayout());
      panel.setBorder(BorderFactory.createLineBorder(EDGE));
      if(list != null) panel.add(list);
      panel.add(detail, BorderLayout.SOUTH);
      try {
         Rectangle caret = editor.modelToView2D(editor.getCaretPosition()).getBounds();
         Point p = new Point(caret.x, caret.y + caret.height);
         SwingUtilities.convertPointToScreen(p, editor);
         Rectangle screen = editor.getGraphicsConfiguration().getBounds();
         Dimension size = panel.getPreferredSize();
         p.x = Math.min(p.x, screen.x + screen.width - size.width);
         if(p.y + size.height > screen.y + screen.height) p.y -= size.height + caret.height;
         popup = PopupFactory.getSharedInstance().getPopup(editor, panel, Math.max(p.x, screen.x), Math.max(p.y, screen.y));
         popup.show();
      } catch(BadLocationException ignored) {
         // The document has changed since the request.
      }
   }

   void hide() {
      if(popup != null) popup.hide();
      popup = null;
      choices.clearSelection();
   }

   @Override public void keyPressed(KeyEvent e) {
      if(popup == null) return;
      if(e.getKeyCode() == KeyEvent.VK_ESCAPE) {
         hide();
         e.consume();
      } else if(choices.getSelectedIndex() >= 0) {
         switch(e.getKeyCode()) {
            case KeyEvent.VK_UP, KeyEvent.VK_DOWN -> {
               int delta = e.getKeyCode() == KeyEvent.VK_UP ? -1 : 1;
               int next = Math.floorMod(choices.getSelectedIndex() + delta, choices.getModel().getSize());
               choices.setSelectedIndex(next);
               choices.ensureIndexIsVisible(next);
            }
            case KeyEvent.VK_TAB, KeyEvent.VK_ENTER -> accept();
            default -> { return; }
         }
         e.consume();
      }
   }

   private void accept() {
      Symbol item = choices.getSelectedValue();
      if(item == null || !editor.isEditable()) return;
      hide();
      String text = editor.getText();
      int end = editor.getCaretPosition();
      int start = KickCLanguage.prefixStart(text, end);
      editor.replaceRange(item.name(), start, end);
      editor.setCaretPosition(start + item.name().length());
   }
}
