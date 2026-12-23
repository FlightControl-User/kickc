  // Commodore 64 PRG executable file
.file [name="cast-precedence-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests that casting inside constants in the output handles precedence between cast and + correctly - should generate the following KA-expression ($ff & sumw>>1)+1
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const min = $a
  .const max = $c8
  .const sumw = min+max
  .const sumb = min+max
  .const midw = (sumw>>1)+1
  .const midb = (sumb>>1)+1
  .label SCREEN = $400
  .label BG_COLOR = $d021

    // variables

    // [0] *main::SCREEN = main::midw#0 -- _deref_pbuc1=vbuc2 
  lda #midw
  sta SCREEN
  // [1] *(main::SCREEN+1) = main::midb#0 -- _deref_pbuc1=vbuc2 
  lda #midb
  sta SCREEN+1
  // [2] if(*main::SCREEN==*(main::SCREEN+1)) goto main::@1 -- _deref_pbuc1_eq__deref_pbuc2_then_la1 
  lda SCREEN
  cmp SCREEN+1
  beq __b1
  // main::@2
  // [3] *main::BG_COLOR = 2 -- _deref_pbuc1=vbuc2 
  lda #2
  sta BG_COLOR
  // main::@return
  // [4] return 
  rts
  // main::@1
__b1:
  // [5] *main::BG_COLOR = 5 -- _deref_pbuc1=vbuc2 
  lda #5
  sta BG_COLOR
  rts
}

    // File Data Internal or Ignore

