package kickc.runtime.diskdrive.c1001;

import kickc.runtime.diskdrive.ieee.IeeeDrive;
import static kickc.runtime.diskdrive.image.DosDisk.Format.*;

/** SFD-1001 IEEE-488 single drive, DOS 2.7. */
public final class C1001 extends IeeeDrive {
   public C1001(int device) {
      super(device, "1001", "CBM DOS V2.7 1001", 1, true, D82, D80);
   }

   private C1001(C1001 source) { super(source); }
   @Override public C1001 fork() { return new C1001(this); }
}
