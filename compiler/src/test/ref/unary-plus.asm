  // Commodore 64 PRG executable file
.file [name="unary-plus.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test unary plus
  // Global constants and variables

    // constants
  .label SIZEOF_INT = 2

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const i = 3
  .const j = 3
  .label SCREEN = $400
  .label SCREEN2 = $428

    // variables

    // [0] *main::SCREEN = main::i -- _deref_pbuc1=vbuc2 
  lda #i
  sta SCREEN
  // [1] *(main::SCREEN+1) = +3 -- _deref_pbuc1=vbuc2 
  lda #3
  sta SCREEN+1
  // [2] *main::SCREEN2 = main::j -- _deref_pwsc1=vwsc2 
  lda #<j
  sta SCREEN2
  lda #>j
  sta SCREEN2+1
  // [3] *(main::SCREEN2+1*SIZEOF_INT) = (signed char)+3 -- _deref_pwsc1=vbsc2 
  lda #<3
  sta SCREEN2+1*SIZEOF_INT
  lda #>3
  sta SCREEN2+1*SIZEOF_INT+1
  // main::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

