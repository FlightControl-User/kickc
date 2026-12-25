package kickc.ide.machine;

import kickc.ide.compiler.LinkerFile;
import kickc.ide.compiler.MachineFile;
import kickc.ide.ui.Ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.undo.CompoundEdit;
import javax.swing.undo.UndoManager;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import static kickc.ide.ui.Ui.*;

/** A live source buffer shared by the placement map, directive tables and script editor. */
final class LinkerEditor extends JPanel {
   private final MachineFile machine;
   private final Supplier<String> start;
   private final Supplier<List<String>> reserved;
   private final JComboBox<String> selector;
   private final JLabel origin = label("", DIM);
   private final JLabel destination = label("", MINT);
   private final JLabel status = label("", DIM);
   private final JButton details = button(Ui.action("Details", null, this::showWarnings));
   private final JButton entry = button(Ui.action("Edit entry point", null, this::editEntry));
   private final JTextArea source = new JTextArea();
   private final JTabbedPane views = new JTabbedPane();
   private final LinkerMap map = new LinkerMap();
   private final LinkerTable segments, outputs;
   private final UndoManager undo = new UndoManager();
   private CompoundEdit rewrite;
   private final JPanel body = new JPanel(new BorderLayout(0, 4));
   private final List<String> warnings = new ArrayList<>();
   private LinkerFile file;
   private LinkerScript script;
   private String selection;

   LinkerEditor(MachineFile machine, List<String> scripts, String name, Supplier<String> start,
                Supplier<List<String>> reserved) {
      super(new BorderLayout(0, 8));
      this.machine = machine;
      this.start = start;
      this.reserved = reserved;
      setBorder(new EmptyBorder(10, 12, 6, 12));
      selector = new JComboBox<>(scripts.toArray(String[]::new));
      selector.setName("link");
      Ui.onChange(selector, () -> selector.setFont(EDITOR));
      selector.setEditable(true);
      selector.setPrototypeDisplayValue("my-project-layout.ld");
      selector.setToolTipText("Choose a script or enter a project-relative .ld path and press Enter");
      var heading = new JPanel(new BorderLayout(12, 5));
      var choice = new JPanel(new BorderLayout(8, 0));
      JLabel title = label("Script", DIM);
      title.setLabelFor(selector);
      title.setPreferredSize(new Dimension(title.getPreferredSize().width + 8, title.getPreferredSize().height));
      choice.add(title, BorderLayout.WEST);
      choice.add(selector);
      heading.add(choice, BorderLayout.WEST);
      heading.add(destination);
      heading.add(origin, BorderLayout.SOUTH);
      add(heading, BorderLayout.NORTH);

      segments = new LinkerTable(true, start, this::replace);
      outputs = new LinkerTable(false, start, this::replace);
      views.addTab("Segments", segments.panel(label("Choose Start or After. Size limit is a byte count and sets Max.", DIM)));
      var outputHint = new JPanel(new BorderLayout());
      outputHint.add(label("%O uses the build filename. %E uses the KickC entry symbol.", DIM));
      outputHint.add(entry, BorderLayout.EAST);
      views.addTab("Output", outputs.panel(outputHint));
      views.addTab("Script", sourceView());
      views.addChangeListener(e -> finishTables());
      body.add(map, BorderLayout.NORTH);
      body.add(views);
      var footer = new JPanel(new BorderLayout());
      status.setName("Layout diagnostics");
      footer.add(status);
      footer.add(details, BorderLayout.EAST);
      body.add(footer, BorderLayout.SOUTH);
      add(body);

      selector.setSelectedItem(name);
      select(name);
      selector.addActionListener(e -> select(name()));
   }

   private JPanel sourceView() {
      source.setName("Layout source");
      Ui.onChange(source, () -> source.setFont(EDITOR));
      source.setBackground(BG);
      source.setCaretColor(MINT);
      source.setTabSize(4);
      source.setBorder(new EmptyBorder(6, 8, 6, 8));
      source.getDocument().addDocumentListener(new DocumentListener() {
         @Override public void insertUpdate(DocumentEvent e) { changedUpdate(e); }
         @Override public void removeUpdate(DocumentEvent e) { changedUpdate(e); }
         @Override public void changedUpdate(DocumentEvent e) {
            if(rewrite == null) parse();
         }
      });
      source.getDocument().addUndoableEditListener(e -> {
         if(rewrite == null) undo.addEdit(e.getEdit());
         else rewrite.addEdit(e.getEdit());
      });
      JPanel pane = new JPanel(new BorderLayout(0, 4));
      JPanel tools = new JPanel(new BorderLayout());
      tools.add(label("  %P   Machine start address       %E   Entry symbol       %O   Output filename", DIM));
      var history = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
      for(Action a : List.of(
            Ui.action("Undo", "ctrl Z", () -> { if(undo.canUndo()) undo.undo(); }),
            Ui.action("Redo", "ctrl Y", () -> { if(undo.canRedo()) undo.redo(); }))) {
         source.getInputMap().put((KeyStroke)a.getValue(Action.ACCELERATOR_KEY), a.getValue(Action.NAME));
         source.getActionMap().put(a.getValue(Action.NAME), a);
         history.add(button(a));
      }
      tools.add(history, BorderLayout.EAST);
      pane.add(scroll(source));
      pane.add(tools, BorderLayout.SOUTH);
      return pane;
   }

