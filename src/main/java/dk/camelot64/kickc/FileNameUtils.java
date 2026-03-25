package dk.camelot64.kickc;

import dk.camelot64.kickc.model.CompileError;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Files;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Instant;
import java.util.List;

/**
 * Utility functions for working with file names.
 *
 * Terminology
 * <ul>
 * <li>Path: A complete path to a file containing directory, file name and extension.
 * <br>Example <i>/usr/jg/note.txt</i></li>
 * <li>Directory: The part of a file name describing the directory containing the file.
 * <br>Example <i>/usr/jg/</i></li>
 * <li>File name: Part of the path describing the name of the file. The name has a base name and an optional '.' plus an extension.
 * <br>Example <i>note.txt</i></li>
 * <li>Base Name: The file name without any '.' and extension.
 * <br>Example <i>note</i></li>
 * <li>Extension: The extension of the file name. The contents after the last '.' in the file name.
 * <br>Example <i>txt</i></li>
 * </ul>
 */
public class FileNameUtils {

   /**
    * Remove extension from a file name if it is present.
    *
    * @param fileName The file name
    * @return file name without extension
    */
   public static String removeExtension(String fileName) {
      final int lastDotIdx = fileName.lastIndexOf('.');
      final int lastSlashIdx = Math.max(fileName.lastIndexOf('/'), fileName.lastIndexOf('\\'));
      if(lastDotIdx > 0 && lastDotIdx > (lastSlashIdx + 1)) {
         fileName = fileName.substring(0, lastDotIdx);
      }
      return fileName;
   }

   /**
    * Replace the file extension of the given path.
    * @param path the original file path
    * @param newExtension the new extension (including the dot, e.g., ".o")
    * @return the new file path with the updated extension
    */
   public static Path replaceExtension(Path path, String newExtension) {
      String fileName = path.getFileName().toString();
      String newFileName = fileName.replaceAll("\\.[^.]+$", "") + newExtension;
      return path.resolveSibling(newFileName);
   }

   public static Instant getFileLastModifiedTime(Path filePath) {
      try {
         // Get file attributes
         BasicFileAttributes attrs = Files.readAttributes(filePath, BasicFileAttributes.class);

         // Extract timestamps
         Instant creationTime = attrs.creationTime().toInstant();
         Instant lastModifiedTime = attrs.lastModifiedTime().toInstant();

         return lastModifiedTime;
      } catch (IOException e) {
         throw new CompileError("Error reading attributes of file " + filePath.toFile().getName() + " " + e.getMessage());
      }
   }

   /**
    * Adjust path to linux standard.
    *
    * @param path The path.
    * @return adjusted path.
    */
   public static String adjustPath(String path) {
      return path.replace("\\", "/");
   }

   /**
    * Format a path for log output. Paths under src/test are printed relative
    * from that segment (eg. src/test/.target/...), otherwise absolute file URI.
    */
   public static String clickablePath(Path path) {
      Path normalized = path.toAbsolutePath().normalize();
      String unixPath = adjustPath(normalized.toString());
      int srcTestPos = unixPath.indexOf("/src/test/");
      if (srcTestPos >= 0) {
         return unixPath.substring(srcTestPos + 1);
      }
      if (unixPath.endsWith("/src/test")) {
         return "src/test";
      }
      return normalized.toUri().toString();
   }

   /**
    * Format a file path relative to the current project root when possible.
    */
   public static String clickablePath(File file) {
      return clickablePath(file.toPath());
   }

   /**
    * Format as absolute file URI regardless of project-relative display preferences.
    */
   public static String clickableAbsolutePath(Path path) {
      return path.toAbsolutePath().normalize().toUri().toString();
   }

   /**
    * Format as absolute file URI regardless of project-relative display preferences.
    */
   public static String clickableAbsolutePath(File file) {
      return clickableAbsolutePath(file.toPath());
   }


}
