package kickc.debugger;

import kickc.ide.ui.Docking;
import kickc.ide.ui.ToolRow;
import kickc.ide.ui.Ui;
import kickc.runtime.RuntimeCpu;
import kickc.runtime.RuntimeCpuMenu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.prefs.Preferences;
import java.util.stream.Collectors;

import static kickc.debugger.DebugSession.Mode.*;
import static kickc.ide.ui.Ui.*;

/** Swing controller. Only the single worker communicates with the attached debugger backend. */
final class Workbench extends JPanel implements AutoCloseable {
   private final List<RuntimeProfile> profiles;
   private final JComboBox<RuntimeProfile> selector = new JComboBox<>();
   private final Map<RuntimeProfile, JRadioButtonMenuItem> runtimeItems = new LinkedHashMap<>();
   private RuntimeCpu rtCpu = RuntimeCpu.preferred();
   private final RuntimeCpuMenu cpuMenu = new RuntimeCpuMenu("RT CPU", () -> rtCpu, cpu -> select(RuntimeProfile.RT, cpu));
   private final JMenu windows = new JMenu("Window");
   private RuntimeProfile active;
   private Properties pendingLayout;
   private final ExecutorService worker = Executors.newSingleThreadExecutor();
   private final Queue<Consumer<DebugBackend>> keyboard = new ConcurrentLinkedQueue<>();
   private record Frame(BufferedImage image, DebugBackend.Devices devices) {}
   private final AtomicReference<Frame> frames = new AtomicReference<>();
   private long nextInspection;
   private final Docking docks = new Docking(KickCIQ.PRODUCT);
   private final Inspection inspection = new Inspection(docks, this::navigate, this::toggle);
   private final CodeView source = new CodeView(false, this::toggle, inspection::tooltip, inspection::addWatch, () -> activate(false));
   private final CodeView assembly = new CodeView(true, this::toggle, inspection::tooltip, inspection::addWatch, () -> activate(true));
   private final ConditionPanel rules = new ConditionPanel(this::notice);
   private final ProjectPanel project = new ProjectPanel(path -> open(path, null), this::openProject);
   private final HistoryPanel history = new HistoryPanel(this::preview, id -> command(() -> backend().rewind(id), false));
   private final Set<Integer> stops = new TreeSet<>();
   private final JLabel status = label("Open a PRG to begin   ·   Ctrl+O", DIM);
   private final JLabel position = label("", BLUE);
   private final JLabel file = label("No program", DIM);
   private final JLabel indicator = label("IDLE", DIM);
   private final JLabel stepping = label("", MINT);
   private final JMenuBar menu = new JMenuBar();
   private final Map<String, Action> actions = new LinkedHashMap<>();
   private final KeyEventDispatcher debugKeys = this::dispatchDebugKey;
   private volatile boolean pause;
   private boolean asmActive, busy, running, closed, keepSettings, closingProject;
   // Owned by the serial worker, including when opening a project while another is attached.
   private DebugBackend attached;
   private Loaded loaded;
   private DebugBackend.Stop state;
   private List<DebugBackend.Trace> traces = List.of();
   private record Loaded(Path path, Integer entry, DebugMap map, Variables variables, IntFunction<String> entryNames,
                         RuntimeProfile runtime) {}
   private record Result(Loaded program, DebugBackend.Stop snapshot, List<DebugBackend.Trace> traces,
                         DebugBackend.Devices devices) {}

   Workbench(DebugBackend.Factory factory, Preferences preferences, Runnable quit) {
      this(KickCIQ.profiles(factory, preferences), quit);
   }

