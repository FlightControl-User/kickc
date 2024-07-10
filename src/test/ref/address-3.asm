  // Commodore 64 PRG executable file
.file [name="address-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test that address vars are turned into load/store and located at hardcoded addresses
// Hard-coded mainmem address - local variable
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
  .label i = $2000

    // [0] main::i = 3 -- vbum1=vbuc1 
  lda #3
  sta i
  // main::@1
__b1:
  // [1] if(main::i<7) goto main::@2 -- vbum1_lt_vbuc1_then_la1 
  lda i
  cmp #7
  bcc __b2
  // main::@return
  // [2] return 
  rts
  // main::@2
__b2:
  // [3] SCREEN[main::i] = main::i -- pbuc1_derefidx_vbum1=vbum1 
  ldy i
  tya
  sta SCREEN,y
  // [4] main::i = ++ main::i -- vbum1=_inc_vbum1 
  inc i
  jmp __b1
}

    // File Data Internal or Ignore

