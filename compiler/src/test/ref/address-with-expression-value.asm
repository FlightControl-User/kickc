  // Commodore 64 PRG executable file
.file [name="address-with-expression-value.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test declaring an address as expression
  // Global constants and variables

    // constants
  .label var1 = $800
  .label var2 = $900
  // The screen
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *SCREEN = *DATA -- _deref_pbuc1=_deref_pbuc2 
  lda DATA
  sta SCREEN
  // main::@return
  // [1] return 
  rts
}

  // File Data Internal or Ignore
.segment Data
.pc = var1+var2 "DATA"
  // Data to be put on the screen
  DATA: .fill $3e8, 0

