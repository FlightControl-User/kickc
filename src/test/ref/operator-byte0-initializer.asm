  // Commodore 64 PRG executable file
.file [name="operator-byte0-initializer.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test operator BYTE0() / BYTE1() in initializers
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

    // variables

    // [0] *main::SCREEN = *VALS -- _deref_pbuc1=_deref_pbuc2 
  lda VALS
  sta SCREEN
  // [1] *(main::SCREEN+1) = *(VALS+1) -- _deref_pbuc1=_deref_pbuc2 
  lda VALS+1
  sta SCREEN+1
  // [2] *(main::SCREEN+2) = *(VALS+2) -- _deref_pbuc1=_deref_pbuc2 
  lda VALS+2
  sta SCREEN+2
  // [3] *(main::SCREEN+3) = *(VALS+3) -- _deref_pbuc1=_deref_pbuc2 
  lda VALS+3
  sta SCREEN+3
  // main::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  VALS: .byte <$756b5b3, >$756b5b3, <$756b5b3>>$10, >$756b5b3>>$10

