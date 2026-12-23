  // Commodore 64 PRG executable file
.file [name="struct-30.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct with MemberUnwind behavior - array member and local initializer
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
  .const point1_x = 2

    // variables

    // [0] *main::point1_initials = memcpy(*(&$0), char, 3) -- _deref_pbuc1=_deref_qbuc2_memcpy_vbuc3 
  ldy #3
!:
  lda __0-1,y
  sta point1_initials-1,y
  dey
  bne !-
  // [1] *SCREEN = main::point1_x -- _deref_pbuc1=vbuc2 
  lda #point1_x
  sta SCREEN
  // [2] *(SCREEN+1) = *main::point1_initials -- _deref_pbuc1=_deref_pbuc2 
  lda point1_initials
  sta SCREEN+1
  // [3] *(SCREEN+2) = *(main::point1_initials+1) -- _deref_pbuc1=_deref_pbuc2 
  lda point1_initials+1
  sta SCREEN+2
  // main::@return
  // [4] return 
  rts
.segment Data
  point1_initials: .fill 3, 0
}

    // File Data Internal or Ignore
.segment Data
  __0: .text "jg"
  .byte 0

