  .cpu _6502NoIllegals// Commodore 64 PRG executable file
.file [name="cpu-6502-addressing-modes.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests the different ASM addressing modes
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

    // asm { inx lda#$12 lda$12 lda$12,x ldx$12,y lda($12,x) lda($12),y lda$1234 lda$1234,x lda$1234,y beq!+ jmp($1234) !:  }
  inx
  lda #$12
  lda.z $12
  lda.z $12,x
  ldx.z $12,y
  lda ($12,x)
  lda ($12),y
  lda $1234
  lda $1234,x
  lda $1234,y
  beq !+
  jmp ($1234)
!:
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

