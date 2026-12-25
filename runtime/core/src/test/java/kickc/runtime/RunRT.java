package kickc.runtime;

/** The stock CPU modules are test dependencies, so IntelliJ can launch RT here without packaging JARs. */
public final class RunRT {
   private RunRT() {}

   public static void main(String[] args) {
      Mos6502Runner.main(args);
   }
}
