  // Commodore 64 PRG executable file
.file [name="multiply-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test compile-time and run-time multiplication
// Compile-time multiplication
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
  .const c1 = 4
  .const c3 = c1*(c1*2+1)

    // variables

    // [0] *SCREEN = main::c3#0 -- _deref_pbuc1=vbuc2 
  lda #c3
  sta SCREEN
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

