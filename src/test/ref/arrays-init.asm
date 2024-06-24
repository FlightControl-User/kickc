  // Commodore 64 PRG executable file
.file [name="arrays-init.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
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

    // [0] *b = 'c' -- _deref_pbuc1=vbuc2 
  lda #'c'
  sta b
  // [1] *SCREEN = *b -- _deref_pbuc1=_deref_pbuc2 
  sta SCREEN
  // [2] *(SCREEN+1) = *(c+1) -- _deref_pbuc1=_deref_pbuc2 
  lda c+1
  sta SCREEN+1
  // [3] *(SCREEN+2) = *(d+2) -- _deref_pbuc1=_deref_pbuc2 
  lda d+2
  sta SCREEN+2
  // main::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  b: .fill 3, 0
.segment Data
  c: .byte 'c', 'm', 'l'
.segment Data
  d: .text "cml"

