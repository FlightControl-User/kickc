package kickc.runtime;

import kickc.runtime.diskdrive.iec.IecDrive;
import kickc.runtime.diskdrive.image.DiskImage;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.function.BooleanSupplier;

/** Swing events request changes. PalWindow applies them while the board is paused between frames. */
final class IecDriveMenu extends JMenu {
   interface Action { void run() throws IOException; }
   interface Mount { void insert(DiskImage image, Path path, boolean writable) throws IOException; }

   private final BooleanSupplier dirty, motor;
   private final Action flush;
   private final Mount mount;
   private final JMenuItem save = new JMenuItem("Save changes");
   private final JMenuItem eject = new JMenuItem("Eject");
   private final JMenuItem status = new JMenuItem();
   private final JLabel indicator = new JLabel("", SwingConstants.CENTER);
   private IecDrive drive;
   private DriveModels.Recovery recovery;
   private int halfTrack;
   private boolean motorOn, ledOn;
   private volatile Action pending;
   private boolean flushFailed, dirtyShown;

   IecDriveMenu(IecDrive drive, List<IecDrive> drives, IecDriveSound.Voice sound) {
      this(drive.deviceNumber(), drive.mountedImage(), drive::isDirty, drive::isMotorOn, drive::flush,
            (image, path, writable) -> IecDriveOptions.mount(drives, drive, image, path, writable), drive::eject);
      this.drive = drive;
      var saveAs = add("Save changes to new file…");
      saveAs.setEnabled(save.isEnabled());
      save.addPropertyChangeListener("enabled", e -> saveAs.setEnabled(save.isEnabled()));
      saveAs.addActionListener(event -> {
         var chooser = new JFileChooser();
         chooser.setDialogTitle("Save to a new file and keep it mounted");
         chooser.setSelectedFile(new java.io.File(recovery.suggestedName()));
         if(chooser.showSaveDialog(SwingUtilities.getWindowAncestor(this)) != JFileChooser.APPROVE_OPTION) return;
         Path target = chooser.getSelectedFile().toPath();
         pending = () -> {
            checkSaveTarget(target);
            drive.saveAs(target);
            flushFailed = false;
         };
      });
      addSeparator();
      var soundItem = new JCheckBoxMenuItem("Drive sound", sound != null && sound.enabled());
      soundItem.setEnabled(sound != null);
      if(sound != null) soundItem.addActionListener(event -> sound.setEnabled(soundItem.isSelected()));
      add(soundItem);
      add("Reset drive").addActionListener(event -> pending = drive::reset);
      status.setEnabled(false);
      add(status);
      refreshStatus();
   }

   IecDriveMenu(int number, DiskImage mounted, BooleanSupplier dirty, BooleanSupplier motor, Action flush, Mount mount, Runnable remove) {
      super("Drive " + number);
      if(mounted != null) recovery = DriveModels.recovery(mounted);
      this.dirty = dirty;
      this.motor = motor;
      this.flush = flush;
      this.mount = mount;
      add("Mount disk read-only…").addActionListener(event -> chooseDisk(false));
      add("Mount disk read/write…").addActionListener(event -> chooseDisk(true));
      dirtyShown = dirty.getAsBoolean();
      save.setEnabled(dirtyShown);
      save.addActionListener(event -> pending = this::saveChanges);
      add(save);
      eject.setEnabled(mounted != null);
      eject.addActionListener(event -> pending = () -> {
         saveChanges();
         remove.run();
         recovery = null;
         eject.setEnabled(false);
      });
      add(eject);
   }

   void checkSaveTarget(Path path) throws IOException {
      if(recovery == null) throw new IOException("No disk mounted.");
      if(!recovery.accepts().test(path))
         throw new IOException("Use a filename that preserves this disk's format, such as " + recovery.suggestedName());
   }

