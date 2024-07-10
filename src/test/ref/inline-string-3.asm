  // Commodore 64 PRG executable file
.file [name="inline-string-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test assigning address of inline string to pointer
// The result should be an labelled .text in the ASM
// Erroneously tries to inline the string completely leading to a CompileError
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label PTR = $9ffe
  .label SCREEN = $400

    // variables

  .label ptr = 2
    // [0] *main::PTR = byte0 main::STRING -- _deref_pbuc1=vbuc2 
  lda #<STRING
  sta PTR
  // [1] *(main::PTR+1) = byte1 main::STRING -- _deref_pbuc1=vbuc2 
  lda #>STRING
  sta PTR+1
  // [2] main::ptr#0 = *(main::PTR+1) w= *main::PTR -- vwuz1=_deref_pbuc1_word__deref_pbuc2 
  sta.z ptr+1
  lda PTR
  sta.z ptr
  // [3] *main::SCREEN = *((char *)main::ptr#0) -- _deref_pbuc1=_deref_pbuz1 
  ldy #0
  lda (ptr),y
  sta SCREEN
  // main::@return
  // [4] return 
  rts
.segment Data
  STRING: .text "camelot"
}

    // File Data Internal or Ignore

