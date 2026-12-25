#pragma target(rt)
byte i=0; // Keep the running sum live across two calls that update a shared counter.

void main() {
   byte a=4;
   a=a+inci();
   a=a+inci();
   byte* SCREEN = (char*)$400;
   *SCREEN = i;
   *(SCREEN+1) = a;
}

byte inci() {
  i = i+7;
  return i;
}