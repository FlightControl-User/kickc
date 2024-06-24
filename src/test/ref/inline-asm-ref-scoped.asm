  // Commodore 64 PRG executable file
.file [name="inline-asm-ref-scoped.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests that references to labels in other scopes is possible from inline ASM
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // asm { lda#'c' stasub.ll+1  }
  lda #'c'
  sta sub.ll+1
  // [1] call sub
  jsr sub
  // main::@return
  // [2] return 
  rts
}

    // code segment
.segment Code
  // sub
// void sub()
sub: {

    // constants

    // variables

    // asm { ll: lda#0 sta$400  }
ll:
  lda #0
  sta $400
  // sub::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

