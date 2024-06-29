  // Commodore 64 PRG executable file
.file [name="inline-asm-uses-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrates inline ASM using a variable (res)
  // Global constants and variables

    // constants
  .label CHKIN = $1000
  .label GETIN = $1003
  .label CLRCHN = $1006

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $1009

    // variables

    // [0] fgetc::channel = 7 -- vbuz1=vbuc1 
  lda #7
  sta.z fgetc.channel
  // [1] call fgetc
  jsr fgetc
  // [2] fgetc::return#0 = fgetc::return#2
  // main::@1
  // [3] main::x#0 = fgetc::return#0
  // [4] *main::SCREEN = main::x#0 -- _deref_pbuc1=vbuaa 
  sta SCREEN
  // main::@return
  // [5] return 
  rts
}

    // code segment
.segment Code
  // fgetc
// __register(A) char fgetc(__zp(3) volatile char channel)
fgetc: {

    // constants

    // variables

  .label channel = 2
  .label ret = 3
    // [6] fgetc::ret = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z ret
  // asm { ldxchannel jsrCHKIN jsrGETIN staret jsrCLRCHN  }
  ldx channel
  jsr CHKIN
  jsr GETIN
  sta ret
  jsr CLRCHN
  // [8] fgetc::return#1 = fgetc::ret -- vbuaa=vbuz1 
  lda.z ret
  // fgetc::@return
  // [9] fgetc::return#2 = fgetc::return#1
  // [10] return 
  rts
}

    // File Data Internal or Ignore

