package kickc.ide;

import kickc.ide.compiler.KickCCompiler;
import kickc.ide.compiler.MachineFile;
import kickc.ide.machine.MachineProperties;
import kickc.ide.language.KickCLanguage.Document;
import kickc.ide.language.KickCLanguage.Kind;
import kickc.ide.language.KickCLanguage.Symbol;
import kickc.ide.ui.Docking;
import kickc.ide.ui.ToolRow;
import kickc.ide.ui.Ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import static kickc.ide.ui.Ui.*;

final class Workbench extends JPanel {
   private final KickCCompiler compiler = new KickCCompiler();
   private final Docking docks = new Docking(KickCIQ.PRODUCT, Docking.Layout.EDIT);
   private final JMenuBar menu = new JMenuBar();
   private final JLabel status = label("Open a project folder or create a project", DIM);
   private final JLabel position = label("", BLUE);
   private final JLabel state = label("READY", MINT);
   private final JComboBox<Path> entry = new JComboBox<>();
   private final TargetSelector target = new TargetSelector();
   private final JList<Symbol> outline = new JList<>();
   private final Action create = Ui.action("New project…", "ctrl shift N", this::createProject);
   private final Action open = Ui.action("Open project…", "ctrl K", this::choose);
   private final Action newFile = Ui.action("New file…", "ctrl N", () -> createItem(false));
   private final Action save = Ui.action("Save", "ctrl S", () -> save(false));
   private final Action saveAll = Ui.action("Save all", "ctrl shift S", () -> save(true));
   private final Action close = Ui.action("Close tab", "ctrl W", () -> closeTab());
   private final Action build = Ui.action("Build", "ctrl B", () -> build(false));
   private final Action useEntryTarget = Ui.action("Use entry target", null, () -> changeTarget(""));
   private final Action properties = Ui.action("Machine properties…", "ctrl alt M", this::machineProperties);
   private final Action configureDebug = Ui.action("Debug configuration…", null, () -> {
      target.configureDebug();
      update();
   });
   private final Action debug = Ui.action("Debug", "F5", () -> build(true));
   private final Action cancel = Ui.action("Cancel build", "shift F5", this::cancel);
   private final Editors editors = new Editors(create, open, this::active, this::error);
   private final ProjectTree tree = new ProjectTree(this::edit, this::refresh, () -> createItem(false), () -> createItem(true));
   private final BuildPanel output = new BuildPanel(d -> navigate(d.file(), d.line(), d.column()), this::finished);
   private final Runnable exit;
   private Project project;
   private ProjectIndex index;
   private SwingWorker<Project, Void> scan;
   private Document outlined;
   private boolean closed;

   Workbench(Runnable exit) {
      super(new BorderLayout());
      this.exit = exit;
      docks.addView("Project", Docking.Slot.SOURCE, tree);
      docks.addView("Source", Docking.Slot.ASM, editors);
      docks.addView("Outline", Docking.Slot.DISPLAY, outline());
      docks.addView("Build", Docking.Slot.INSPECT, output);
      menus();
      entry.setName("Entry file");
      entry.addActionListener(e -> {
         followEntryTarget();
         update();
      });
      target.addActionListener(e -> changeTarget(target.id()));
      add(toolbar(), BorderLayout.NORTH);
      add(docks);
      JPanel footer = new JPanel(new BorderLayout(16, 0));
      footer.setBorder(new EmptyBorder(6, 12, 6, 12));
      Ui.onChange(footer, () -> {
         state.setFont(FONT.deriveFont(Font.BOLD));
         position.setFont(FONT);
      });
      footer.add(state, BorderLayout.WEST);
      footer.add(status);
      footer.add(position, BorderLayout.EAST);
      add(footer, BorderLayout.SOUTH);
      update();
   }

   JMenuBar menu() { return menu; }

