  // Commodore 64 PRG executable file
.file [name="asm-culling-jmp.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Example of inline ASM where a JMP is erronously culled during compilation
// https://gitlab.com/camelot/kickc/issues/302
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

    // asm { jmpqwe .byte0,25,51,76,102,128,153,179,204,230 qwe: lda#50  }
  jmp qwe
  .byte 0, $19, $33, $4c, $66, $80, $99, $b3, $cc, $e6
qwe:
  lda #$32
  // [1] *((char *) 1024) = 'c' -- _deref_pbuc1=vbuc2 
  lda #'c'
  sta $400
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

