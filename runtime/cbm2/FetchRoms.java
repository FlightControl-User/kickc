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
 * Run with Java 25 or later using java runtime/cbm2/FetchRoms.java from the repository
 * root or java FetchRoms.java from runtime/cbm2. Append --verify for an offline check.
 */
public final class FetchRoms {
   private static final URI SOURCE = URI.create(
         "https://raw.githubusercontent.com/VICE-Team/svn-mirror/main/vice/data/CBM-II/");

   private record Rom(String name, int size, String sha256) {
      void verify(byte[] bytes) throws IOException, NoSuchAlgorithmException {
         String hash = HexFormat.of().withUpperCase().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
         if(bytes.length != size || !sha256.equals(hash))
            throw new IOException("Unexpected ROM " + name + " (SHA-256 " + hash + ")");
      }
   }

   private static final List<Rom> ROMS = List.of(
         new Rom("basic-901235+6-02.bin", 16384, "169257E77D112D7600CFA452C2DDC04DD44CB4880209194EAD07884A799932FA"),
         new Rom("basic-901240+1-03.bin", 16384, "0C3FA48C3821F6CAE3FF33CAB2717A8449FD9DA6D8DC18281A3002F2F39F08EE"),
         new Rom("basic-901242+3-04a.bin", 16384, "E5FBA50567B9B6E85EDFA53B3F32C4BEF1DD158942B088C855A6B64875EE4511"),
         new Rom("chargen-901225-01.bin", 4096, "FD0D53B8480E86163AC98998976C72CC58D5DD8EB824ED7B829774E74213B420"),
         new Rom("chargen-901232-02.bin", 4096, "A2C3E477E60F5AAAB48867F7180D349A5865B81B9E7A68791F403313F9A60A2C"),
         new Rom("chargen-901237-01.bin", 4096, "9EE7DE848178C504D5A8DE450435D2876489DBA328D3D839A679D77F1D7FBA70"),
         new Rom("kernal-901234-02.bin", 8192, "66AE5A60EC9E34C076E8A5D6B1DF75046FDF57F6FDC87BDD7ED4E915688B6B2A"),
         new Rom("kernal-901244-04a.bin", 8192, "A3132AF49A31F6F563C28CEA88E4B17D768BD6B7831DA8605A8721DD014D67AB"));

   private static Path directory() throws IOException {
      Path cwd = Path.of("").toAbsolutePath().normalize();
      Path module = Path.of("runtime", "cbm2");
      Path base = cwd.endsWith(module) ? cwd : cwd.resolve(module);
      if(!Files.isRegularFile(base.resolve("FetchRoms.java")))
         throw new IOException("Run from the KickC repository root or runtime/cbm2");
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
