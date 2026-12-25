package kickc.ic.sid;

import kickc.ic.C64Sid;

/** MOS 6581 SID service provider. */
public final class Mos6581Module implements C64Sid.Module {
   @Override public String id() { return "mos6581"; }
   @Override public C64Sid create() { return new Mos6581(); }
}
