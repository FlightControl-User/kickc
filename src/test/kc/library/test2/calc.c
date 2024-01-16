#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#pragma asm_library

#pragma var_model(local_mem)

#pragma calling(__varcall)
#pragma asm_export(plus, min)

char internal(char d) { 
   return d * 2; 
}

char plus(char a, char b) {
   char d = internal(a); 
   return a + b + d;
}

char min(char a, char b) { 
   return a - b; 
}
