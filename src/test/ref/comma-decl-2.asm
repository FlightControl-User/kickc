  // Commodore 64 PRG executable file
.file [name="comma-decl-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests comma-separated declarations with different array-ness
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const b = 0
  .const d = 0
  .label SCREEN = $400

    // variables

    // [0] *main::SCREEN = main::b -- _deref_pbuc1=vbuc2 
  lda #b
  sta SCREEN
  // [1] *(main::SCREEN+1) = *main::c -- _deref_pbuc1=_deref_pbuc2 
  lda c
  sta SCREEN+1
  // [2] *(main::SCREEN+2) = main::d -- _deref_pbuc1=vbuc2 
  lda #d
  sta SCREEN+2
  // main::@return
  // [3] return 
  rts
.segment Data
  c: .fill 3, 0
}

    // File Data Internal or Ignore

