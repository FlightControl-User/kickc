// Test the stz instruction.

#pragma cpu(csg65ce02)

__export __zp volatile unsigned char vbuz1 = 0;
__export __mem __address(0xd020) volatile unsigned char vbum1 = 0;
__export __zp volatile signed char vbsz1 = 0;
__export __mem __address(0xd020) volatile signed char vbsm1 = 0;

__export __zp volatile unsigned int vwuz1 = 0;
__export __mem __address(0xd020) volatile unsigned int vwum1 = 0;
__export __zp volatile signed int vwsz1 = 0;
__export __mem __address(0xd020) volatile signed int vwsm1 = 0;

__export __zp volatile unsigned long vduz1 = 0;
__export __mem __address(0xd020) volatile unsigned long vdum1 = 0;
__export __zp volatile signed long vdsz1 = 0;
__export __mem __address(0xd020) volatile signed long vdsm1 = 0;


void main() {
//    vbuz1 = 0;
}