   Workbench(List<RuntimeProfile> profiles, Runnable quit) {
      super(new BorderLayout());
      this.profiles = profiles;
      docks.addView("C source", Docking.Slot.SOURCE, source);
      docks.addView("Assembly", Docking.Slot.ASM, assembly);
      docks.addView("History", Docking.Slot.INSPECT, history);
      docks.addView("Conditions", Docking.Slot.INSPECT, rules);
      docks.addView("Project", Docking.Slot.STACK, project);
      source.load(DebugMap.empty());
      assembly.load(DebugMap.empty());
      createMenus(quit);
      profiles.stream().filter(p -> p.subgroup() == null).forEach(selector::addItem);
      selector.setMaximumRowCount(Math.min(selector.getItemCount(), 24));
      selector.setName("Runtime");
      selector.setToolTipText("Switching runtime reloads the current program");
      selector.getAccessibleContext().setAccessibleName("Runtime");
      install(profiles.get(0));
      selector.addActionListener(e -> select((RuntimeProfile)selector.getSelectedItem(), rtCpu));
      add(toolbar(), BorderLayout.NORTH);
      add(docks);
      JPanel footer = new JPanel(new BorderLayout(16, 0));
      footer.setBorder(new EmptyBorder(6, 12, 6, 12));
      onChange(footer, () -> {
         indicator.setFont(FONT.deriveFont(Font.BOLD, FONT.getSize2D() - 1));
         position.setFont(MONO.deriveFont(MONO.getSize2D() - 2));
         stepping.setFont(FONT.deriveFont(Font.BOLD));
      });
      JPanel mode = new JPanel(new BorderLayout(16, 0));
      mode.add(indicator, BorderLayout.WEST);
      stepping.setToolTipText("Focus C source or Assembly to change how F10, F11 and Shift+F10 step");
      mode.add(stepping);
      footer.add(mode, BorderLayout.WEST);
      footer.add(status);
      footer.add(position, BorderLayout.EAST);
      add(footer, BorderLayout.SOUTH);
      updateActions();
   }

   JMenuBar menu() { return menu; }

   @Override public void addNotify() {
      super.addNotify();
      KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(debugKeys);
   }

   @Override public void removeNotify() {
      KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(debugKeys);
      super.removeNotify();
   }

   // Swing handles F10 (menu focus), Shift+F10 (popup) and F6 (split pane focus)
   // before menu accelerators. Give the same debugger actions priority in our own views.
   private boolean dispatchDebugKey(KeyEvent event) {
      if(event.getID() != KeyEvent.KEY_PRESSED || event.isConsumed() || closed
            || event.getKeyCode() < KeyEvent.VK_F5 || event.getKeyCode() > KeyEvent.VK_F11) return false;
      Window window = SwingUtilities.getWindowAncestor(event.getComponent());
      if(window == null || (window != SwingUtilities.getWindowAncestor(this) && !docks.isDetachedWindow(window)))
         return false;
      KeyStroke stroke = KeyStroke.getKeyStrokeForEvent(event);
      for(Action action : actions.values()) {
         if(stroke.equals(action.getValue(Action.ACCELERATOR_KEY))) {
            event.consume();
            if(action.isEnabled()) {
               MenuSelectionManager.defaultManager().clearSelectedPath();
               SwingUtilities.notifyAction(action, stroke, event, this, event.getModifiersEx());
            }
            return true;
         }
      }
      return false;
   }

   DebugBackend.Stop state() { return state; }
   boolean busy() { return busy; }
   private DebugBackend backend() { return attached; }
   /** Keep at most one frame on the event queue. Publish video at the machine's cadence,
    * but limit register tables, memory views and other live inspectors to 10 Hz. */
   private void publishFrame(BufferedImage image) {
      if(frames.get() != null) return;
      long now = System.nanoTime();
      boolean inspect = now - nextInspection >= 0;
      if(inspect) nextInspection = now + 100_000_000L;
      frames.set(new Frame(image, backend().devices(image, inspect)));
      SwingUtilities.invokeLater(() -> {
         Frame frame = frames.getAndSet(null);
         if(frame == null || closed) return;
         inspection.frame(frame.image);
         if(frame.devices != null) updateDevices(frame.devices);
      });
   }

   private void updateDevices(DebugBackend.Devices devices) {
      String display = active.displayTransition(devices);
      active.update(devices);
      if(display != null) docks.showView(display);
   }

   String runtime() { return active.id; }
   boolean bootsFirmware() { return active.bootsFirmware(); }

   void selectRuntime(String id) {
      selectRuntime(id, rtCpu);
   }

   void selectRuntime(String id, RuntimeCpu cpu) {
      for(var profile : profiles) {
         if(profile.id.equals(id)) {
            select(profile, cpu);
            return;
         }
      }
      throw new IllegalArgumentException("Unknown runtime " + id);
   }

