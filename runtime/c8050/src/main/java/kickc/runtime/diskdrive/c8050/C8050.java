package kickc.runtime.diskdrive.c8050;

import kickc.runtime.diskdrive.ieee.IeeeDrive;
import static kickc.runtime.diskdrive.image.DosDisk.Format.*;

/** CBM 8050 IEEE-488 dual drive, DOS 2.5. */
public final class C8050 extends IeeeDrive {
   public C8050(int device) {
      super(device, "8050", "CBM DOS V2.5 8050", 2, false, D80);
   }

   private C8050(C8050 source) { super(source); }
   @Override public C8050 fork() { return new C8050(this); }
}
