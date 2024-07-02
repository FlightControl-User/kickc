#pragma encoding(screencode_mixed)
#pragma var_model(mem)

#pragma calling(__stackcall)
#pragma asm_library
#pragma asm_export(plus, min)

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

