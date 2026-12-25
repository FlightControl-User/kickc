package kickc.runtime.pet;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Objects;

/** SuperPET 6809 ROM sockets at $A000–$FFFF, with the $E800–$EFFF I/O window. */
public final class WaterlooRoms {
   private static final String[] SOCKETS = {
         "waterloo-a000.901898-01.bin", "waterloo-b000.901898-02.bin",
         "waterloo-c000.901898-03.bin", "waterloo-d000.901898-04.bin",
         "waterloo-e000.901897-01.bin", "waterloo-f000.901898-05.bin"
   };

   private final PetRoms pet;
   private final byte[] image;

   /** The image includes 2 KiB of padding at $E800, which is never read. */
   public WaterlooRoms(PetRoms pet, byte[] image) {
      this.pet = Objects.requireNonNull(pet);
      if(pet.model() != PetModel.SUPERPET || !pet.hasWaterlooCharacters())
         throw new IllegalArgumentException("SuperPET 6809 mode requires the 4096-byte SuperPET character ROM");
      if(image == null || image.length != 0x6000)
         throw new IllegalArgumentException("Waterloo ROM image must cover $A000–$FFFF (24576 bytes)");
      this.image = image.clone();
   }

   public PetRoms pet() { return pet; }

   /** Return $FF when the peripheral bus or RAM is selected. */
   public int peek(int address) {
      if(address < 0xa000 || address > 0xffff || (address & 0xf800) == 0xe800) return 255;
      return image[address - 0xa000] & 255;
   }

   public static WaterlooRoms discover() throws IOException {
      return load(PetRoms.discoverDirectory());
   }

   /** Load the SuperPET motherboard and Waterloo board from the same directory. */
   public static WaterlooRoms load(Path directory) throws IOException {
      PetRoms pet = PetRoms.load(PetModel.SUPERPET, directory);
      byte[] image = new byte[0x6000];
      for(int socket = 0; socket < SOCKETS.length; socket++) {
         String file = SOCKETS[socket];
         String name = file.substring(0, file.indexOf('.'));
         byte[] bytes = PetRoms.load(directory, name, file);
         int offset = socket * 4096;
         int size = offset == 0x4000 ? 2048 : 4096;
         if(bytes.length != size)
            throw new IOException(name + " ROM must be exactly " + size + " bytes");
         System.arraycopy(bytes, 0, image, offset, size);
      }
      return new WaterlooRoms(pet, image);
   }
}
