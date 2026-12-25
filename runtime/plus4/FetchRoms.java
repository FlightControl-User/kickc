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
 * Run with Java 25 or later using java runtime/plus4/FetchRoms.java from the repository
 * root or java FetchRoms.java from runtime/plus4. Append --verify for an offline check.
 */
public final class FetchRoms {
   private static final URI SOURCE = URI.create(
         "https://raw.githubusercontent.com/VICE-Team/svn-mirror/main/vice/data/PLUS4/");

   private record Rom(String name, int size, String sha256) {
      void verify(byte[] bytes) throws IOException, NoSuchAlgorithmException {
         String hash = HexFormat.of().withUpperCase().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
         if(bytes.length != size || !sha256.equals(hash))
            throw new IOException("Unexpected ROM " + name + " (SHA-256 " + hash + ")");
      }
   }

   private static final List<Rom> ROMS = List.of(
         new Rom("basic-318006-01.bin", 16384, "CBF0C4DEC44E3E203BEAF09690E5C7F859B0ECA164E789884161C8CB0E596567"),
         new Rom("kernal-318004-05.bin", 16384, "1F07270C43FC84D1556978E5BB3A6B08AA7B1253F2E46D1A452C89C972AE506B"),
         new Rom("3plus1-317053-01.bin", 16384, "628EB4B01B8701E6FC5BD4B7E9E6573DEAE47E0B0F8B150B4022596501D5131D"),
         new Rom("3plus1-317054-01.bin", 16384, "2E83BFDFD93A2D9E8ADFE4BB302869A30EAC12015F6B41302C9D1ED3BB83DE16"));

   private static Path directory() throws IOException {
      Path cwd = Path.of("").toAbsolutePath().normalize();
      Path module = Path.of("runtime", "plus4");
      Path base = cwd.endsWith(module) ? cwd : cwd.resolve(module);
      if(!Files.isRegularFile(base.resolve("FetchRoms.java")))
         throw new IOException("Run from the KickC repository root or runtime/plus4");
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
