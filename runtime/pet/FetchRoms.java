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
 * Run with Java 25 or later using java runtime/pet/FetchRoms.java from the repository
 * root or java FetchRoms.java from runtime/pet. Append --verify for an offline check.
 */
public final class FetchRoms {
   private static final URI SOURCE = URI.create(
         "https://raw.githubusercontent.com/VICE-Team/svn-mirror/main/vice/data/PET/");

   private record Rom(String name, int size, String sha256) {
      void verify(byte[] bytes) throws IOException, NoSuchAlgorithmException {
         String hash = HexFormat.of().withUpperCase().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
         if(bytes.length != size || !sha256.equals(hash))
            throw new IOException("Unexpected ROM " + name + " (SHA-256 " + hash + ")");
      }
   }

   private static final List<Rom> ROMS = List.of(
         new Rom("basic-1.901439-09-05-02-06.bin", 8192, "629B630F695D004B788AA23BCFA4ACB84D405D4B22D136C7CF93571DD89EE4A1"),
         new Rom("basic-2.901465-01-02.bin", 8192, "5B426B5C50350E5D50C4308A81288BB34F310D7384BCC43C66A0E18716A4CDBE"),
         new Rom("basic-4.901465-23-20-21.bin", 12288, "71BB94523F666FC10A2DA1B15790620D07EF0ED9696A37922CBEA28D8F468025"),
         new Rom("edit-1-n.901439-03.bin", 2048, "86DC50795651DE9F99C886EA61BD412F5372FA4940EEC7B550A9FA2D2DFFFC13"),
         new Rom("edit-2-n.901447-24.bin", 2048, "5338B1DFFEBD695F6110C9995E16F7536BB63A909C2A0062B4789DE46904ADE9"),
         new Rom("edit-2-b.901474-01.bin", 2048, "448483549A95C5828CA509081D9F621A569FDCD3FCD9BBACDEEF036EA18EA628"),
         new Rom("edit-4-40-n-50Hz.901498-01.bin", 2048, "E851F8C61B9AE8D81236E093BA9EFBB21576D7EEAB4F82435BA3BE5E081D8D48"),
         new Rom("edit-4-40-b-50Hz.ts.bin", 2048, "EAF7889580A437869B69B2CF4443D7971645C0E1EBC22199921B4749A07369D1"),
         new Rom("edit-4-80-b-50Hz.901474-04.bin", 2048, "0C7B772881F437CF8526F9C8E3D03ACB16AB1AE07AA7B69F940C2CE5A44A6099"),
         new Rom("kernal-1.901439-04-07.bin", 4096, "397B8CA539372D6E731EBD426077976C00E714CD140DC00E66B6AF7E0FC0B3DE"),
         new Rom("kernal-2.901465-03.bin", 4096, "056D5E84A6E4F2B5B40A4109F49515C2496A4BF99139A9F59ABE486DED5CD03D"),
         new Rom("kernal-4.901465-22.bin", 4096, "7CF8678B748BDA1FFEDEE69EA54888FEB3F5EC66DCA8143375CBDF8C3DE4D573"),
         new Rom("characters-1.901447-08.bin", 2048, "697390D9CD7DA9E77D71935B0BF71D1181F624E0BE802CBFB472803861443340"),
         new Rom("characters-2.901447-10.bin", 2048, "DA3374C21D6EA440CEF5F338CE3F524E0A1E40DCB1EF64446C695F92C636F1FA"),
         new Rom("characters.901640-01.bin", 4096, "E6A9D1B829EF498C3D69E5C892A06A947A9BAF5D4E6F43F60EF814371038A311"),
         new Rom("waterloo-a000.901898-01.bin", 4096, "A55AACE69825D605E89BB177F0B749325418F4C22250D35E53D567CC63919404"),
         new Rom("waterloo-b000.901898-02.bin", 4096, "D815B0D554C4998E9ACFE23FC81EA4027E0F422C095D642F3D589BFFB0B8FC47"),
         new Rom("waterloo-c000.901898-03.bin", 4096, "F8D2BC9EAE09DA569983236706139D0A11E1CFC626F701124C92B610D1EBE86E"),
         new Rom("waterloo-d000.901898-04.bin", 4096, "11DF5991BBBFD2F2B7A708A4327DC3F7593834C48292ABFDE9F91D0485F21ACF"),
         new Rom("waterloo-e000.901897-01.bin", 2048, "9D733B7A2938532AABAF614750563F9BF3F76223C584014FE0FEC4D5733F7682"),
         new Rom("waterloo-f000.901898-05.bin", 4096, "E0CF60892FFA404E33828EA1175822D196272C88B5A8C1FDE12823E886A31F31"));

   private static Path directory() throws IOException {
      Path cwd = Path.of("").toAbsolutePath().normalize();
      Path module = Path.of("runtime", "pet");
      Path base = cwd.endsWith(module) ? cwd : cwd.resolve(module);
      if(!Files.isRegularFile(base.resolve("FetchRoms.java")))
         throw new IOException("Run from the KickC repository root or runtime/pet");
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