   private void select(RuntimeProfile profile, RuntimeCpu cpu) {
      if(busy || profile == active && (profile != RuntimeProfile.RT || cpu == rtCpu)) return;
      // Do not feed a 6502 PRG to the other processor, or vice versa.
      if(loaded != null && (active.nativePrograms() != profile.nativePrograms()
            || active.nativePrograms() && !active.nativeExtensions().equals(profile.nativeExtensions())
            || loaded.path == null && !profile.bootsFirmware())) {
         if(profile.bootsFirmware()) {
            open(null, null, profile, cpu);
            return;
         }
         clearProgram();
      }
      if(loaded == null) {
         if(profile == RuntimeProfile.RT) rtCpu = cpu;
         install(profile);
         updateActions();
         if(profile.bootsFirmware()) status.setText("Choose File → Boot firmware or open a program");
         else status.setText("Open a PRG or project folder to begin");
      } else open(loaded.path, loaded.entry, profile, cpu);
   }

   private void install(RuntimeProfile profile) {
      if(active != profile) {
         if(active != null) {
            active.update(null);
            for(var view : active.views()) docks.removeView(view.name());
         }
         active = profile;
         inspection.keyboard(profile, profile.keyboard(keyboard::add));
         // Detaching the old controller can enqueue release events for its former target.
         keyboard.clear();
         docks.displayName("RT display", profile.displayName());
         for(var view : profile.views()) docks.addView(view.name(), view.slot(), view.content());
         docks.populate(windows);
      }
      // An advanced configuration selected from a submenu can be outside the preset list.
      selector.getModel().setSelectedItem(active);
      runtimeItems.get(active).setSelected(true);
      cpuMenu.setEnabled(!busy && active == RuntimeProfile.RT);
      if(active == RuntimeProfile.RT) cpuMenu.refresh();
   }

