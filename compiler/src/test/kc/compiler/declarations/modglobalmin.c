#pragma target(rt)
byte cnt = 0; // Check pre- and post-increment on a global also modified by a function.
byte SCREEN[256]=(byte*)$0400;

void main() {
  inccnt();
  SCREEN[0]=cnt++;
  inccnt();
  SCREEN[1]=++cnt;
}

void inccnt() {
    ++cnt;
}



