package kickc.runtime.diskdrive.c8250;

import kickc.runtime.diskdrive.ieee.IeeeDrive;
import static kickc.runtime.diskdrive.image.DosDisk.Format.*;

/** CBM 8250 IEEE-488 dual drive, DOS 2.7. */
public final class C8250 extends IeeeDrive {
   public C8250(int device) {
      super(device, "8250", "CBM DOS V2.7 8250", 2, true, D82, D80);
   }

   private C8250(C8250 source) { super(source); }
   @Override public C8250 fork() { return new C8250(this); }
}
