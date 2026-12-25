#pragma target(rt)
void main() { // Check byte wraparound when the loop decrements the sum once more than it increments it.
  byte i=100;
  byte s=0;
  while(--i>0) {
      if(i>50) {
         s++;
      } else {
         s--;
      }
  }
  byte* const SCREEN = (char*)$400;
  *SCREEN = s;
}
