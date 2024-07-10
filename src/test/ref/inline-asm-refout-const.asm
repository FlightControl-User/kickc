  // Commodore 64 PRG executable file
.file [name="inline-asm-refout-const.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Illustrates how inline assembler can reference data from the outside program without the data being optimized away as unused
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

    // asm { ldx#0 !: ldatable,x staSCREEN+1,x inx cpx#4 bne!-  }
  ldx #0
!:
  lda table,x
  sta SCREEN+1,x
  inx
  cpx #4
  bne !-
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  table: .text "cml!"

