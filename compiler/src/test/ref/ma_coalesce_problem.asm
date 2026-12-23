  // Commodore 64 PRG executable file
.file [name="ma_coalesce_problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrates problem with __ma coalescing
// c1a is erroneously zp-coalesced with c1A
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // main::@1
__b1:
  // [1] main::c1a = c1A -- vbum1=vbum2 
  lda c1A
  sta c1a
  // [2] main::i = 0 -- vbum1=vbuc1 
  lda #0
  sta i
  // main::@2
__b2:
  // [3] if(main::i<$28) goto main::@3 -- vbum1_lt_vbuc1_then_la1 
  lda i
  cmp #$28
  bcc __b3
  // main::@4
  // [4] c1A = c1A + 3 -- vbum1=vbum1_plus_vbuc1 
  lax c1A
  axs #-[3]
  stx c1A
  jmp __b1
  // main::@3
__b3:
  // [5] SCREEN[main::i] = SINTABLE[main::c1a] -- pbuc1_derefidx_vbum1=pbuc2_derefidx_vbum2 
  ldy c1a
  lda SINTABLE,y
  ldy i
  sta SCREEN,y
  // [6] main::c1a = main::c1a + 4 -- vbum1=vbum1_plus_vbuc1 
  lax c1a
  axs #-[4]
  stx c1a
  // [7] main::i = ++ main::i -- vbum1=_inc_vbum1 
  inc i
  jmp __b2
.segment Data
  c1a: .byte 0
.segment Data
  i: .byte 0
}

    // File Data Internal or Ignore
.segment Data
  .align $100
SINTABLE:
.for(var i=0;i<$100;i++)
        .byte round(127.5+127.5*sin(2*PI*i/256))

.segment Data
  // Plasma state variables
  c1A: .byte 0