   private void createMenus(Runnable quit) {
      JMenu files = section("File");
      add(files, "Open PRG…", "ctrl O", this::choose);
      add(files, "Boot firmware", null, () -> open(null, null));
      add(files, "Open project folder…", "ctrl K", this::chooseProject);
      add(files, "Reload", "ctrl R", () -> open(loaded.path, loaded.entry));
      add(files, "Close project", "ctrl shift W", this::closeProject);
      files.addSeparator();
      add(files, "Save settings…", "ctrl shift S", () -> settingsDialog(true));
      add(files, "Load settings…", "ctrl shift O", () -> settingsDialog(false));
      files.addSeparator();
      add(files, "Exit", null, quit);
      JMenu runtime = section("Runtime");
      ButtonGroup choices = new ButtonGroup();
      Map<String, JMenu> families = new LinkedHashMap<>();
      Map<JMenu, Map<String, JMenu>> subgroups = new LinkedHashMap<>();
      for(var profile : profiles) {
         var item = new JRadioButtonMenuItem(profile.title);
         choices.add(item);
         JMenu group = profile.family() == null ? runtime : families.computeIfAbsent(profile.family(), name -> {
            JMenu submenu = new JMenu(name);
            runtime.add(submenu);
            return submenu;
         });
         if(profile.subgroup() == null) group.add(item);
         else subgroups.computeIfAbsent(group, parent -> new LinkedHashMap<>())
               .computeIfAbsent(profile.subgroup(), name -> {
                  JMenu submenu = new JMenu(name);
                  group.add(submenu);
                  return submenu;
               }).add(item);
         runtimeItems.put(profile, item);
         item.addActionListener(e -> select(profile, rtCpu));
      }
      if(profiles.contains(RuntimeProfile.RT)) runtime.add(cpuMenu);
      inspection.addInputMenus(runtime);
      for(var profile : profiles) {
         if(profile.family() == null) profile.configure(runtime);
         else {
            JMenu group = families.remove(profile.family());
            if(group != null) profile.configure(group);
         }
      }
      JMenu debug = section("Debug");
      add(debug, "Continue", "F5", () -> run(CONTINUE, false));
      add(debug, "Pause", "F6", () -> pause = true);
      add(debug, "Stop debugging", "shift F5", () -> unload(false));
      add(debug, "Restart", "ctrl shift F5", () -> command(() -> backend().restart(), false));
      debug.addSeparator();
      add(debug, "Step over", "F10", () -> run(asmActive ? INSTRUCTION_OVER : OVER, false));
      add(debug, "Step into", "F11", () -> run(asmActive ? INSTRUCTION : INTO, false));
      add(debug, "Step out", "shift F11", () -> run(asmActive ? INSTRUCTION_OUT : OUT, false));
      add(debug, "Instruction", "F7", () -> run(INSTRUCTION, false));
      add(debug, "Run to cursor", "ctrl F10", () -> run(CONTINUE, true));
      debug.addSeparator();
      add(debug, "Step back", "shift F10", () -> back(asmActive));
      add(debug, "Back one instruction", "shift F7", () -> back(true));
      add(debug, "Add watch", "ctrl W", inspection::focusWatch);
      JMenu breaks = section("Breakpoints");
      add(breaks, "Toggle breakpoint", "F9", () -> toggle(selected()));
      add(breaks, "Break conditions", "ctrl B", () -> docks.showView("Conditions"));
      add(breaks, "Clear breakpoints", "ctrl shift F9", () -> {
         stops.clear();
         rules.clear();
         showStops();
      });
      JMenu view = section("View");
      add(view, "Show current instruction", "ctrl J", () -> navigate(state.pc()));
      add(view, "Execution history", "ctrl H", () -> docks.showView("History"));
      add(view, "Memory map", "ctrl M", () -> docks.showView("Memory map"));
      view.addSeparator();
      Ui.addAppearanceItems(view, this);
      menu.add(windows);
      add(section("Help"), "Using " + KickCIQ.PRODUCT, "F1", () -> JOptionPane.showMessageDialog(this,
            (active.nativePrograms()
            ? "File → Boot firmware pauses at reset. F5 runs the firmware.\n"
            + "File → Open native program loads " + String.join(", ", active.nativeExtensions()) + ".\n"
            + "Click a gutter to break. Watch registers with %PC, %A or %SP.\n"
            + "Machine-specific inspectors are available from Window.\n\n"
            : "Choose a machine in Runtime. Build with kickc -g -target " + active.compilerTarget() + " for the current machine.\n"
            + "Machine-specific inspectors are available from Window.\n"
            + "Keep the .asm, .dbg, .vs and C sources available.\n\n"
            + "Click a gutter to break. Double-click a C identifier to watch it.\n"
            + "Locals and Parameters follow the current procedure. Added watches stay pinned.\n"
            + "Open and Restart pause at the first mapped statement in main when available.\n")
            + "Focus C source for line steps or Assembly for instructions. F10 steps over, F11 steps into.\n"
            + "Use F5 to run, F6 to pause and F7 for one instruction in either view.\n"
            + "Shift+F10 steps back. Select History to inspect and restore recorded states.\n\n"
            + "Drag a tab to another pane or double-click to detach. Right-click for more options.\n"
            + "Reopen views from Window. Save the layout and watches from File.",
            KickCIQ.PRODUCT + "   ·   " + active.title, JOptionPane.PLAIN_MESSAGE));
   }

   private JMenu section(String name) {
      JMenu item = new JMenu(name);
      menu.add(item);
      return item;
   }

   private void add(JMenu menu, String name, String key, Runnable task) {
      Action item = Ui.action(name, key, task);
      actions.put(name, item);
      menu.add(item);
   }

