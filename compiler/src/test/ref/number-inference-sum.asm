  // Commodore 64 PRG executable file
.file [name="number-inference-sum.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test inference of number types using a long sum
// Currently fails - because the compiler does not handle byte+byte correctly (not truncating the result to 8 bits)
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const RED = 2
  .const b1 = $fa
  .const b2 = b1+$fa
  .const w = b2+1
  .label screen = $400
  .label BG_COLOR = $d020

    // variables

    // [0] *main::screen = main::w#0 -- _deref_pwuc1=vwuc2 
  lda #<w
  sta screen
  lda #>w
  sta screen+1
  // main::@1
  // [1] *main::BG_COLOR = main::RED -- _deref_pbuc1=vbuc2 
  lda #RED
  sta BG_COLOR
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

