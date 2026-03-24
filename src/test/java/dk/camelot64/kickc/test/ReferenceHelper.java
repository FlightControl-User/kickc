package dk.camelot64.kickc.test;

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
    *   src/test/.target/&lt;testClassName&gt;-yyyyMMdd-HHmmss-output&lt;random&gt;/
    * </pre>
    * Example: {@code src/test/.target/testruntime-20260324-143022-output7923456789/}
    * <p>
    * Must be called from each test class's {@code @BeforeAll} method before any output
    * is written.  If never called, {@link #getTempDir()} falls back to a directory
    * named {@code kickc-&lt;timestamp&gt;-output&lt;random&gt;}.
    *
    * @param testClassName lower-case test class name used as the directory prefix
    */
   static void initTestOutput(String testClassName) {
      try {
         Files.createDirectories(TEST_OUTPUT_ROOT);
         String timestamp = java.time.LocalDateTime.now()
               .format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
         String prefix = testClassName + "-" + timestamp + "-output";
         tempDir = Files.createTempDirectory(TEST_OUTPUT_ROOT, prefix);
      } catch (IOException e) {
         e.printStackTrace();
      }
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
      // Read reference file
      List<String> refLines;
      try {
         refLines = loadReferenceLines(fileName, extension);
      } catch (Exception e) {
         writeOutputFile(fileName, extension, outputString);
         System.err.println("Reference file not found "+fileName+extension);
         return false;
      }
      // Split output into outLines
      List<String> outLines = getOutLines(outputString);
      for (int i = 0; i < outLines.size(); i++) {
         String outLine = outLines.get(i);
         if(refLines.size()>i) {
            String refLine = refLines.get(i);
            if(!trimTrailing(outLine).equals(trimTrailing(refLine))) {
               writeOutputFile(fileName, extension, outputString);
               System.err.println(
                     "Output does not match reference on line "+i+"\n"+
                           "Reference: "+refLine+"\n"+
                           "Output:    "+outLine
               );
               return false;
            }
         } else {
            writeOutputFile(fileName, extension, outputString);
            System.err.println(
                  "Output does not match reference on line "+i+"\n"+
                        "Reference: <EOF>\n"+
                        "Output:    "+outLine
            );
            return false;
         }
      }
      return true;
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

   private List<String> loadReferenceLines(String fileName, String extension) throws URISyntaxException, IOException {
      URI refURI = loadReferenceFile(fileName, extension);
//      System.out.println("Reference URI "+refURI.toString());
      Path path = Paths.get(refURI);
//      System.out.println("Reference URI path "+path.toString());
      List<String> allLines = Files.readAllLines(path);
//      System.out.println("Read ref lines "+allLines.size());
      return allLines;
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
         System.out.println("Output written to " + file.getAbsolutePath());
         return file;
      } catch (IOException e) {
         throw new RuntimeException("Error writing output file "+fileName, e);
      }
   }

   File getTmpFile(String fileName, String extension) {
      File file = new File(tempDir.toFile(), fileName + extension);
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
