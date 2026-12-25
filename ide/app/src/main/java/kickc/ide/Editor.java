package kickc.ide;

import kickc.ide.language.KickCLanguage;
import kickc.ide.language.KickCLanguage.Document;
import kickc.ide.language.KickCLanguage.Span;
import kickc.ide.language.KickCLanguage.Symbol;
import kickc.ide.ui.Ui;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.plaf.basic.BasicTextAreaUI;
import javax.swing.text.BadLocationException;
import javax.swing.text.Element;
import javax.swing.text.PlainView;
import javax.swing.text.Segment;
import javax.swing.text.Utilities;
import javax.swing.text.View;
import javax.swing.undo.UndoManager;
import java.awt.*;
import java.awt.event.*;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

import static kickc.ide.ui.Ui.*;

/** A tab owns its undo history and replaces the on-disk index entry while editing. */
final class Editor extends JTextArea {
   private SourceFile file;
   private final Map<Path, Document> index;
   private final Consumer<Editor> changed;
   private final Function<String, Path> resolveInclude;
   private final Consumer<Symbol> definition;
   private final UndoManager undo = new UndoManager();
   private final Timer parse;
   private final Assistance assistance;
   private Document snapshot;
   private boolean dirty;

   Editor(SourceFile file, Map<Path, Document> index, Consumer<Editor> changed,
          Function<String, Path> resolveInclude, Consumer<Symbol> definition) {
      super(file.text());
      this.file = file;
      this.index = index;
      this.changed = changed;
      this.resolveInclude = resolveInclude;
      this.definition = definition;
      setUI(new BasicTextAreaUI() {
         @Override public View create(Element element) { return new SyntaxView(element); }
      });
      setBackground(BG);
      setForeground(TEXT);
      setCaretColor(MINT);
      setSelectionColor(SELECT);
      setSelectedTextColor(TEXT);
      Ui.onChange(this, () -> setFont(EDITOR));
      setTabSize(4);
      setMargin(new Insets(7, 9, 7, 9));
      setCaretPosition(0);
      setToolTipText("");
      analyze();
      assistance = new Assistance(this, index.values());
      parse = new Timer(135, e -> {
         analyze();
         changed.accept(this);
         if(isFocusOwner()) assistance.suggest(false);
      });
      parse.setRepeats(false);
      getDocument().addUndoableEditListener(undo);
      getDocument().addDocumentListener(new DocumentListener() {
         @Override public void insertUpdate(DocumentEvent e) { edit(); }
         @Override public void removeUpdate(DocumentEvent e) { edit(); }
         @Override public void changedUpdate(DocumentEvent e) {}
         private void edit() {
            dirty = true;
            parse.restart();
            changed.accept(Editor.this);
         }
      });
      addCaretListener(e -> assistance.hide());
      addMouseListener(new MouseAdapter() {
         @Override public void mousePressed(MouseEvent e) { popup(e); }
         @Override public void mouseReleased(MouseEvent e) { popup(e); }
         private void popup(MouseEvent e) {
            if(!e.isPopupTrigger()) return;
            int offset = viewToModel2D(e.getPoint());
            if(offset < 0) return;
            includeMenu(offset).ifPresent(menu -> {
               assistance.hide();
               menu.show(Editor.this, e.getX(), e.getY());
            });
         }
      });
      addFocusListener(new FocusAdapter() {
         @Override public void focusLost(FocusEvent e) { assistance.hide(); }
      });
      bind("ctrl SPACE", () -> assistance.suggest(true));
      bind("ctrl Q", assistance::describe);
      bind("ctrl Z", this::undo);
      bind("ctrl Y", this::redo);
      bind("ENTER", this::newline);
   }

   private void bind(String key, Runnable action) {
      getInputMap().put(KeyStroke.getKeyStroke(key), key);
      getActionMap().put(key, Ui.action(key, null, action));
   }

   private void newline() {
      if(!isEditable()) return;
      String text = getText();
      int start = text.lastIndexOf('\n', getSelectionStart() - 1) + 1;
      String before = text.substring(start, getSelectionStart());
      String indent = before.substring(0, before.length() - before.stripLeading().length());
      replaceSelection("\n" + indent + (before.stripTrailing().endsWith("{") ? "    " : ""));
   }

   Path path() { return file.path(); }
   boolean dirty() { return dirty; }
   void undo() { if(undo.canUndo()) undo.undo(); }
   void redo() { if(undo.canRedo()) undo.redo(); }

   void save() throws IOException {
      if(dirty) {
         file = file.save(getText());
         dirty = false;
         changed.accept(this);
      }
   }

   /** Synchronize a configuration file after a change made by the IDE. */
   void reload() throws IOException {
      if(dirty) return;
      file = SourceFile.read(path());
      setText(file.text());
      setCaretPosition(0);
      undo.discardAllEdits();
      dirty = false;
      changed.accept(this);
   }

   void close() {
      parse.stop();
      assistance.hide();
      if(dirty) index.put(path(), KickCLanguage.analyze(path(), file.text()));
      else index.put(path(), document());
   }