   private JPanel toolbar() {
      JPanel controls = new ToolRow(4, 6);
      JLabel brand = label(KickCIQ.PRODUCT, TEXT);
      brand.setIcon(new ImageIcon(mark().getScaledInstance(26, 26, Image.SCALE_SMOOTH)));
      onChange(brand, () -> brand.setFont(FONT.deriveFont(Font.BOLD, FONT.getSize2D() + 6)));
      brand.setBorder(new EmptyBorder(0, 7, 0, 10));
      controls.add(brand);
      controls.add(selector);
      control(controls, "Open PRG…", icon(BLUE, g -> {
         g.drawPolyline(new int[]{2, 2, 7, 9, 15, 15}, new int[]{14, 3, 3, 5, 5, 8}, 6);
         g.drawPolygon(new int[]{2, 4, 17, 15}, new int[]{15, 8, 8, 15}, 4);
      }), "Open");
      control(controls, "Continue", icon(BG, g -> g.fillPolygon(new int[]{5, 15, 5}, new int[]{2, 9, 16}, 3)), "Run")
            .putClientProperty("primary", true);
      control(controls, "Pause", icon(GOLD, g -> { g.fillRect(4, 3, 3, 12); g.fillRect(11, 3, 3, 12); }), "");
      control(controls, "Restart", icon(BLUE, g -> {
         g.drawArc(3, 3, 12, 12, 25, -290);
         g.drawPolyline(new int[]{2, 3, 7}, new int[]{3, 8, 7}, 3);
      }), "");
      control(controls, "Step back", icon(PURPLE, g -> {
         g.drawLine(3, 3, 3, 15);
         g.drawPolygon(new int[]{15, 6, 15}, new int[]{3, 9, 15}, 3);
      }), "Back");
      control(controls, "Step over", icon(BLUE, g -> {
         g.drawArc(2, 3, 14, 14, 15, 160);
         g.drawPolyline(new int[]{11, 16, 16}, new int[]{8, 10, 5}, 3);
         g.fillOval(7, 12, 4, 4);
      }), "Over");
      control(controls, "Step into", arrow(false), "Into");
      control(controls, "Step out", arrow(true), "Out");
      control(controls, "Instruction", icon(BLUE, g -> {
         g.drawLine(2, 9, 12, 9);
         g.drawPolyline(new int[]{8, 12, 8}, new int[]{5, 9, 13}, 3);
         g.drawLine(16, 3, 16, 15);
      }), "Instruction");
      control(controls, "Toggle breakpoint", icon(RED, g -> g.fillOval(3, 3, 12, 12)), "");
      file.setBorder(new EmptyBorder(0, 4, 0, 14));
      controls.add(file);
      return controls;
   }

   private Icon arrow(boolean up) {
      return icon(BLUE, g -> {
         if(up) g.rotate(Math.PI, 9, 9);
         g.drawLine(9, 2, 9, 10);
         g.drawPolyline(new int[]{5, 9, 13}, new int[]{6, 10, 6}, 3);
         g.fillOval(7, 13, 4, 4);
      });
   }

   private JButton control(JPanel parent, String name, Icon icon, String title) {
      JButton button = button(actions.get(name));
      button.setText(title);
      button.setIcon(icon);
      button.setName(name);
      parent.add(button);
      return button;
   }

   private void updateActions() {
      selector.setEnabled(!busy);
      runtimeItems.values().forEach(item -> item.setEnabled(!busy));
      cpuMenu.setEnabled(!busy && active == RuntimeProfile.RT);
      boolean ready = !busy && state != null;
      boolean canRun = ready && !state.halted();
      for(String name : List.of("Continue", "Step over", "Step into", "Instruction", "Run to cursor"))
         actions.get(name).setEnabled(canRun);
      actions.get("Step out").setEnabled(canRun && !state.callStack().isEmpty());
      actions.get("Pause").setEnabled(running);
      actions.get("Boot firmware").setEnabled(!busy && bootsFirmware());
      actions.get("Open PRG…").putValue(Action.NAME, active.nativePrograms() ? "Open native program…" : "Open PRG…");
      project.setBusy(busy);
      actions.get("Close project").setEnabled((!busy || running) && (loaded != null || project.root() != null));
      actions.get("Stop debugging").setEnabled((!busy || running) && loaded != null);
      for(String name : List.of("Open PRG…", "Open project folder…", "Save settings…", "Load settings…", "Clear breakpoints"))
         actions.get(name).setEnabled(!busy);
      for(String name : List.of("Restart", "Reload", "Show current instruction", "Toggle breakpoint"))
         actions.get(name).setEnabled(ready);
      for(String name : List.of("Step back", "Back one instruction"))
         actions.get(name).setEnabled(ready && !traces.isEmpty());
      indicator.setText(busy ? running ? "RUNNING" : "BUSY" : state == null ? "IDLE" : state.halted() ? "STOPPED" : "PAUSED");
      indicator.setForeground(busy ? MINT : GOLD);
   }

