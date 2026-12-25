package kickc.runtime.diskdrive.c4040;

import kickc.runtime.diskdrive.ieee.IeeeDrive;
import static kickc.runtime.diskdrive.image.DosDisk.Format.*;

/** CBM 4040 IEEE-488 dual drive, DOS 2.1. */
public final class C4040 extends IeeeDrive {
   public C4040(int device) {
      super(device, "4040", "CBM DOS V2.1 4040", 2, false, D64);
   }

   private C4040(C4040 source) { super(source); }
   @Override public C4040 fork() { return new C4040(this); }
}
