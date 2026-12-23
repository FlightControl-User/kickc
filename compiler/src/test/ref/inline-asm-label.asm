  // Commodore 64 PRG executable file
.file [name="inline-asm-label.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Illustrates how inline assembler use internal labels and external references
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

    // variables

    // asm { ldx#0 nxt: ldatable,x staSCREEN+1,x inx cpx#4 bnenxt  }
  ldx #0
nxt:
  lda table,x
  sta SCREEN+1,x
  inx
  cpx #4
  bne nxt
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  table: .text "cml!"
  .byte 0

