package kickc.runtime.cbm2;

import kickc.runtime.PalRunner;
import kickc.runtime.PalWindow;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;

@Command(name = "java -jar KickC-Runtime-CBM2.jar", mixinStandardHelpOptions = true, version = "KickC-Runtime-CBM2",
      description = "Boot a CBM-II. Run interactively or supply --frames for a bounded run.")
public final class Cbm2Runner extends PalRunner<InProcessCbm2Runtime> {
   @Option(names = {"--model", "-model"}, converter = ModelConverter.class, defaultValue = "cbm610",
         description = "CBM-II model 510, 610 (default), 620, 710 or 720.")
   private Cbm2Model model;

   @Option(names = "--list-models", description = "List CBM-II model IDs and exit.")
   private boolean list;

   @Option(names = "--writable", description = "Write changes back to mounted disk images at exit.")
   private boolean writable;

   @Option(names = "--drive8", description = "IEEE device 8 model (2031, 4040, 8050, 8250 or 1001).")
   private String drive8;
   @Option(names = "--disk8", description = "D64, D80 or D82 image for device 8, unit 0.")
   private Path disk8;
   @Option(names = "--disk8-unit1", description = "Image for device 8, unit 1 of a dual drive.")
   private Path second8;

   @Option(names = "--drive9", description = "IEEE device 9 model (2031, 4040, 8050, 8250 or 1001).")
   private String drive9;
   @Option(names = "--disk9", description = "D64, D80 or D82 image for device 9, unit 0.")
   private Path disk9;
   @Option(names = "--disk9-unit1", description = "Image for device 9, unit 1 of a dual drive.")
   private Path second9;

   @Option(names = "--drive10", description = "IEEE device 10 model (2031, 4040, 8050, 8250 or 1001).")
   private String drive10;
   @Option(names = "--disk10", description = "D64, D80 or D82 image for device 10, unit 0.")
   private Path disk10;
   @Option(names = "--disk10-unit1", description = "Image for device 10, unit 1 of a dual drive.")
   private Path second10;

   @Option(names = "--drive11", description = "IEEE device 11 model (2031, 4040, 8050, 8250 or 1001).")
   private String drive11;
   @Option(names = "--disk11", description = "D64, D80 or D82 image for device 11, unit 0.")
   private Path disk11;
   @Option(names = "--disk11-unit1", description = "Image for device 11, unit 1 of a dual drive.")
   private Path second11;

   private InProcessCbm2Runtime board;

   public static final class ModelConverter implements CommandLine.ITypeConverter<Cbm2Model> {
      @Override public Cbm2Model convert(String value) { return Cbm2Model.parse(value); }
   }

   public Cbm2Runner() { super("CBM-II"); }
   @Override protected String name() { return model.title(); }

   @Override public Integer call() throws InterruptedException {
      if(list) {
         for(Cbm2Model board : Cbm2Model.values())
            System.out.printf("%s  %-19s %3d KiB  %dx25%n", board.id(), board.title(), board.ramKiB(), board.columns());
         return 0;
      }
      int result;
      try {
         result = super.call();
      } finally {
         if(board != null) {
            try {
               board.ieee().flush();
            } catch(IOException ex) {
               System.err.println("IEEE-488 disk write failed: " + ex.getMessage());
               result = 2;
            }
         }
      }
      return result;
   }

   @Override protected InProcessCbm2Runtime create(Path directory) throws IOException {
      var firmware = directory == null ? Cbm2Roms.discover(model) : Cbm2Roms.load(model, directory);
      board = new InProcessCbm2Runtime(firmware);
      attach(8, drive8, disk8, second8);
      attach(9, drive9, disk9, second9);
      attach(10, drive10, disk10, second10);
      attach(11, drive11, disk11, second11);
      return board;
   }

   private void attach(int device, String drive, Path disk, Path second) throws IOException {
      if(drive != null || disk != null || second != null)
         IeeeDrives.attach(board.ieee(), device, drive, disk, second, writable);
   }

   @Override protected String[] rows(InProcessCbm2Runtime machine) { return machine.screenRows(); }

   @Override protected PalWindow window(InProcessCbm2Runtime machine) {
      return new PalWindow(machine, model.title(), new Cbm2Keyboard(machine)) {
         @Override protected int pixelHeight(BufferedImage image) { return model == Cbm2Model.CBM610 || model == Cbm2Model.CBM620 ? 2 : 1; }
      };
   }

   public static void main(String[] args) {
      System.exit(new CommandLine(new Cbm2Runner()).execute(args));
   }
}
