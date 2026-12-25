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
 * Run with Java 25 or later using java runtime/vic20/FetchRoms.java from the repository
 * root or java FetchRoms.java from runtime/vic20. Append --verify for an offline check.
 */
public final class FetchRoms {
   private static final URI SOURCE = URI.create(
         "https://raw.githubusercontent.com/VICE-Team/svn-mirror/main/vice/data/VIC20/");

   private record Rom(String name, int size, String sha256) {
      void verify(byte[] bytes) throws IOException, NoSuchAlgorithmException {
         String hash = HexFormat.of().withUpperCase().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
         if(bytes.length != size || !sha256.equals(hash))
            throw new IOException("Unexpected ROM " + name + " (SHA-256 " + hash + ")");
      }
   }

   private static final List<Rom> ROMS = List.of(
         new Rom("basic-901486-01.bin", 8192, "8BE2D882E0EEB1C6923A43660236EA69D43CA8A3BD0613B1B6C910601584FBED"),
         new Rom("chargen-901460-03.bin", 4096, "BDA280726CFE069CA70EF5E2F2D95A29F69D3950C859A12E6979464963FCF502"),
         new Rom("kernal.901486-06.bin", 8192, "8FC94BD895F488AC0AE1A52ABDC32988CD63C777770B89A9D415513098535CC2"),
         new Rom("kernal.901486-07.bin", 8192, "FF6D1416B91A71F5240A5BB8ADC9FDC1B955374C48322CA47B3E436334F168FB"));

   private static Path directory() throws IOException {
      Path cwd = Path.of("").toAbsolutePath().normalize();
      Path module = Path.of("runtime", "vic20");
      Path base = cwd.endsWith(module) ? cwd : cwd.resolve(module);
      if(!Files.isRegularFile(base.resolve("FetchRoms.java")))
         throw new IOException("Run from the KickC repository root or runtime/vic20");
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
