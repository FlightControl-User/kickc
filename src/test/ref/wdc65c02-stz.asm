// Test declaring a variable as at a hard-coded address
// Changing border color using an __address variable
.cpu _65c02
  // Commodore 64 PRG executable file
.file [name="wdc65c02-stz.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
  .label vbuz1 = 2
  .label vbum1 = $d020
  .label vbsz1 = 3
  .label vbsm1 = $d020
  .label vwuz1 = 4
  .label vwum1 = $d020
  .label vwsz1 = 6
  .label vwsm1 = $d020
  .label vduz1 = 8
  .label vdum1 = $d020
  .label vdsz1 = $c
  .label vdsm1 = $d020
.segment Code
__start: {
    // __export __zp volatile unsigned char vbuz1 = 0
    stz.z vbuz1
    // __export __mem __address(0xd020) volatile unsigned char vbum1 = 0
    stz vbum1
    // __export __zp volatile signed char vbsz1 = 0
    stz.z vbsz1
    // __export __mem __address(0xd020) volatile signed char vbsm1 = 0
    stz vbsm1
    // __export __zp volatile unsigned int vwuz1 = 0
    stz.z vwuz1
    stz.z vwuz1+1
    // __export __mem __address(0xd020) volatile unsigned int vwum1 = 0
    stz vwum1
    stz vwum1+1
    // __export __zp volatile signed int vwsz1 = 0
    stz.z vwsz1
    stz.z vwsz1+1
    // __export __mem __address(0xd020) volatile signed int vwsm1 = 0
    stz vwsm1
    stz vwsm1+1
    // __export __zp volatile unsigned long vduz1 = 0
    stz.z vduz1
    stz.z vduz1+1
    stz.z vduz1+1
    stz.z vduz1+1
    // __export __mem __address(0xd020) volatile unsigned long vdum1 = 0
    stz vdum1
    stz vdum1+1
    stz vdum1+1
    stz vdum1+1
    // __export __zp volatile signed long vdsz1 = 0
    stz.z vdsz1
    stz.z vdsz1+1
    stz.z vdsz1+2
    stz.z vdsz1+3
    // __export __mem __address(0xd020) volatile signed long vdsm1 = 0
    stz vdsm1
    stz vdsm1+1
    stz vdsm1+2
    stz vdsm1+3
    jsr main
    rts
}
main: {
    rts
}
