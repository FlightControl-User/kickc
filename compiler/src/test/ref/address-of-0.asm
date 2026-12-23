  // Commodore 64 PRG executable file
.file [name="address-of-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test address-of - use the pointer to get the value
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400
  .label bp = b

    // variables

  .label b = 2
    // [0] main::b = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z b
  // main::@1
__b1:
  // [1] main::c#0 = *main::bp + 1 -- vbuaa=_deref_pbuc1_plus_1 
  lda.z bp
  clc
  adc #1
  // [2] main::SCREEN[main::b] = main::c#0 -- pbuc1_derefidx_vbuz1=vbuaa 
  ldy.z b
  sta SCREEN,y
  // [3] main::b = ++ main::b -- vbuz1=_inc_vbuz1 
  inc.z b
  // [4] if(main::b!=$b) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #$b
  cmp.z b
  bne __b1
  // main::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore

