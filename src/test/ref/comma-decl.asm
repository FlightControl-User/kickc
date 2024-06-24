  // Commodore 64 PRG executable file
.file [name="comma-decl.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests comma-separated declarations
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const b = 'c'
  .const c = b+1
  .const d = c+1
  .label SCREEN = $400

    // variables

    // [0] *main::SCREEN = main::b -- _deref_pbuc1=vbuc2 
  lda #b
  sta SCREEN
  // [1] *(main::SCREEN+1) = main::c#0 -- _deref_pbuc1=vbuc2 
  lda #c
  sta SCREEN+1
  // [2] *(main::SCREEN+2) = main::d#0 -- _deref_pbuc1=vbuc2 
  lda #d
  sta SCREEN+2
  // main::@return
  // [3] return 
  rts
}

    // File Data Internal or Ignore

