#pragma target(c64)

#include "deploy_model.h"

#pragma lib_configure
#pragma lib_export(plus, min)
#pragma calling(__phicall)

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