   private void choose() {
      JFileChooser chooser = active.nativePrograms() ? chooser() : chooser("KickC program", "prg");
      if(active.nativePrograms()) chooser.setFileFilter(new FileNameExtensionFilter(
            "Native program (*." + String.join(", *.", active.nativeExtensions()) + ")",
            active.nativeExtensions().toArray(String[]::new)));
      if(chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
      Path path = chooser.getSelectedFile().toPath();
      Integer entry = null;
      if(active.nativePrograms() && path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".bin")) {
         String address = JOptionPane.showInputDialog(this, "Binary load and entry address in hex", "1000");
         if(address == null) return;
         try {
            entry = Inspection.parseAddress(address);
         } catch(IllegalArgumentException ex) {
            notice(ex.getMessage());
            return;
         }
      }
      open(path, entry);
   }

   private JFileChooser chooser(String type, String suffix) {
      JFileChooser chooser = chooser();
      chooser.setFileFilter(new FileNameExtensionFilter(type + " (*." + suffix + ")", suffix));
      return chooser;
   }

   private JFileChooser chooser() {
      if(project.root() != null) return new JFileChooser(project.root().toFile());
      return new JFileChooser(loaded == null || loaded.path == null ? null : loaded.path.toFile().getParentFile());
   }

   private void chooseProject() {
      JFileChooser chooser = chooser();
      chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
      chooser.setDialogTitle("Open project folder");
      if(chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION)
         openProject(chooser.getSelectedFile().toPath());
   }

   void openProject(Path folder) {
      if(busy) return;
      start(false);
      status.setText("Looking for programs in " + folder);
      worker.execute(() -> {
         try {
            ProjectFolder found = ProjectFolder.scan(folder);
            SwingUtilities.invokeLater(() -> {
               if(closed) return;
               stop();
               if(!found.root().equals(project.root()) && loaded != null) clearProgram();
               project.showProject(found, loaded == null ? null : loaded.path);
               docks.showView("Project");
               updateActions();
               if(loaded == null && found.programs().size() == 1) open(found.programs().get(0), null);
               else notice(found.programs().isEmpty() ? "No PRGs found. Build with -g and choose Rescan."
                     : "Select a PRG in Project and press Enter to debug it.");
            });
         } catch(IOException | RuntimeException e) { SwingUtilities.invokeLater(() -> failed(e)); }
      });
   }

   private void closeProject() { unload(true); }

   private void unload(boolean includeFolder) {
      if(busy && !running) return;
      if(includeFolder) project.showProject(null, null);
      if(running) {
         closingProject = true;
         pause = true;
      } else clearProgram();
   }

   private void detach() {
      if(attached != null) {
         attached.close();
         attached = null;
      }
   }

   private void clearProgram() {
      closingProject = false;
      worker.execute(this::detach);
      loaded = null;
      state = null;
      traces = List.of();
      stops.clear();
      rules.clear();
      keepSettings = asmActive = false;
      stepping.setText("");
      inspection.clear();
      active.update(null);
      source.load(DebugMap.empty());
      assembly.load(DebugMap.empty());
      history.refresh(traces, DebugMap.empty());
      file.setText("No program");
      file.setToolTipText(null);
      position.setText("");
      status.setText(bootsFirmware() ? "Choose File → Boot firmware or open a program" :
            "Open a PRG or project folder to begin");
      status.setToolTipText(null);
      updateActions();
   }

   void open(Path path, Integer entry) {
      open(path, entry, active, rtCpu);
   }

   private void open(Path path, Integer entry, RuntimeProfile profile, RuntimeCpu cpu) {
      if(busy) return;
      Path absolute = path == null ? null : path.toAbsolutePath().normalize();
      start(false);
      status.setText(absolute == null ? "Booting " + profile.title : "Opening " + absolute.getFileName() + " on " + profile.title);
      worker.execute(() -> {
         DebugBackend next = null;
         try {
            boolean firmware = absolute == null || profile.nativePrograms();
            DebugMap map = firmware ? DebugMap.empty() : DebugMap.load(absolute);
            Variables variables = firmware ? Variables.empty() : Variables.load(absolute, map);
            next = profile == RuntimeProfile.RT
                  ? new RtBackend(absolute, entry, map, variables, cpu == null ? RuntimeCpu.defaultCpu() : cpu)
                  : profile.factory.open(absolute, entry, map, variables);
            var initial = next.initial();
            Result result = new Result(new Loaded(absolute, entry, map, variables, next.entryNames(), profile),
                  initial, next.history(), next.devices(initial.display(), true));
            detach();
            attached = next;
            SwingUtilities.invokeLater(() -> finish(result));
         } catch(Exception e) {
            if(next != null) next.close();
            SwingUtilities.invokeLater(() -> failed(e));
         }
      });
   }

