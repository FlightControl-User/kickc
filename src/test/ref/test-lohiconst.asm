  // Commodore 64 PRG executable file
.file [name="test-lohiconst.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// PI in u[4.28] format
  // Global constants and variables

    // constants
  .label PI_u4f28 = $3243f6a9

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

    // [0] *main::SCREEN = byte3 PI_u4f28 -- _deref_pbuc1=vbuc2 
  lda #>PI_u4f28>>$10
  sta SCREEN
  // [1] *(main::SCREEN+1) = byte2 PI_u4f28 -- _deref_pbuc1=vbuc2 
  lda #<PI_u4f28>>$10
  sta SCREEN+1
  // [2] *(main::SCREEN+2) = byte1 PI_u4f28 -- _deref_pbuc1=vbuc2 
  lda #>PI_u4f28
  sta SCREEN+2
  // [3] *(main::SCREEN+3) = byte0 PI_u4f28 -- _deref_pbuc1=vbuc2 
  lda #<PI_u4f28
  sta SCREEN+3
  // main::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