   private void menus() {
      JMenu file = menu.add(new JMenu("File"));
      file.add(create);
      file.add(open);
      file.add(newFile);
      file.add(Ui.action("Refresh project", "ctrl R", this::refresh));
      file.addSeparator();
      file.add(save);
      file.add(saveAll);
      file.add(close);
      file.add(Ui.action("Exit", null, this::quit));
      JMenu edit = menu.add(new JMenu("Edit"));
      edit.add(command("Undo", "ctrl Z", Editor::undo));
      edit.add(command("Redo", "ctrl Y", Editor::redo));
      edit.addSeparator();
      edit.add(command("Cut", "ctrl X", Editor::cut));
      edit.add(command("Copy", "ctrl C", Editor::copy));
      edit.add(command("Paste", "ctrl V", Editor::paste));
      edit.add(command("Find…", "ctrl F", this::find));
      edit.add(command("Complete", "ctrl SPACE", e -> e.getActionMap().get("ctrl SPACE").actionPerformed(null)));
      edit.add(command("Quick information", "ctrl Q", e -> e.getActionMap().get("ctrl Q").actionPerformed(null)));
      edit.add(command("Go to definition", "F12", e -> e.symbol().ifPresent(this::definition)));
      JMenu run = menu.add(new JMenu("Build"));
      run.add(useEntryTarget);
      run.add(properties);
      run.add(configureDebug);
      run.addSeparator();
      run.add(build);
      run.add(debug);
      run.add(cancel);
      var firmware = KickCIQ.FIRMWARE.stream().filter(model -> Debugger.supports(model.id())).toList();
      if(!firmware.isEmpty()) run.addSeparator();
      for(var model : firmware) {
         run.add(Ui.action("Debug " + model.label() + "…", null, () -> debugMachine(model.id(), null)));
      }
      menu.add(docks.menu());
      JMenu view = menu.add(new JMenu("View"));
      Ui.addAppearanceItems(view, this);
      menu.add(new JMenu("Help")).add(Ui.action("Using KickC-IQ", "F1", () ->
            JOptionPane.showMessageDialog(this, """
                  New project lists machines from KickC .tgt files. The toolbar saves your target for this project.
                  Ctrl+Alt+M edits machine properties for the current project.
                  Double-click a project file to open it. Choose the .c entry file in the toolbar.
                  Ctrl+Space completes code. Hover or press Ctrl+Q for information. F12 opens a declaration.
                  Right-click #include or #import and choose Open include file, or press F12.
                  Ctrl+B saves all tabs and builds. Double-click a problem to jump to its source.
                  F5 builds and starts the runtime or emulator selected in Build → Debug configuration.
                  Drag view tabs to rearrange them. Reopen hidden views from Window.
                  """, KickCIQ.PRODUCT, JOptionPane.PLAIN_MESSAGE)));
   }

   void debugMachine(String id, Path program) {
      try {
         if(program == null) Debugger.boot(id);
         else Debugger.open(program, id);
      } catch(IOException ex) {
         error(ex.getMessage());
      }
   }

   private Action command(String name, String key, Consumer<Editor> task) {
      return Ui.action(name, key, () -> {
         Editor current = editors.current();
         if(current != null) task.accept(current);
      });
   }

   private JPanel toolbar() {
      JPanel bar = new ToolRow(4, 6);
      JLabel brand = label(KickCIQ.PRODUCT, TEXT);
      brand.setIcon(new ImageIcon(mark().getScaledInstance(26, 26, Image.SCALE_SMOOTH)));
      Ui.onChange(brand, () -> brand.setFont(FONT.deriveFont(Font.BOLD, FONT.getSize2D() + 6)));
      brand.setBorder(new EmptyBorder(0, 7, 0, 10));
      bar.add(brand);
      bar.add(button(open));
      bar.add(button(save));
      bar.add(label("   Entry ", DIM));
      entry.setPrototypeDisplayValue(Path.of("src", "main-program.c"));
      bar.add(entry);
      bar.add(label("   Target ", DIM));
      target.setPrototypeDisplayValue("atari2600-cartridge");
      bar.add(target);
      JButton configure = button(properties);
      configure.setText("");
      configure.getAccessibleContext().setAccessibleName("Machine properties");
      configure.setIcon(icon(BLUE, g -> {
         for(int y : new int[]{4, 9, 14}) {
            int x = y == 9 ? 11 : 5;
            g.drawLine(1, y, x - 2, y);
            g.drawOval(x - 2, y - 2, 4, 4);
            g.drawLine(x + 2, y, 16, y);
         }
      }));
      bar.add(configure);
      JButton compile = button(build);
      compile.putClientProperty("primary", true);
      bar.add(compile);
      JButton launch = button(debug);
      launch.setIcon(icon(MINT, g -> g.fillPolygon(new int[]{4, 15, 4}, new int[]{2, 9, 16}, 3)));
      bar.add(launch);
      JButton stop = button(cancel);
      stop.setText("");
      stop.setIcon(icon(RED, g -> g.fillRoundRect(3, 3, 12, 12, 3, 3)));
      bar.add(stop);
      return bar;
   }