   private void activate(boolean instructions) {
      if(loaded == null) return;
      asmActive = instructions || !loaded.map.hasSource();
      stepping.setText(asmActive ? "ASM · instruction" : "C · line");
      stepping.setForeground(asmActive ? PURPLE : MINT);
   }

   private void back(boolean instruction) {
      command(() -> backend().back(instruction), false);
   }

   private void run(DebugSession.Mode mode, boolean cursor) {
      Set<Integer> points = new HashSet<>(stops);
      if(cursor) {
         List<Integer> selected = selected();
         if(selected.isEmpty()) { notice("Select an executable line first."); return; }
         points.addAll(selected);
      }
      var conditions = rules.conditions();
      command(() -> backend().execute(mode, Set.copyOf(points), conditions, this::pollInput, this::publishFrame), true);
   }

   private boolean pollInput() {
      if(pause) return true;
      Consumer<DebugBackend> key;
      while((key = keyboard.poll()) != null) key.accept(backend());
      return false;
   }

   private void command(Callable<DebugBackend.Stop> task, boolean run) {
      if(busy || state == null) return;
      start(run);
      worker.execute(() -> {
         try {
            var snapshot = task.call();
            var result = new Result(loaded, snapshot, backend().history(), backend().devices(snapshot.display(), true));
            SwingUtilities.invokeLater(() -> finish(result));
         } catch(Exception e) { SwingUtilities.invokeLater(() -> failed(e)); }
      });
   }

   private void start(boolean run) {
      busy = true;
      pause = false;
      running = run;
      if(!run) keyboard.clear();
      if(run) {
         nextInspection = System.nanoTime();
         status.setText("F6 to pause   ·   Source and watches show the last stop");
      }
      updateActions();
   }

   private void stop() {
      frames.set(null);
      running = busy = false;
   }

   private void failed(Exception e) {
      stop();
      if(closed) return;
      pendingLayout = null;
      install(active);
      if(closingProject) { clearProgram(); return; }
      notice(e.getMessage() == null ? e.toString() : e.getMessage());
      updateActions();
   }

   private void finish(Result result) {
      stop();
      if(closed) return;
      if(closingProject) { clearProgram(); return; }
      boolean opening = loaded != result.program;
      if(opening) {
         if(result.program.runtime == RuntimeProfile.RT) rtCpu = result.snapshot.cpu();
         install(result.program.runtime);
         if(pendingLayout != null) {
            docks.restore(pendingLayout);
            pendingLayout = null;
         }
         boolean same = keepSettings || loaded != null && Objects.equals(result.program.path, loaded.path);
         keepSettings = false;
         if(!same) {
            stops.clear();
            rules.clear();
         }
         loaded = result.program;
         if(project.root() != null && (loaded.path == null || !loaded.path.startsWith(project.root()))) project.showProject(null, null);
         source.load(loaded.map);
         assembly.entryNames(loaded.entryNames);
         assembly.load(loaded.map);
         inspection.load(loaded.variables, loaded.map, same);
         file.setText(loaded.path == null ? "Firmware" : loaded.path.getFileName().toString());
         file.setToolTipText(loaded.path == null ? active.title : loaded.path.toString());
      }
      state = result.snapshot;
      traces = result.traces;
      inspection.refresh(state);
      updateDevices(result.devices);
      history.refresh(traces, loaded.map);
      showStops();
      source.refresh(state, stops);
      assembly.refresh(state, stops);
      var loc = loaded.map.source(state.pc());
      if(opening) (loc == null ? assembly : source).focusCode();
      position.setText((loc == null ? "" : loc.file().getFileName() + ":" + loc.line() + "     ")
            + "PC " + Disassembler.hex(state.pc()) + "     " + String.format("%,d cycles", state.cycles()));
      notice(state.reason());
      updateActions();
   }

