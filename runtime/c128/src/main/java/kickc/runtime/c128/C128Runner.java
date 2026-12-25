package kickc.runtime.c128;

import kickc.ic.C128Vdc;
import kickc.runtime.IecDriveOptions;
import kickc.runtime.PalRunner;
import kickc.runtime.PalWindow;
import kickc.runtime.c64.C64Roms;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import javax.swing.ButtonGroup;
import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JPanel;
import javax.swing.JRadioButtonMenuItem;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Command(name = "java -jar KickC-Runtime-C128.jar", mixinStandardHelpOptions = true, version = "KickC-Runtime-C128",
      description = "Boot a PAL Commodore 128. With no frame limit, open the live display.")
public final class C128Runner extends PalRunner<InProcessC128Runtime> {
   @CommandLine.Mixin
   private final IecDriveOptions drive = new IecDriveOptions();

   @Option(names = "--columns", defaultValue = "40", paramLabel = "40|80",
         description = "Set the 40/80 DISPLAY key and select VIC-IIe (40, default) or VDC (80) output.")
   private volatile int columns;
   private boolean compatibilityDisplay;

   @Option(names = "--c64", description = "Hold the Commodore key on power-up and use C64 BASIC 2.0.")
   private boolean c64;

   @Option(names = "--c64-rom-dir", paramLabel = "DIR", description = "Use the RT-C64 ROM set here for C64 mode and GO64.")
   private Path c64Directory;

   @Option(names = "--z80", description = "Power on at the Z80 BIOS reset entry.")
   private boolean z80;

   @Option(names = "--cpm", paramLabel = "SYSTEM.D64", description = "Boot a C128 CP/M Plus system disk in drive A.")
   private Path system;

   @Option(names = "--cpm-native", paramLabel = "IMAGE",
         description = "Boot CP/M via the actual IEC device 8 and DOS ROM. Use --writable for disk updates.")
   private Path nativeSystem;

   @Option(names = "--create-cpm-mfm", paramLabel = "SYSTEM.D64",
         description = "Convert this CP/M system D64 to a new Kaypro IV --cpm-native .img or .mfm disk and boot it.")
   private Path createCpmMfm;

   @Option(names = "--create-cpm-d81", paramLabel = "SYSTEM.D64",
         description = "Create a bootable 1581 --cpm-native .d81 image from this C128 CP/M Plus system disk.")
   private Path createCpmD81;

   @Option(names = "--com", paramLabel = "PROGRAM.COM", description = "Run a transient program under --cpm or --cpm-native at $0100.")
   private Path com;

   @Option(names = "--install", paramLabel = "PROGRAM.COM", description = "Add a COM file to the in-memory CP/M disk.")
   private Path install;

   @Option(names = "--binary", paramLabel = "FILE", description = "Load raw Z80 code without an operating system.")
   private Path binary;

   @Option(names = "--address", paramLabel = "HEX", description = "Load and start --binary here (hex, default 0100).")
   private String address;

   public C128Runner() { super("C128"); }
   @Override protected boolean driveSound() { return drive.soundEnabled(); }

   @Override protected InProcessC128Runtime create(Path directory) throws IOException {
      if(columns != 40 && columns != 80) throw new IllegalArgumentException("--columns must be 40 or 80");
      if(createCpmMfm != null && createCpmD81 != null)
         throw new IllegalArgumentException("Select only one CP/M disk format to create");
      if((createCpmMfm != null || createCpmD81 != null) && nativeSystem == null)
         throw new IllegalArgumentException("CP/M disk creation requires --cpm-native IMAGE");
      if(system != null && (drive.enabled() || nativeSystem != null))
         throw new IllegalArgumentException("--cpm already uses device 8 and cannot run with IEC drives.");
      boolean cpm = system != null || nativeSystem != null;
      if(c64 && (cpm || binary != null)) throw new IllegalArgumentException("--c64 cannot boot a CP/M disk or Z80 binary");
      C128Roms roms = directory == null ? C128Roms.discover() : C128Roms.load(directory);
      if(c64Directory != null) roms = roms.withC64(C64Roms.load(c64Directory));
      var machine = new InProcessC128Runtime(roms, columns == 80);
      if(address != null && binary == null) throw new IllegalArgumentException("--address requires --binary");
      if(com != null && !cpm) throw new IllegalArgumentException("--com requires --cpm or --cpm-native");
      if(install != null && system == null) throw new IllegalArgumentException("--install requires --cpm SYSTEM.D64");
      if(cpm && binary != null || (cpm || binary != null) && hasProgram())
         throw new IllegalArgumentException("Select only one CP/M, Z80 or BASIC startup program");
      if(createCpmD81 != null)
         drive.attach(machine, nativeSystem, CpmD81Boot.create(CpmDisk.load(createCpmD81)));
      else if(createCpmMfm != null)
         drive.attach(machine, nativeSystem, CpmMfmBoot.create(CpmDisk.load(createCpmMfm)));
      else
         drive.attach(machine, nativeSystem);
      if(c64) {
         machine.bootC64();
         selectDisplay(machine);
      } else if(nativeSystem != null) {
         if(com != null) machine.loadComNative(Files.readAllBytes(com));
         else machine.bootNative();
      } else if(system != null) {
         var disk = CpmDisk.load(system);
         if(install != null) disk.install(install.getFileName().toString(), Files.readAllBytes(install));
         if(com != null) machine.loadCom(disk, Files.readAllBytes(com));
         else machine.boot(disk);
      } else if(binary != null) machine.loadZ80(Files.readAllBytes(binary),
            address == null ? 0x100 : kickc.runtime.RuntimeReport.parseHex(address, address));
      else if(z80) machine.powerOn();
      return machine;
   }

   /** GO64 transfers the console to the VIC. Keep manual monitor selection available afterwards. */
   private void selectDisplay(InProcessC128Runtime machine) {
      if(machine.c64Mode() && !compatibilityDisplay) columns = 40;
      compatibilityDisplay = machine.c64Mode();
   }

   @Override protected BufferedImage image(InProcessC128Runtime machine) {
      selectDisplay(machine);
      return columns == 80 ? machine.vdc().image() : machine.vic().image();
   }

   @Override protected String[] rows(InProcessC128Runtime machine) {
      selectDisplay(machine);
      return machine.screenRows(columns == 80);
   }

   @Override protected PalWindow window(InProcessC128Runtime machine) {
      return new PalWindow(machine, "C128", new C128Keyboard(machine)) {
         private JRadioButtonMenuItem vicOutput;

         @Override protected BufferedImage image() {
            return C128Runner.this.image(machine);
         }
         @Override protected int pixelHeight(BufferedImage image) {
            // Called by Swing on resize, including the automatic GO64 switch.
            boolean wide = image.getWidth() == C128Vdc.WIDTH;
            if(vicOutput != null && !wide && columns == 40) vicOutput.setSelected(true);
            return wide ? 2 : 1;
         }

         @Override protected void configure(JFrame frame, JPanel screen) {
            screen.setFocusTraversalKeysEnabled(false);
            JMenu display = new JMenu("Display");
            var group = new ButtonGroup();
            for(int width : new int[]{40, 80}) {
               var item = new JRadioButtonMenuItem(width == 80 ? "80 columns (VDC)" : "40 columns (VIC-IIe)",
                     columns == width);
               if(width == 40) vicOutput = item;
               item.addActionListener(event -> columns = width);
               display.add(item);
               group.add(item);
            }
            frame.getJMenuBar().add(display);
            frame.pack();
         }
      };
   }

   public static void main(String[] args) {
      System.exit(new CommandLine(new C128Runner()).execute(args));
   }
}
