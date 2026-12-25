package kickc.ide;

import kickc.ide.compiler.Diagnostic;
import kickc.ide.compiler.KickCCompiler;
import kickc.ide.machine.LinkerScript;
import kickc.ide.ui.Ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import static kickc.ide.ui.Ui.*;

/** Compiler output and navigable diagnostics for the most recent build. */
final class BuildPanel extends JPanel {
   private final JTextPane console = new JTextPane();
   private final DefaultListModel<Diagnostic> problems = new DefaultListModel<>();
   private final JList<Diagnostic> list = new JList<>(problems);
   private final JPanel details = new JPanel(new BorderLayout());
   private final JLabel heading = label("", DIM);
   private final JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, true, scroll(console), null);
   private final Consumer<Boolean> finished;
   private SwingWorker<Integer, Runnable> worker;
   private KickCCompiler running;
   private volatile boolean cancelled;

   BuildPanel(Consumer<Diagnostic> navigate, Consumer<Boolean> finished) {
      super(new BorderLayout());
      this.finished = finished;
      console.setEditable(false);
      Ui.onChange(console, () -> console.setFont(FONT));
      console.setBackground(BG);
      console.setSelectionColor(SELECT);
      console.setSelectedTextColor(TEXT);
      console.setBorder(new EmptyBorder(6, 10, 6, 10));

      list.setBackground(BG);
      Ui.onChange(list, () -> list.setFont(FONT));
      list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
      list.setCellRenderer((rows, problem, index, selected, focused) -> {
         String location = problem.file().getFileName() + ":" + problem.line() + ":" + problem.column();
         JLabel row = label(location + "   " + problem.message(), problem.warning() ? GOLD : RED);
         row.setFont(rows.getFont());
         row.setOpaque(true);
         row.setBackground(selected ? SELECT : BG);
         row.setBorder(new EmptyBorder(4, 9, 4, 9));
         row.setToolTipText(problem.file() + "   " + problem.message());
         return row;
      });
      list.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "navigate");
      list.getActionMap().put("navigate", Ui.action("Go to source", null, () -> {
         if(list.getSelectedValue() != null) navigate.accept(list.getSelectedValue());
      }));
      list.addMouseListener(new MouseAdapter() {
         @Override public void mouseClicked(MouseEvent e) {
            if(e.getClickCount() != 2 || !SwingUtilities.isLeftMouseButton(e)) return;
            int row = list.locationToIndex(e.getPoint());
            if(row >= 0 && list.getCellBounds(row, row).contains(e.getPoint())) navigate.accept(problems.get(row));
         }
      });
      heading.setBorder(new EmptyBorder(4, 9, 4, 9));
      details.add(heading, BorderLayout.NORTH);
      details.add(scroll(list));
      split.setBorder(null);
      split.setResizeWeight(0.6);
      add(split);
      reset();
   }

   private void addProblem(Diagnostic problem) {
      problems.addElement(problem);
      heading.setText("Problems (" + problems.size() + ")     Double-click or press Enter to open");
      if(problems.size() == 1) {
         list.setSelectedIndex(0);
         split.setRightComponent(details);
         split.setDividerSize(5);
         split.setDividerLocation(0.6);
      }
   }

   private void append(String line, Color color) {
      var doc = console.getStyledDocument();
      var style = new SimpleAttributeSet();
      StyleConstants.setForeground(style, color);
      try {
         doc.insertString(doc.getLength(), line + "\n", style);
         console.setCaretPosition(doc.getLength());
      } catch(BadLocationException ex) {
         throw new IllegalStateException(ex);
      }
   }

   boolean busy() {
      return worker != null;
   }

   void reset() {
      if(!busy()) {
         clearOutput();
         append("Ready to compile.", MUTED);
      }
   }

   private void clearOutput() {
      console.setText("");
      problems.clear();
      split.setRightComponent(null);
      split.setDividerSize(0);
   }

   void cancel() {
      if(!busy()) return;
      cancelled = true;
      // Cancelling a queued SwingWorker can prevent done() from running on Java 25.
      if(worker.getState() == SwingWorker.StateValue.STARTED) worker.cancel(true);
      running.cancel();
   }

   void build(KickCCompiler compiler, Path root, Path entry, String target, DebugConfiguration debug, boolean overrideTarget) {
      if(busy()) return;
      cancelled = false;
      running = compiler;
      clearOutput();
      append("Building " + entry + " for " + target, BLUE);
      Path program = compiler.program(root, entry, debug == null ? "prg" : debug.extension());
      worker = new SwingWorker<>() {
         @Override protected Integer doInBackground() throws Exception {
            if(cancelled) return -1;
            // A custom linker script can leave an older binary in the output folder.
            var previous = debug != null && Files.exists(program) ? Files.getLastModifiedTime(program) : null;
            var result = compiler.build(root, entry, target, overrideTarget,
                  line -> publish(() -> append(line, line.contains(" error:") ? RED : TEXT)),
                  problem -> publish(() -> addProblem(problem)));
            if(debug != null && result.exitCode() == 0) {
               if(!Files.isRegularFile(program) || Files.getLastModifiedTime(program).equals(previous))
                  throw new IOException("Build succeeded but produced no new " + program.getFileName() + " to debug.");
               String type = debug.external() ? "" : LinkerScript.nonPrgType(result.upstart(), program);
               if(!type.isEmpty())
                  throw new IOException("Build succeeded. Cannot debug " + program.getFileName() + " in " + type
                        + " format. Set its output format to prg in Layout.");
            }
            return result.exitCode();
         }

         @Override protected void process(List<Runnable> updates) {
            if(worker == this && !cancelled) updates.forEach(Runnable::run);
         }

         @Override protected void done() {
            boolean success = false;
            try {
               if(cancelled) {
                  append("Build cancelled.", GOLD);
                  return;
               }
               int result = get();
               if(result != 0) {
                  append("Build failed (exit code " + result + ").", RED);
                  return;
               }
               append("Build succeeded. Output in " + root.resolve("build"), MINT);
               if(debug != null) debug.launch(program, target);
               success = true;
            } catch(InterruptedException ex) {
               Thread.currentThread().interrupt();
               append("Build interrupted.", GOLD);
            } catch(ExecutionException ex) {
               Throwable cause = ex.getCause();
               append(cause.getMessage() == null ? cause.toString() : cause.getMessage(), RED);
            } catch(IOException | RuntimeException ex) {
               append("Cannot open debugger. " + ex.getMessage(), RED);
            } finally {
               running = null;
               worker = null;
               finished.accept(success);
            }
         }
      };
      worker.execute();
   }
}
