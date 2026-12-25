package kickc.runtime.plus4;

import kickc.runtime.PalRunner;
import kickc.runtime.PalWindow;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import javax.swing.JFrame;
import javax.swing.JPanel;
import java.io.IOException;
import java.nio.file.Path;

@Command(name = "java -jar KickC-Runtime-Plus4.jar", mixinStandardHelpOptions = true, version = "KickC-Runtime-Plus4",
      description = "Boot a PAL Commodore Plus/4 or C16. With no frame limit, open the live display.")
public final class Plus4Runner extends PalRunner<InProcessPlus4Runtime> {
   @Option(names = "--model", defaultValue = "plus4", paramLabel = "plus4|c16",
         description = "Select Plus/4 (64 KiB, default) or C16 (16 KiB).")
   private void model(String value) { model = Plus4Model.parse(value); }

   private Plus4Model model = Plus4Model.PLUS4;

   public Plus4Runner() { super("Plus/4"); }

   @Override protected String name() { return model.displayName(); }

   @Override protected InProcessPlus4Runtime create(Path directory) throws IOException {
      return directory == null ? new InProcessPlus4Runtime(model)
            : new InProcessPlus4Runtime(model, Plus4Roms.load(directory, model));
   }

   @Override protected String[] rows(InProcessPlus4Runtime machine) { return machine.screenRows(); }

   @Override protected PalWindow window(InProcessPlus4Runtime machine) {
      return new PalWindow(machine, name(), new Plus4Keyboard(machine)) {
         @Override protected void configure(JFrame frame, JPanel screen) {
            screen.setFocusTraversalKeysEnabled(false);
         }
      };
   }

   public static void main(String[] args) {
      System.exit(new CommandLine(new Plus4Runner()).execute(args));
   }
}
