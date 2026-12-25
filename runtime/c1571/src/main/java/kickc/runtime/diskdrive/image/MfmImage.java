package kickc.runtime.diskdrive.image;

import kickc.runtime.diskdrive.mfm.MfmDisk;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;

/**
 * Headerless, double-density 5.25-inch sector dump. Bytes are in cylinder,
 * head and ascending sector-ID order. Raw files have no address marks to
 * distinguish equal-sized geometries. Use an explicit geometry or a filename
 * suffix such as .osborne.img when the size alone would select Kaypro.
 * @see <a href="https://www.pagetable.com/docs/Commodore%20128%20Programmer%27s%20Reference%20Guide.pdf#page=716">C128 Programmer's Reference Guide, MFM format table</a>
 */
public final class MfmImage implements MfmDisk {
   private static final int CYLINDERS = 40;
   private static final int MAX_BYTES = CYLINDERS * 2 * 10 * 512;

   /** The IBM 9-sector formats are also usable by direct controller software. */
   public enum Geometry {
      KAYPRO_II("kaypro2", 1, 10, 512, 0),
      KAYPRO_IV("kaypro4", 2, 10, 512, 0),
      IBM_8_SS("ibm8ss", 1, 8, 512, 1),
      IBM_8_DS("ibm8", 2, 8, 512, 1),
      IBM_9_SS("ibm9ss", 1, 9, 512, 1),
      IBM_9_DS("ibm9", 2, 9, 512, 1),
      OSBORNE_DD("osborne", 1, 5, 1024, 1),
      EPSON_16("epson16", 2, 16, 256, 1),
      EPSON_10("epson", 2, 10, 512, 1),
      EPSON_MIXED("epsonmix", 2, 10, 512, 1);

      private final String suffix;
      private final int heads, sectors, size, first;

      Geometry(String suffix, int heads, int sectors, int size, int first) {
         this.suffix = suffix;
         this.heads = heads;
         this.sectors = sectors;
         this.size = size;
         this.first = first;
      }

      /** The mixed Epson format uses 16 x 256 on cylinder 0, head 0.
       * @see <a href="https://www.vintagecomputer.net/fjkraan/comp/qx10/detail.html">Epson QX-10 disk geometries</a>
       */
      private int trackOffset(int track) {
         if(this == EPSON_MIXED && track > 0) return 16 * 256 + (track - 1) * sectors * size;
         return track * sectors * size;
      }

      public int byteLength() { return trackOffset(CYLINDERS * heads); }

      private static Geometry bySize(int length) {
         // Prefer the Kaypro and IBM profiles over equal-sized Osborne and Epson dumps.
         for(Geometry g : values()) if(g.byteLength() == length) return g;
         throw new IllegalArgumentException("Unsupported 1571 MFM image size " + length);
      }

      private static Geometry named(Path path) {
         String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
         if(name.endsWith(".img") || name.endsWith(".mfm")) {
            String stem = name.substring(0, name.length() - 4);
            for(Geometry g : values()) if(stem.endsWith("." + g.suffix)) return g;
         }
         return null;
      }
   }

   private final byte[] image;
   private final Geometry geometry;

   public MfmImage(byte[] bytes) { this(bytes, Geometry.bySize(bytes.length)); }

   public MfmImage(byte[] bytes, Geometry geometry) { this(bytes, geometry, true); }

   private MfmImage(byte[] bytes, Geometry geometry, boolean copy) {
      this.geometry = Objects.requireNonNull(geometry);
      if(bytes.length != geometry.byteLength())
         throw new IllegalArgumentException("Expected " + geometry.byteLength() + " bytes for " + geometry);
      image = copy ? bytes.clone() : bytes;
   }

   public static MfmImage load(Path path) throws IOException {
      return load(path, Geometry.named(path));
   }

   public static MfmImage load(Path path, Geometry geometry) throws IOException {
      try(var input = Files.newInputStream(path)) {
         byte[] bytes = input.readNBytes(MAX_BYTES + 1);
         return new MfmImage(bytes, geometry == null ? Geometry.bySize(bytes.length) : geometry, false);
      } catch(IllegalArgumentException ex) {
         throw new IOException(path + ": " + ex.getMessage(), ex);
      }
   }

