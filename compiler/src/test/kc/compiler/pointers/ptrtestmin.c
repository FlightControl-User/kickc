#pragma target(rt)
// Copy the last byte read by a post-incremented index to the end of the screen.

void main() {

  // A constant pointer
  byte SCREEN[1024] = (byte*)$400;

  byte b;

  // RValue constant array variable index
  byte i=2;
  while(i<10) {
    b = SCREEN[i++];
  }

  SCREEN[999] = b;

}
