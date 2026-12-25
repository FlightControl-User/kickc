package kickc.runtime.diskdrive.c2031;

import kickc.runtime.diskdrive.ieee.IeeeDrive;
import static kickc.runtime.diskdrive.image.DosDisk.Format.*;

/** CBM 2031 IEEE-488 single drive, DOS 2.6. */
public final class C2031 extends IeeeDrive {
   public C2031(int device) {
      super(device, "2031", "CBM DOS V2.6 2031", 1, false, D64);
   }

   private C2031(C2031 source) { super(source); }
   @Override public C2031 fork() { return new C2031(this); }
}