   /** Blank CP/M data disks default to the double-sided Kaypro IV layout. */
   public static MfmImage blank() { return blank(Geometry.KAYPRO_IV); }

   public static MfmImage blank(Path path) {
      Geometry g = Geometry.named(path);
      return g == null ? blank() : blank(g);
   }

   public static MfmImage blank(Geometry geometry) {
      byte[] bytes = new byte[geometry.byteLength()];
      Arrays.fill(bytes, (byte)0xe5);
      return new MfmImage(bytes, geometry, false);
   }

   public Geometry geometry() { return geometry; }
   public String suggestedName() { return "recovered." + geometry.suffix + ".img"; }

   /** Would the raw image reopen with this geometry under the proposed name? */
   public boolean compatible(Path path) {
      Geometry named = Geometry.named(path);
      return (named == null ? Geometry.bySize(image.length) : named) == geometry;
   }

   @Override public int cylinders() { return CYLINDERS; }
   @Override public int heads() { return geometry.heads; }
   @Override public int sectorsPerTrack() { return geometry.sectors; }
   @Override public int sectorSize() { return geometry.size; }
   @Override public int firstSector() { return geometry.first; }

   private Geometry trackGeometry(int cylinder, int head) {
      return geometry == Geometry.EPSON_MIXED && cylinder == 0 && head == 0 ? Geometry.EPSON_16 : geometry;
   }

   @Override public int sectorsPerTrack(int cylinder, int head) { return trackGeometry(cylinder, head).sectors; }
   @Override public int sectorSize(int cylinder, int head) { return trackGeometry(cylinder, head).size; }

   /** Kaypro IV records side ID zero on both heads and numbers side one 10 through 19.
    * @see <a href="https://heathkit.garlanger.com/periodicals/Stauncher/1989/Staunch-12.pdf#page=3">Heath/Kaypro format, The Staunch 8/89'er issue 12</a>
    */
   @Override public int headId(int head) { return geometry == Geometry.KAYPRO_IV ? 0 : head; }

   private int firstId(int head) {
      return geometry == Geometry.KAYPRO_IV ? head * sectorsPerTrack() : firstSector();
   }

   @Override public int sectorId(int cylinder, int head, int index) {
      return firstId(head) + index;
   }

   @Override public int sectorIndex(int cylinder, int head, int sector) {
      if(cylinder < 0 || cylinder >= cylinders() || head < 0 || head >= heads()) return -1;
      int index = sector - firstId(head);
      return index >= 0 && index < sectorsPerTrack(cylinder, head) ? index : -1;
   }

   private int offset(int cylinder, int head, int sector) {
      int index = sectorIndex(cylinder, head, sector);
      if(index < 0) throw new IllegalArgumentException("Invalid MFM address " + cylinder + "/" + head + "/" + sector);
      return geometry.trackOffset(cylinder * heads() + head) + index * sectorSize(cylinder, head);
   }

   @Override public byte[] readPhysical(int cylinder, int head, int sector) {
      int pos = offset(cylinder, head, sector);
      return Arrays.copyOfRange(image, pos, pos + sectorSize(cylinder, head));
   }

   @Override public MfmImage withPhysical(int cylinder, int head, int sector, byte[] payload) {
      int pos = offset(cylinder, head, sector);
      int length = sectorSize(cylinder, head);
      if(payload.length != length) throw new IllegalArgumentException("Expected " + length + "-byte MFM sector");
      if(Arrays.equals(image, pos, pos + payload.length, payload, 0, payload.length)) return this;
      var next = new MfmImage(image, geometry);
      System.arraycopy(payload, 0, next.image, pos, payload.length);
      return next;
   }

   @Override public void create(Path path) throws IOException { DiskImageFile.create(path, image); }
   @Override public void save(Path path) throws IOException { DiskImageFile.save(path, image); }
   @Override public boolean matches(Path path) throws IOException { return DiskImageFile.matches(path, image); }
}