   private void preview(long id) {
      if(state == null || busy) return;
      var selection = inspection.watchSelection();
      var at = state;
      var variables = loaded.variables;
      worker.execute(() -> {
         DebugState prior = backend().inspectHistory(id);
         if(prior == null) return;
         String text = selection.rows(variables, prior).keySet().stream()
               .map(name -> name + " = " + variables.inspect(name, prior).value())
               .collect(Collectors.joining("     "));
         SwingUtilities.invokeLater(() -> {
            if(state == at) history.preview(id, text.isEmpty() ? "Add watches to compare values here" : text);
         });
      });
   }

   private List<Integer> selected() { return (asmActive ? assembly : source).selectedAddresses(); }

   private void navigate(int pc) {
      source.reveal(pc);
      assembly.reveal(pc);
   }

   void toggle(List<Integer> addresses) {
      if(busy) { notice("Pause before changing breakpoints."); return; }
      if(addresses.isEmpty()) { notice("No executable instruction on this line."); return; }
      if(stops.containsAll(addresses)) stops.removeAll(addresses);
      else stops.addAll(addresses);
      showStops();
   }

   private void showStops() {
      source.breakpoints(stops);
      assembly.breakpoints(stops);
      inspection.breakpoints(stops);
   }

   private void notice(String text) {
      status.setText(text);
      status.setToolTipText(text);
      inspection.log(text);
   }

   private void settingsDialog(boolean save) {
      var chooser = chooser(KickCIQ.PRODUCT + " settings", "kiq");
      int choice = save ? chooser.showSaveDialog(this) : chooser.showOpenDialog(this);
      if(choice != JFileChooser.APPROVE_OPTION) return;
      Path path = chooser.getSelectedFile().toPath();
      try {
         if(save) {
            if(!path.toString().endsWith(".kiq")) path = path.resolveSibling(path.getFileName() + ".kiq");
            if(Files.exists(path) && JOptionPane.showConfirmDialog(this, "Replace " + path.getFileName() + "?",
                  "Save settings", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
            save(path);
         } else restore(path);
         notice((save ? "Saved " : "Loaded ") + path);
      } catch(IOException | IllegalArgumentException e) { notice(e.getMessage()); }
   }

   void save(Path path) throws IOException {
      var watches = inspection.watchSelection();
      Properties settings = Settings.capture(SwingUtilities.getWindowAncestor(this), docks, Ui.isLight(),
            watches.pinned(), stops, rules.conditions());
      settings.setProperty("runtime", active.id);
      if(active == RuntimeProfile.RT && rtCpu != null) settings.setProperty("rt.cpu", rtCpu.id());
      settings.setProperty("watch.locals", Boolean.toString(watches.locals()));
      settings.setProperty("watch.parameters", Boolean.toString(watches.parameters()));
      Settings.save(path, settings);
   }

   void restore(Path path) throws IOException {
      Settings settings = Settings.load(path);
      Ui.light(settings.light());
      Ui.restoreBounds(SwingUtilities.getWindowAncestor(this), settings.properties().getProperty("bounds"));
      String runtime = settings.properties().getProperty("runtime", active.id);
      RuntimeCpu cpu = rtCpu;
      String cpuName = settings.properties().getProperty("rt.cpu");
      if(runtime.equals("rt") && profiles.contains(RuntimeProfile.RT) && cpuName != null)
         cpu = RuntimeCpu.parse(cpuName);
      selectRuntime(runtime, cpu);
      if(busy) pendingLayout = settings.properties();
      else docks.restore(settings.properties());
      inspection.setWatches(settings.watches(),
            Boolean.parseBoolean(settings.properties().getProperty("watch.locals", "true")),
            Boolean.parseBoolean(settings.properties().getProperty("watch.parameters", "true")));
      rules.setConditions(settings.conditions());
      stops.clear();
      stops.addAll(settings.stops());
      keepSettings = loaded == null;
      showStops();
   }

   @Override public void close() {
      closed = true;
      pause = true;
      frames.set(null);
      inspection.detachKeyboard();
      keyboard.clear();
      worker.execute(this::detach);
      worker.shutdown();
   }
}