   private void analyze() {
      snapshot = KickCLanguage.analyze(path(), getText());
      index.put(path(), snapshot);
      repaint();
   }

   Document document() {
      if(parse.isRunning()) {
         parse.stop();
         analyze();
         changed.accept(this);
      }
      return snapshot;
   }

   Document snapshot() { return snapshot; }

   Optional<Symbol> symbol() {
      return KickCLanguage.info(document(), getCaretPosition(), index.values(), resolveInclude);
   }

   Optional<JPopupMenu> includeMenu(int offset) {
      return KickCLanguage.info(document(), offset, index.values(), resolveInclude)
            .filter(symbol -> symbol.kind() == KickCLanguage.Kind.STRING)
            .map(symbol -> {
               JPopupMenu menu = new JPopupMenu();
               JMenuItem open = menu.add(Ui.action("Open include file", null, () -> definition.accept(symbol)));
               open.setEnabled(symbol.path() != null);
               open.setToolTipText(symbol.documentation());
               return menu;
            });
   }

   @Override public String getToolTipText(MouseEvent event) {
      if(parse.isRunning()) return null;
      int offset = viewToModel2D(event.getPoint());
      if(offset < 0) return null;
      return KickCLanguage.info(snapshot, offset, index.values(), resolveInclude).map(Assistance::description).orElse(null);
   }

   void jump(int line, int column) {
      Element lines = getDocument().getDefaultRootElement();
      Element row = lines.getElement(Math.clamp(line - 1, 0, lines.getElementCount() - 1));
      setCaretPosition(Math.min(row.getStartOffset() + Math.max(0, column - 1), row.getEndOffset() - 1));
      requestFocusInWindow();
   }

   JScrollPane pane() {
      JScrollPane pane = scroll(this);
      JComponent gutter = new JComponent() {
         @Override public Dimension getPreferredSize() {
            return new Dimension(20 + getFontMetrics(Editor.this.getFont()).charWidth('0') * Math.max(3, Integer.toString(getLineCount()).length()),
                  Editor.this.getPreferredSize().height);
         }
         @Override protected void paintComponent(Graphics g) {
            Ui.textAntialiasing(g);
            g.setColor(PANEL);
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setFont(Editor.this.getFont());
            FontMetrics metrics = g.getFontMetrics();
            Rectangle clip = g.getClipBounds();
            int h = metrics.getHeight(), top = Editor.this.getInsets().top;
            int current = getDocument().getDefaultRootElement().getElementIndex(getCaretPosition());
            for(int i = Math.max(0, (clip.y - top) / h); i < getLineCount() && top + i * h < clip.y + clip.height; i++) {
               String number = Integer.toString(i + 1);
               g.setColor(i == current ? MINT : MUTED);
               g.drawString(number, getWidth() - metrics.stringWidth(number) - 9, top + i * h + metrics.getAscent());
            }
         }
      };
      addCaretListener(e -> { gutter.revalidate(); gutter.repaint(); });
      addPropertyChangeListener("font", e -> { gutter.revalidate(); gutter.repaint(); });
      pane.setRowHeaderView(gutter);
      pane.getViewport().addChangeListener(e -> assistance.hide());
      return pane;
   }

   /** Paint tokens without modifying the document, caret or undo stack. */
   private final class SyntaxView extends PlainView {
      SyntaxView(Element element) { super(element); }

      @Override public void paint(Graphics g, Shape allocation) {
         Ui.textAntialiasing(g);
         super.paint(g, allocation);
      }

      private float draw(Graphics2D g, float x, float y, int start, int end) throws BadLocationException {
         Segment text = getLineBuffer();
         getDocument().getText(start, end - start, text);
         return Utilities.drawTabbedText(text, x, y, g, this, start);
      }

      @Override protected float drawUnselectedText(Graphics2D g, float x, float y, int start, int end)
            throws BadLocationException {
         if(snapshot == null) return super.drawUnselectedText(g, x, y, start, end);
         var spans = snapshot.spans();
         int lo = 0, hi = spans.size();
         while(lo < hi) {
            int mid = (lo + hi) >>> 1;
            if(spans.get(mid).end() <= start) lo = mid + 1;
            else hi = mid;
         }
         for(int i = lo; i < spans.size() && start < end; i++) {
            Span span = spans.get(i);
            if(span.start() >= end) break;
            if(start < span.start()) {
               g.setColor(TEXT);
               x = draw(g, x, y, start, span.start());
               start = span.start();
            }
            g.setColor(switch(span.kind()) {
               case COMMENT -> MUTED;
               case KEYWORD, DIRECTIVE -> PURPLE;
               case STRING -> MINT;
               case FUNCTION, NUMBER, CONSTANT -> GOLD;
               case ASSEMBLY, TYPE -> BLUE;
               default -> TEXT;
            });
            int stop = Math.min(end, span.end());
            x = draw(g, x, y, start, stop);
            start = stop;
         }
         g.setColor(TEXT);
         return start < end ? super.drawUnselectedText(g, x, y, start, end) : x;
      }
   }
}
