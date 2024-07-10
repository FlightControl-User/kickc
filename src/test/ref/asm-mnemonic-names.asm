  // Commodore 64 PRG executable file
.file [name="asm-mnemonic-names.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test using an ASM mnemonic as a C symbol names
// Works if the C-lexer and the ASM-lexer are separated properly
  // Global constants and variables

    // constants
  .label lda = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label jmp = 1

    // variables

    // [0] *lda = main::jmp -- _deref_pbuc1=vbuc2 
  lda #jmp
  sta lda
  // [1] call bne
  jsr bne
  // main::@1
  // asm { ldaa jmpa bnea a:  }
  // Inline asm using the mnemonics
  lda a
  rts
a:
  // main::@return
  // [3] return 
  rts
}

    // code segment
.segment Code
  // bne
// void bne(char jsr)
bne: {

    // constants

    // variables

    // [4] *(lda+1) = main::jmp -- _deref_pbuc1=vbuc2 
  lda #main.jmp
  sta lda+1
  // bne::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore

