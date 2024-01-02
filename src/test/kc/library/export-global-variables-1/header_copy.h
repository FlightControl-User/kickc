
extern __asm_import("set") char set_total;
extern __asm_import("set") char set_array[10];

extern __varcall __asm_import("set") __zp_reserve( 2,3 ) __zp(2) char get(__zp(3) char idx);
