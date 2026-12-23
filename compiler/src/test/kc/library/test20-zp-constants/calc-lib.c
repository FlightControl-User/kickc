
#pragma var_model(zp)
#pragma calling(__varcall)

#pragma lib_configure
#pragma lib_export(plus, min)
#pragma calling(__phicall)

volatile __address(0x00) unsigned char BRAM = 0;
volatile __address(0x01) unsigned char BROM = 4;

char plus(char a, char b) {
   char r = a + b;
   return multiply(r);
}

char min(char a, char b) {
   return multiply(a - b);
}

char multiply(char d) {
   return d * 2;
}

