byte SCREEN[256]=(byte*)$0400;

volatile char number = 255;
const char mod = %0010000; // 32;

void main() {
  SCREEN[0]=number%64;
  SCREEN[0]=number %64;
  SCREEN[0]=number % 64;
  SCREEN[0]=number % %1000;
  SCREEN[0]=number %%10000;
  SCREEN[0]=number%%1000;
  SCREEN[0]=number%%10000;
  SCREEN[0]=number % 0b1000;
  SCREEN[0]=number % 0B10000;
  SCREEN[0]=number%mod;
}



