  // Commodore 64 PRG executable file
.file [name="address-9.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test declaring an integer array variable as at a hard-coded address
  // Global constants and variables

    // constants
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

    // [0] *SCREEN = *DATA -- _deref_pwsc1=_deref_pwsc2 
  lda DATA
  sta SCREEN
  lda DATA+1
  sta SCREEN+1
  // main::@return
  // [1] return 
  rts
}

  // File Data Internal or Ignore
.segment Data
.pc = $1000 "DATA"
  // Data to be put on the screen
  DATA: .fill 2*$3e8, 0