   private JScrollPane outline() {
      outline.setName("Outline");
      Ui.onChange(outline, () -> outline.setFont(FONT));
      outline.setBackground(BG);
      outline.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
      outline.setCellRenderer((list, symbol, i, selected, focused) -> {
         String name = symbol.kind() == Kind.FUNCTION ? symbol.name() + "()" : symbol.name();
         JLabel row = label(name + "   " + symbol.line(), switch(symbol.kind()) {
            case FUNCTION -> GOLD;
            case DIRECTIVE -> PURPLE;
            case TYPE -> BLUE;
            default -> MINT;
         });
         row.setFont(list.getFont());
         row.setOpaque(true);
         row.setBackground(selected ? SELECT : BG);
         row.setBorder(new EmptyBorder(4, 10, 4, 6));
         row.setToolTipText(Assistance.description(symbol));
         return row;
      });
      outline.addMouseListener(new MouseAdapter() {
         @Override public void mouseClicked(MouseEvent e) {
            if(e.getClickCount() == 2) definition(outline.getSelectedValue());
         }
      });
      outline.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "open");
      outline.getActionMap().put("open", Ui.action("Open", null, () -> definition(outline.getSelectedValue())));
      return scroll(outline);
   }

   private void active(Editor tab) {
      Document next = tab == null ? null : tab.snapshot();
      if(outlined != next) {
         outlined = next;
         outline.setListData(next == null ? new Symbol[0] : next.outline().toArray(Symbol[]::new));
         if(next != null && project != null && entry.getSelectedItem() instanceof Path file
               && next.path().equals(project.root().resolve(file))) followEntryTarget();
      }
      if(tab == null) position.setText("");
      else {
         var lines = tab.getDocument().getDefaultRootElement();
         int at = tab.getCaretPosition(), line = lines.getElementIndex(at);
         position.setText((tab.isEditable() ? "" : "Read only   ") + "Ln " + (line + 1)
               + "   Col " + (at - lines.getElement(line).getStartOffset() + 1) + "   UTF-8");
      }
      update();
   }

   private void update() {
      boolean idle = !output.busy() && scan == null;
      boolean ready = project != null && idle;
      boolean editor = editors.current() != null;
      open.setEnabled(idle);
      create.setEnabled(idle);
      newFile.setEnabled(ready);
      close.setEnabled(editor);
      save.setEnabled(editor && editors.current().isEditable());
      saveAll.setEnabled(editor);
      entry.setEnabled(ready);
      entry.setToolTipText(entry.getSelectedItem() == null ? "Choose a .c file" : entry.getSelectedItem().toString());
      target.setEnabled(ready);
      useEntryTarget.setEnabled(ready && project.overrideTarget());
      properties.setEnabled(ready && target.available());
      configureDebug.setEnabled(properties.isEnabled());
      build.setEnabled(ready && entry.getSelectedItem() != null && target.available());
      debug.setEnabled(build.isEnabled() && target.canDebug());
      cancel.setEnabled(output.busy());
   }

   private String entryTarget() {
      if(!project.overrideTarget() && entry.getSelectedItem() instanceof Path file) {
         try {
            return editors.document(project.root().resolve(file)).target().orElse(Project.DEFAULT_TARGET);
         } catch(IOException ex) {
            status.setText(ex.getMessage());
         }
      }
      return project.target();
   }

   private void followEntryTarget() {
      if(project == null || scan != null || output.busy() || project.overrideTarget()) return;
      String name = entryTarget();
      if(!name.equals(target.id())) {
         target.select(name);
         machineChanged();
      }
   }

   private void changeTarget(String name) {
      if(project == null || scan != null || project.savedTarget().equals(name)) return;
      try {
         project = project.withTarget(name);
         target.select(entryTarget());
         machineChanged();
         Editor settings = editors.find(project.root().resolve(Project.SETTINGS));
         if(settings != null) settings.reload();
      } catch(IOException ex) {
         target.select(entryTarget());
         error("Could not save the project target. " + ex.getMessage());
      }
   }

   private void machineChanged() {
      output.reset();
      state.setText("READY");
      state.setForeground(MINT);
      status.setText(target.getToolTipText());
      update();
   }

   private void machineProperties() {
      try {
         Path root = project.root();
         var file = MachineFile.load(root, compiler.targetDirectory(), target.id());
         Editor tab = editors.find(file.destination());
         if(tab != null && tab.dirty()) {
            error("Save or close the edited " + file.destination().getFileName() + " before changing machine properties.");
            return;
         }
         var changed = MachineProperties.edit(this, file, root, compiler.targetDirectory(), path -> {
            Editor open = editors.find(path);
            return open != null && open.dirty();
         });
         if(!changed.isEmpty()) {
            machineChanged();
            refresh();
            for(Path path : changed) {
               Editor open = editors.find(path);
               if(open != null) open.reload();
            }
         }
      } catch(IOException | IllegalArgumentException | ClassCastException ex) { error(ex.getMessage()); }
   }

   private void choose() {
      JFileChooser picker = new JFileChooser(project == null ? null : project.root().toFile());
      picker.setFileSelectionMode(JFileChooser.FILES_AND_DIRECTORIES);
      if(picker.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) openProject(picker.getSelectedFile().toPath());
   }

   private void createProject() {
      var machines = compiler.targets(null);
      if(machines.isEmpty()) {
         error("No readable .tgt files found. Check the KickC kc/target directory.");
         return;
      }
      TargetSelector choice = new TargetSelector();
      choice.load(machines, machines.containsKey(Project.DEFAULT_TARGET) ? Project.DEFAULT_TARGET : machines.keySet().iterator().next());
      JFileChooser picker = new JFileChooser();
      picker.setDialogTitle("Create a new project folder");
      picker.setAccessory(choice.details());
      if(picker.showDialog(this, "Create") != JFileChooser.APPROVE_OPTION) return;
      Path folder = picker.getSelectedFile().toPath().toAbsolutePath().normalize();
      try {
         Project.create(folder, choice.id());
         openProject(folder);
      } catch(IOException ex) {
         error("Choose a new folder name. " + ex.getMessage());
      }
   }

   private void createItem(boolean folder) {
      if(!newFile.isEnabled()) return;
      Path parent = tree.selectedDirectory();
      String name = JOptionPane.showInputDialog(this, (folder ? "Folder" : "File") + " name in " + parent);
      if(name == null) return;
      try {
         Path path = Project.createItem(parent, name, folder);
         if(!folder) edit(path);
         scan(project.root(), folder ? null : path, false);
      } catch(IOException | InvalidPathException ex) { error(ex.getMessage()); }
   }

   void openProject(Path path) {
      if(!open.isEnabled()) return;
      Path absolute = path.toAbsolutePath().normalize();
      if(Files.isDirectory(absolute)) scan(absolute, null, true);
      else if(Files.isRegularFile(absolute)) scan(Project.rootForFile(absolute), absolute, true);
      else error("Cannot open " + absolute);
   }

   private void refresh() {
      if(project != null && scan == null && !output.busy()) scan(project.root(), null, false);
   }

   private void scan(Path root, Path requested, boolean opening) {
      scan = new SwingWorker<>() {
         private Map<String, KickCCompiler.Machine> machines;
         @Override protected Project doInBackground() throws IOException {
            machines = compiler.targets(root);
            return Project.scan(root);
         }
         @Override protected void done() {
            if(closed) return;
            try {
               Project next = get();
               if(opening && !editors.close(true)) return;
               Path selected = requested == null ? (Path)entry.getSelectedItem() : root.relativize(requested);
               if(opening) {
                  output.reset();
                  state.setText("READY");
                  state.setForeground(MINT);
                  if(requested == null) selected = null;
               }
               project = next;
               tree.showProject(next);
               entry.setModel(new DefaultComboBoxModel<>(next.entries().toArray(Path[]::new)));
               if(next.entries().contains(selected)) entry.setSelectedItem(selected);
               if(opening) {
                  if(requested != null) edit(requested);
                  else if(entry.getSelectedItem() instanceof Path file) edit(root.resolve(file));
               }
               target.load(machines, entryTarget());
               if(index != null) index.cancel(true);
               status.setText(root + "   ·   Indexing…");
               index = new ProjectIndex(project, compiler.includeDirectory(), files -> {
                  editors.indexed(files);
                  followEntryTarget();
                  status.setText(target.available() ? root + "   ·   " + files.size() + " files indexed" : target.getToolTipText());
               }, status::setText);
               index.execute();
            } catch(InterruptedException ex) {
               Thread.currentThread().interrupt();
            } catch(ExecutionException ex) { error(ex.getCause().getMessage()); }
            finally {
               scan = null;
               update();
            }
         }
      };
      update();
      scan.execute();
   }

   private void definition(Symbol symbol) {
      if(symbol != null && symbol.path() != null) navigate(symbol.path(), symbol.line(), 1);
   }

   private void edit(Path path) { navigate(path, 0, 0); }

   private void navigate(Path path, int line, int column) {
      try {
         docks.showView("Source");
         Editor editor = editors.open(path, literal ->
               compiler.resolveInclude(project.root(), (Path)entry.getSelectedItem(), path, literal), this::definition);
         editor.setEditable(path.startsWith(project.root()) && !path.equals(project.root().resolve(Project.SETTINGS)));
         if(line > 0) editor.jump(line, column);
         active(editor);
      } catch(IOException ex) { error(ex.getMessage()); }
   }

   private void find(Editor tab) {
      String query = JOptionPane.showInputDialog(this, "Find in " + tab.path().getFileName(), tab.getSelectedText());
      if(query == null || query.isEmpty()) return;
      String text = tab.getText();
      int at = text.indexOf(query, tab.getSelectionEnd());
      if(at < 0) at = text.indexOf(query);
      if(at < 0) status.setText("No matches for " + query);
      else tab.select(at, at + query.length());
   }

   private void save(boolean all) { editors.save(all); }
   private void closeTab() {
      editors.close(false);
      followEntryTarget();
   }
   private void cancel() { output.cancel(); }

   private void build(boolean launch) {
      if(!editors.save(true)) return;
      followEntryTarget();
      if(!(launch ? debug : build).isEnabled()) return;
      docks.showView("Build");
      state.setText("BUILDING");
      state.setForeground(GOLD);
      output.build(compiler, project.root(), (Path)entry.getSelectedItem(), target.id(),
            launch ? target.configuration() : null, project.overrideTarget());
      update();
   }

   private void finished(boolean success) {
      if(closed) return;
      state.setText(success ? "BUILT" : "STOPPED");
      state.setForeground(success ? MINT : RED);
      refresh();
      update();
   }

   void quit() {
      if(!editors.close(true)) return;
      closed = true;
      if(index != null) index.cancel(true);
      output.cancel();
      exit.run();
   }

   private void error(String message) {
      JOptionPane.showMessageDialog(this, message, KickCIQ.PRODUCT, JOptionPane.ERROR_MESSAGE);
   }
}