   private void chooseDisk(boolean writable) {
      var owner = SwingUtilities.getWindowAncestor(this);
      var chooser = new JFileChooser();
      chooser.setFileFilter(switch(drive.model()) {
         case "1581" -> new FileNameExtensionFilter("1581 disk image (*.d81)", "d81");
         case "1571" -> new FileNameExtensionFilter("1571 disk image (*.d64, *.g64, *.d71, *.img, *.mfm)",
               "d64", "g64", "d71", "img", "mfm");
         default -> new FileNameExtensionFilter("1541 disk image (*.d64, *.g64)", "d64", "g64");
      });
      if(writable) chooser.setAccessory(new JLabel("Changes will be saved to this disk image."));
      String action = writable ? "Mount read/write" : "Mount read-only";
      if(chooser.showDialog(owner, action) == JFileChooser.APPROVE_OPTION)
         requestMount(chooser.getSelectedFile().toPath(), writable);
   }

   void requestMount(Path path, boolean writable) {
      pending = () -> {
         // Reloading the same file must see all writes to the previous disk.
         saveChanges();
         DiskImage image = DriveModels.load(path);
         mount.insert(image, path, writable);
         recovery = DriveModels.recovery(image);
         eject.setEnabled(true);
      };
   }

   /** Each drive flushes on the same paused frame. Leave the window open if any save fails. */
   static void requestClose(List<IecDriveMenu> menus, Runnable close) {
      if(menus.isEmpty()) {
         close.run();
         return;
      }
      int[] remaining = {menus.size()};
      for(var menu : menus) {
         menu.pending = () -> {
            menu.saveChanges();
            if(--remaining[0] == 0) close.run();
         };
      }
   }

   private void saveChanges() throws IOException {
      if(!dirty.getAsBoolean()) return;
      // On failure leave the disk in place. Retry on an explicit request only.
      flushFailed = true;
      flush.run();
      flushFailed = false;
   }

   /** Called by the board between frames. Swing publishes requests through pending.
    * invokeAndWait publishes the new menu state back to the board. */
   boolean needsUpdate() {
      boolean modified = dirty.getAsBoolean();
      return pending != null || modified != dirtyShown || (modified && !flushFailed && !motor.getAsBoolean())
            || statusChanged();
   }

   private boolean statusChanged() {
      return drive != null && (halfTrack != drive.halfTrack() || motorOn != drive.isMotorOn() || ledOn != drive.isLedOn());
   }

   private void refreshStatus() {
      halfTrack = drive.halfTrack();
      motorOn = drive.isMotorOn();
      ledOn = drive.isLedOn();
      showStatus(drive.model(), halfTrack, motorOn, ledOn);
   }

   /** Keep a compact readout below the display even when the menus are closed. */
   JLabel indicator() { return indicator; }

   void showStatus(String model, int halfTrack, boolean motorOn, boolean ledOn) {
      String track = halfTrack / 2 + ((halfTrack & 1) == 0 ? ".0" : ".5");
      String text = model + "   Track " + track
            + "   Motor " + (motorOn ? "on" : "off") + "   LED " + (ledOn ? "on" : "off");
      status.setText(text);
      setToolTipText(text);
      indicator.setText(getText() + "   T" + track);
      indicator.setIcon(ledOn ? Lamp.LIT : Lamp.OFF);
      indicator.setToolTipText(text);
      indicator.getAccessibleContext().setAccessibleName(getText() + "   " + text);
   }

   private enum Lamp implements Icon {
      LIT(new Color(0xff4029)), OFF(new Color(0x653c39));
      private final Color color;

      Lamp(Color color) { this.color = color; }
      @Override public int getIconWidth() { return 12; }
      @Override public int getIconHeight() { return 12; }

      @Override public void paintIcon(Component owner, Graphics graphics, int x, int y) {
         var g = (Graphics2D)graphics.create();
         try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(Color.DARK_GRAY);
            g.fillOval(x, y, 12, 12);
            g.setColor(color);
            g.fillOval(x + 1, y + 1, 10, 10);
            if(this == LIT) {
               g.setColor(new Color(0xffcf9a));
               g.fillOval(x + 3, y + 2, 4, 4);
            }
         } finally {
            g.dispose();
         }
      }
   }

   void applyPending() throws IOException {
      Action request = pending;
      pending = null;
      try {
         if(request != null) request.run();
         else if(!flushFailed && dirty.getAsBoolean() && !motor.getAsBoolean()) saveChanges();
      } finally {
         dirtyShown = dirty.getAsBoolean();
         save.setEnabled(dirtyShown);
         if(statusChanged()) refreshStatus();
      }
   }
}
