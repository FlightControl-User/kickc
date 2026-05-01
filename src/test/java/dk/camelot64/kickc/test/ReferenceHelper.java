package dk.camelot64.kickc.test;

import dk.camelot64.kickc.FileNameUtils;

import java.io.*;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.SQLOutput;
import java.util.ArrayList;
import java.util.List;

/** Helper for handling reference files and output files in tests. */
abstract class ReferenceHelper {

   record OutputComparison(boolean matches, String diff) {
   }

   /**
    * Root output directory for all test runs.
    * Resolves to {@code <project-root>/src/test/.target/} — predictable, inspectable
    * after a run, and excluded from version control via {@code .gitignore}.
    */
   private static final Path TEST_OUTPUT_ROOT = Paths.get("src/test/.target");

   private static Path tempDir;

   /**
    * Initialises the per-run output directory.
    * Creates a uniquely-named subdirectory under {@code src/test/.target/} with the form:
    * <pre>
    *   src/test/.target/&lt;testClassName&gt;-yyyyMMdd-HHmmss/
    * </pre>
    * Example: {@code src/test/.target/testruntime-20260324-143022/}
    * <p>
    * Must be called from each test class's {@code @BeforeAll} method before any output
    * is written. If never called, {@link #getTempDir()} falls back to a directory
    * named {@code kickc-&lt;timestamp&gt;}.
    *
    * @param testClassName lower-case test class name used as the directory prefix
    */
   static void initTestOutput(String testClassName) {
      try {
         Files.createDirectories(TEST_OUTPUT_ROOT);
         String timestamp = java.time.LocalDateTime.now()
               .format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
         String baseDirName = testClassName + "-" + timestamp;
         tempDir = createUniqueRunDir(baseDirName);
      } catch (IOException e) {
         e.printStackTrace();
      }
   }

   private static Path createUniqueRunDir(String baseDirName) throws IOException {
      Path candidate = TEST_OUTPUT_ROOT.resolve(baseDirName);
      int suffix = 2;
      while (Files.exists(candidate)) {
         candidate = TEST_OUTPUT_ROOT.resolve(baseDirName + "-" + suffix);
         suffix++;
      }
      return Files.createDirectory(candidate);
   }

   static Path getTempDir() {
      if (tempDir == null) {
         initTestOutput("kickc");  // fallback for tests that skip explicit init
      }
      return tempDir;
   }

   boolean testOutput(
         String fileName,
         String extension,
         String outputString)  {
      OutputComparison comparison = compareOutput(fileName, extension, outputString);
      if (!comparison.matches() && !comparison.diff().isEmpty()) {
         System.err.println(comparison.diff());
      }
      return comparison.matches();
   }

   OutputComparison compareOutput(
         String fileName,
         String extension,
         String outputString)  {
      File outFile = getTmpFile(fileName, extension);
      // Read reference file
      List<String> refLines;
      Path refPath;
      try {
         URI refURI = loadReferenceFile(fileName, extension);
         refPath = Paths.get(refURI);
         refLines = Files.readAllLines(refPath);
         if (".log".equals(extension)) {
            System.out.println(String.format("%-12s%s", "Comparing", FileNameUtils.clickablePath(outFile)));
         }
      } catch (Exception e) {
         writeOutputFile(fileName, extension, outputString);
         System.err.println("Reference file not found "+fileName+extension);
         return new OutputComparison(false, "");
      }
      // Split output into outLines
      List<String> outLines = getOutLines(outputString);
      if (isEqualIgnoreTrailingWhitespace(refLines, outLines)) {
         if (".log".equals(extension)) {
            System.out.println(String.format("%-12s%s", "Equal", FileNameUtils.clickablePath(outFile)));
         }
         return new OutputComparison(true, "");
      }

      if (".log".equals(extension)) {
         System.out.println(String.format("%-12s%s", "Different", FileNameUtils.clickablePath(outFile)));
      }

      outFile = writeOutputFile(fileName, extension, outputString);
      String refText = String.join("\n", trimTrailingLines(refLines));
      String outText = String.join("\n", trimTrailingLines(outLines));
      String diff = TestRuntime.computeDiff(
            FileNameUtils.clickablePath(refPath),
            FileNameUtils.clickablePath(outFile),
            refText,
            outText);
      return new OutputComparison(false, diff);
   }

   private boolean isEqualIgnoreTrailingWhitespace(List<String> refLines, List<String> outLines) {
      if (refLines.size() != outLines.size()) {
         return false;
      }
      for (int i = 0; i < refLines.size(); i++) {
         if (!trimTrailing(refLines.get(i)).equals(trimTrailing(outLines.get(i)))) {
            return false;
         }
      }
      return true;
   }

   private List<String> trimTrailingLines(List<String> lines) {
      ArrayList<String> normalized = new ArrayList<>(lines.size());
      for (String line : lines) {
         normalized.add(trimTrailing(line));
      }
      return normalized;
   }

   /**
    * Trim trailing whitespace from a string
    * @param str The string
    * @return a copy of the string with any trailing whitespace removed.
    */
   public String trimTrailing(String str) {
      int len = str.length();
      int st = 0;
      char[] val = str.toCharArray();
      while ((st < len) && (val[len - 1] <= ' ')) {
         len--;
      }
      return str.substring(st, len);
   }

   private List<String> getOutLines(String outputString) {
      try {
         BufferedReader rdr = new BufferedReader(new StringReader(outputString));
         List<String> outLines = new ArrayList<>();
         for (String line = rdr.readLine(); line != null; line = rdr.readLine()) {
            outLines.add(line);
         }
         rdr.close();
         return outLines;
      } catch (IOException e) {
         throw new RuntimeException("Error getting lines.", e);
      }
   }


   abstract URI loadReferenceFile(String fileName, String extension) throws IOException, URISyntaxException ;

   File writeOutputFile(String fileName, String extension, String outputString) {
      try {
         // Write output file
         File file = getTmpFile(fileName, extension);
         FileOutputStream outputStream = new FileOutputStream(file);
         OutputStreamWriter writer = new OutputStreamWriter(outputStream);
         writer.write(outputString);
         writer.close();
         outputStream.close();
         return file;
      } catch (IOException e) {
         throw new RuntimeException("Error writing output file "+fileName, e);
      }
   }

   File getTmpFile(String fileName, String extension) {
      File file = new File(getTempDir().toFile(), fileName + extension);
      mkPath(file);
      return file;
   }

   /**
    * Ensures that the path to the passed file is created.
    * @param file The file to create a path for
    */
   private void mkPath(File file) {
      Path parent = file.toPath().getParent();
      File dir = parent.toFile();
      if(!dir.exists()) {
         mkPath(dir);
         dir.mkdir();
      }
   }


}
