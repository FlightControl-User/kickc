import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/**
 * Run with Java 25 or later using java runtime/c128/FetchRoms.java from the repository
 * root or java FetchRoms.java from runtime/c128. Append --verify for an offline check.
 */
public final class FetchRoms {
   private static final URI SOURCE = URI.create(
         "https://raw.githubusercontent.com/VICE-Team/svn-mirror/main/vice/data/C128/");

   private record Rom(String name, int size, String sha256) {
      void verify(byte[] bytes) throws IOException, NoSuchAlgorithmException {
         String hash = HexFormat.of().withUpperCase().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
         if(bytes.length != size || !sha256.equals(hash))
            throw new IOException("Unexpected ROM " + name + " (SHA-256 " + hash + ")");
      }
   }

   private static final List<Rom> ROMS = List.of(
         new Rom("basichi-318019-04.bin", 16384, "121B7C7F15F9B72E83F293F8FB3C4686730EE02359CEA71D18A72C6F489CD2D7"),
         new Rom("basiclo-318018-04.bin", 16384, "CCB0D516219F12857FEF3AE7409FFF072E47B9480D7EAFB5EEA7E0B188C958F5"),
         new Rom("chargen-390059-01.bin", 8192, "F08D8F525B44F5CBB3F5776739FCDFF737886E1813F1EB7A20AEDB128DB1D4A8"),
         new Rom("kernal-318020-05.bin", 16384, "64ED21AD31DA2840AA90EAB70C6ED4731F63268A1B3C5CF85273E28D6CFA6D4D"));

   private static Path directory() throws IOException {
      Path cwd = Path.of("").toAbsolutePath().normalize();
      Path module = Path.of("runtime", "c128");
      Path base = cwd.endsWith(module) ? cwd : cwd.resolve(module);
      if(!Files.isRegularFile(base.resolve("FetchRoms.java")))
         throw new IOException("Run from the KickC repository root or runtime/c128");
      return base.resolve("roms");
   }

   public static void main(String[] args) throws Exception {
      boolean verifyOnly = args.length == 1 && args[0].equals("--verify");
      if(args.length != 0 && !verifyOnly)
         throw new IllegalArgumentException("Usage: java FetchRoms.java [--verify]");

      Path directory = directory();
      List<Rom> missing = new ArrayList<>();
      // Check every existing ROM before making any network requests or changes.
      for(Rom rom : ROMS) {
         Path file = directory.resolve(rom.name());
         if(Files.notExists(file, LinkOption.NOFOLLOW_LINKS)) {
            if(verifyOnly) throw new IOException("Missing " + file);
            missing.add(rom);
         } else {
            if(!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS) || Files.size(file) != rom.size())
               throw new IOException("Unexpected file or size at " + file);
            rom.verify(Files.readAllBytes(file));
            System.out.println("Verified " + file);
         }
      }
      if(missing.isEmpty()) return;

      HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
      Files.createDirectories(directory);
      for(Rom rom : missing) {
         HttpRequest request = HttpRequest.newBuilder(SOURCE.resolve(rom.name()))
               .timeout(Duration.ofSeconds(30)).build();
         HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
         if(response.statusCode() != 200)
            throw new IOException("HTTP " + response.statusCode() + " fetching " + request.uri());
         rom.verify(response.body());
         Path file = directory.resolve(rom.name());
         Files.write(file, response.body(), StandardOpenOption.CREATE_NEW);
         System.out.println("Installed " + file);
      }
   }
}
