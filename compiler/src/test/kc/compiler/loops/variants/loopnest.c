#pragma target(rt)
byte* SCREEN = (byte*)$400; // Check that a countdown in a called procedure leaves the outer loop counter intact.

void main() {
  byte i=100;
  do {
    nest();
  } while (--i>0);
}

void nest() {
  byte j=100;
  do {
    *SCREEN = j;
  } while (--j>0);
}
