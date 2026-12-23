  // Commodore 64 PRG executable file
.file [name="missing-instruction.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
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

  .label test = 2
    // [0] main::test = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z test
  // asm { stytest,x  }
  sty.z test,x
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

