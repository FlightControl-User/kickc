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
import java.time.Duration;
import java.util.HexFormat;
import java.util.Properties;

/** Install the selected disk firmware locally or check an existing installation offline. */
public final class FetchRoms {
   private record Rom(String name, int size, String sha256) {}

   public static void main(String[] args) throws Exception {
      if(args.length < 1 || args.length > 2 || (args.length == 2 && !args[1].equals("--verify")))
         throw new IllegalArgumentException("Usage: java FetchRoms.java <module|--all> [--verify]");
      Path cwd = Path.of("").toAbsolutePath().normalize();
      Path runtime = cwd.endsWith(Path.of("runtime", "diskdrive-common")) ? cwd.getParent() : cwd.resolve("runtime");
      try(var modules = Files.list(runtime)) {
         var selected = modules.filter(path -> args[0].equals("--all") || path.getFileName().toString().equals(args[0]))
               .filter(path -> Files.isRegularFile(path.resolve("dos.properties"))).sorted().toList();
         if(selected.isEmpty()) throw new IOException("No drive firmware defined for " + args[0]);
         for(Path module : selected) {
            var properties = new Properties();
            try(var in = Files.newInputStream(module.resolve("dos.properties"))) { properties.load(in); }
            var rom = new Rom(properties.getProperty("name", ""), Integer.parseInt(properties.getProperty("size")),
                  properties.getProperty("sha256", ""));
            if(!rom.name.matches("[a-zA-Z0-9+._-]+\\.bin") || !rom.sha256.matches("[0-9A-F]{64}") || rom.size <= 0)
               throw new IOException("Invalid DOS firmware definition in " + module);
            install(module, rom, args.length == 2);
         }
      }
   }

   private static void install(Path base, Rom rom, boolean verify) throws Exception {
      Path file = base.resolve("roms").resolve(rom.name);
      boolean installed = Files.exists(file, LinkOption.NOFOLLOW_LINKS);
      byte[] bytes;
      if(installed) {
         if(!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS) || Files.size(file) != rom.size)
            throw new IOException("Unexpected file or size at " + file);
         bytes = Files.readAllBytes(file);
      } else {
         if(verify) throw new IOException("Missing " + file);
         URI source = URI.create("https://raw.githubusercontent.com/VICE-Team/svn-mirror/main/vice/data/DRIVES/" + rom.name);
         var request = HttpRequest.newBuilder(source).timeout(Duration.ofSeconds(30)).build();
         try(var client = HttpClient.newHttpClient()) {
            var response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if(response.statusCode() != 200) throw new IOException("HTTP " + response.statusCode() + " fetching " + source);
            bytes = response.body();
         }
      }
      String digest = HexFormat.of().withUpperCase().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
      if(bytes.length != rom.size || !rom.sha256.equals(digest)) throw new IOException("Unexpected " + rom.name + " (SHA-256 " + digest + ")");
      if(!installed) {
         Files.createDirectories(file.getParent());
         Files.write(file, bytes, StandardOpenOption.CREATE_NEW);
      }
      System.out.println((installed ? "Verified " : "Installed ") + file);
   }
}
