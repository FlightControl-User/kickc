  // Commodore 64 PRG executable file
.file [name="inline-asm-refout.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Illustrates how inline assembler can reference data from the outside program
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

    // variables

    // [0] *(main::SCREEN+$28) = *table -- _deref_pbuc1=_deref_pbuc2 
  lda table
  sta SCREEN+$28
  // asm { ldx#0 !: ldatable,x staSCREEN+1,x inx cpx#4 bne!-  }
  ldx #0
!:
  lda table,x
  sta SCREEN+1,x
  inx
  cpx #4
  bne !-
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  table: .text "cml!"

