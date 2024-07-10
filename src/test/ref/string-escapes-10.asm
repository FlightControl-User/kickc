  // Commodore 64 PRG executable file
.file [name="string-escapes-10.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test octal escapes in chars
  // Global constants and variables

    // constants
  .label MSG1 = 'a'
  .label MSG2 = 'b'
  .label MSG3 = 'c'
  .label MSG4 = '\$ff'
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *SCREEN = MSG1 -- _deref_pbuc1=vbuc2 
  lda #MSG1
  sta SCREEN
  // [1] *(SCREEN+1) = MSG2 -- _deref_pbuc1=vbuc2 
  lda #MSG2
  sta SCREEN+1
  // [2] *(SCREEN+2) = MSG3 -- _deref_pbuc1=vbuc2 
  lda #MSG3
  sta SCREEN+2
  // [3] *(SCREEN+3) = MSG4 -- _deref_pbuc1=vbuc2 
  lda #MSG4
  sta SCREEN+3
  // main::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

