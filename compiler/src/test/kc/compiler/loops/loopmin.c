#pragma target(rt)
#pragma data_seg(Result)
volatile byte RESULT[1];
#pragma data_seg(Data)
// Sum only the values above five while counting down in a do-while loop.
void main() {
  byte i=10;
  byte s=0;
  do {
    if(i>5) {
      s=s+i;
    }
    i--;
  } while (i>0);
  RESULT[0] = s;
}
