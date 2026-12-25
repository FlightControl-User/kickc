package kickc.runtime.vic20;

import kickc.runtime.IecDriveOptions;
import kickc.runtime.PalRunner;
import kickc.runtime.PalWindow;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.io.IOException;
import java.nio.file.Path;

@Command(name = "java -jar KickC-Runtime-VIC20.jar", mixinStandardHelpOptions = true, version = "KickC-Runtime-VIC20",
      description = "Boot a Commodore VIC-20. With no frame limit, open the live display.")
public final class Vic20Runner extends PalRunner<InProcessVic20Runtime> {
   @CommandLine.Mixin
   private final IecDriveOptions drive = new IecDriveOptions();
   private Vic20Model model = Vic20Model.PAL;
   private Vic20Memory memory;

   @Option(names = "--model", paramLabel = "pal|ntsc", description = "Video standard or debugger model ID (default PAL).")
   private void model(String value) { model = Vic20Model.parse(value); }

   @Option(names = {"--memory", "-memory"}, paramLabel = "SIZE|BLOCKS",
         description = "Extra RAM: none (default), 3k, 8k, 16k, 24k, 32k, 35k, all, or blocks e.g. 0,1,3,5.")
   private void memory(String value) { memory = Vic20Memory.parse(value); }

   public Vic20Runner() { super("VIC-20"); }

   @Override protected String name() { return "VIC-20"; }
   @Override protected boolean driveSound() { return drive.soundEnabled(); }

   @Override protected InProcessVic20Runtime create(Path directory) throws IOException {
      var board = memory == null ? model : new Vic20Model(model.standard(), memory);
      var machine = new InProcessVic20Runtime(board, directory == null ? Vic20Roms.discover(board)
            : Vic20Roms.load(directory, board));
      drive.attach(machine);
      return machine;
   }

   @Override protected String[] rows(InProcessVic20Runtime machine) { return machine.screenRows(); }

   @Override protected PalWindow window(InProcessVic20Runtime machine) {
      return new PalWindow(machine, machine.model().title(), new Vic20Keyboard(machine));
   }

   public static void main(String[] args) {
      System.exit(new CommandLine(new Vic20Runner()).execute(args));
   }
}
