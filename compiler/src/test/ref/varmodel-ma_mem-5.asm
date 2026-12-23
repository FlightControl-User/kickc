  // Commodore 64 PRG executable file
.file [name="varmodel-ma_mem-5.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test memory model
// Demonstrates problem where post-increase on __ma memory variables is performed to early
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

    // [0] main::i = 0 -- vbum1=vbuc1 
  lda #0
  sta i
  // main::@1
__b1:
  // [1] SCREEN[main::i] = '*' -- pbuc1_derefidx_vbum1=vbuc2 
  lda #'*'
  ldy i
  sta SCREEN,y
  // [2] main::$1 = main::i -- vbuaa=vbum1 
  tya
  // [3] main::i = ++ main::i -- vbum1=_inc_vbum1 
  inc i
  // [4] if(main::$1<4) goto main::@1 -- vbuaa_lt_vbuc1_then_la1 
  cmp #4
  bcc __b1
  // main::@return
  // [5] return 
  rts
.segment Data
  i: .byte 0
}

    // File Data Internal or Ignore

