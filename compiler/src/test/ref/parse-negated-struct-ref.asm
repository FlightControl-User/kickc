  // Commodore 64 PRG executable file
.file [name="parse-negated-struct-ref.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test parsing a negated struct reference - which causes problems with the ASMREL labels !a++
// https://gitlab.com/camelot/kickc/issues/266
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
  .label a = aa

    // variables

    // [0] if(0!=*((char *)main::a)) goto main::@1 -- 0_neq__deref_pbuc1_then_la1 
  lda a
  bne !a+
  // main::@2
  // [1] *main::SCREEN = 'a' -- _deref_pbuc1=vbuc2 
  lda #'a'
  sta SCREEN
  // main::@1
  // asm { jmp!a+ !a:  }
  // ASMREL labels
  jmp !a+
!a:
  // main::@return
  // [3] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  aa: .byte 1

