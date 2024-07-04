#pragma encoding(screencode_mixed)
#pragma var_model(mem)

#pragma calling(__stackcall)
#pragma lib_configure
#pragma lib_export(plus, min)

#pragma calling(__phicall)

unsigned int plus(unsigned int a, unsigned int b) {
   unsigned int r = a + b;
   return (unsigned int)multiply(r);
}

unsigned long min(unsigned long a, unsigned long b) {
   return divide(a - b);
}

unsigned long multiply(unsigned long m) {
   return m * 2;
}

unsigned long divide(unsigned long d) {
   return d / 2;
}

