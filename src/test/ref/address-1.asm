  // Commodore 64 PRG executable file
.file [name="address-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test that address vars are turned into load/store and located at hardcoded addresses
// Hard-coded zero-page address - local variable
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

  .label i = 3
    // [0] main::i = 3 -- vbuz1=vbuc1 
  lda #3
  sta.z i
  // main::@1
__b1:
  // [1] if(main::i<7) goto main::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z i
  cmp #7
  bcc __b2
  // main::@return
  // [2] return 
  rts
  // main::@2
__b2:
  // [3] SCREEN[main::i] = main::i -- pbuc1_derefidx_vbuz1=vbuz1 
  ldy.z i
  tya
  sta SCREEN,y
  // [4] main::i = ++ main::i -- vbuz1=_inc_vbuz1 
  inc.z i
  jmp __b1
}

    // File Data Internal or Ignore

