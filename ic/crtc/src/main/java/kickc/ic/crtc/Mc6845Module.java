package kickc.ic.crtc;

import kickc.ic.Crtc;

public final class Mc6845Module implements Crtc.Module {
   @Override public String id() { return "mc6845"; }
   @Override public Crtc create() { return new Mc6845(); }
}