   String name() { return selector.getEditor().getItem().toString().strip(); }
   LinkerFile file() { return file; }
   String text() { return source.getText(); }
   boolean modified() { return file != null && !text().equals(file.text()); }

   private void finishTables() {
      segments.finish();
      outputs.finish();
   }

   void finish() {
      finishTables();
      // An editable combo box may still have uncommitted text when the user clicks Save.
      if(!select(name())) throw new IllegalArgumentException("The edited script is still selected.");
   }

   private boolean select(String name) {
      if(name.equals(selection)) return true;
      finishTables();
      if(modified() && JOptionPane.showConfirmDialog(this, "Discard edits to " + selection + " and switch scripts?",
            "Layout", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
         selector.setSelectedItem(selection);
         return false;
      }
      selection = name;
      file = null;
      try {
         file = machine.linker(name);
         destination.setText(file.fromSdk() ? "Edits create target/" + file.projectName()
               : "Edits affect all project targets using this script");
         destination.setToolTipText(file.destination().toString());
         origin.setText((file.fromSdk() ? "SDK    " : "Project    ") + file.source());
         origin.setForeground(DIM);
         replace(file.text());
      } catch(IOException ex) {
         destination.setText("");
         destination.setToolTipText(null);
         origin.setText(ex.getMessage());
         origin.setForeground(RED);
         replace("");
      }
      origin.setToolTipText(origin.getText());
      body.setVisible(file != null);
      undo.discardAllEdits();
      return true;
   }

   /** Explicitly stage the SDK text when a local script shadows the SDK's default script. */
   void loadDefault(Path sdkTargets) throws IOException {
      if(file == null || file.fromSdk()) return;
      Path path = sdkTargets.resolve(name()).normalize();
      if(path.startsWith(sdkTargets) && Files.isRegularFile(path)) replace(Files.readString(path).replace("\r\n", "\n"));
   }

   private void replace(String text) {
      if(text.equals(text()) && script != null) return;
      rewrite = new CompoundEdit();
      source.setText(text);
      source.setCaretPosition(0);
      rewrite.end();
      undo.addEdit(rewrite);
      rewrite = null;
      parse();
   }

   private void parse() {
      script = new LinkerScript(text());
      outputs.show(script);
      refresh();
   }

   void refresh() {
      if(file == null) return;
      segments.show(script);
      map.update(script, start.get(), reserved.get());
      entry.setText(script.entryOffset() < 0 ? "View entry code" : "Edit entry point");
      warnings.clear();
      warnings.addAll(map.warnings());
      if(text().isBlank()) warnings.add("The script is empty.");
      for(var output : script.outputs()) {
         if(output.get("name").isBlank()) warnings.add("An output file has no name.");
      }
      status.setForeground(warnings.isEmpty() ? DIM : GOLD);
      status.setText(warnings.isEmpty() ? "Build to verify final addresses and sizes."
            : warnings.size() + (warnings.size() == 1 ? " warning    " : " warnings    ") + warnings.getFirst());
      details.setVisible(!warnings.isEmpty());
   }

   private void editEntry() {
      finishTables();
      views.setSelectedIndex(2);
      source.requestFocusInWindow();
      int at = script.entryOffset();
      if(at < 0) source.setCaretPosition(0);
      else source.select(at, at + 2);
   }

   private void showWarnings() {
      var text = new JTextArea(String.join("\n\n", warnings), Math.min(12, 3 * warnings.size()), 48);
      text.setEditable(false);
      text.setLineWrap(true);
      text.setWrapStyleWord(true);
      text.setCaretPosition(0);
      JOptionPane.showMessageDialog(this, scroll(text), "Layout warnings", JOptionPane.WARNING_MESSAGE);
   }
}
