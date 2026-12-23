  // Commodore 64 PRG executable file
.file [name="struct-47.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// https://gitlab.com/camelot/kickc/-/issues/588
// Struct offset calculation is ignoring the high byte
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT___OS_DCB = $100
  .label OFFSET_STRUCT___DCB_DUNIT = 1

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *((char *)(struct __dcb *)(struct __os *) 0+OFFSET_STRUCT___OS_DCB) = 1 -- _deref_pbuc1=vbuc2 
  lda #1
  sta 0+OFFSET_STRUCT___OS_DCB
  // [1] *((char *)(struct __dcb *)(struct __os *) 0+OFFSET_STRUCT___OS_DCB+OFFSET_STRUCT___DCB_DUNIT) = 2 -- _deref_pbuc1=vbuc2 
  lda #2
  sta 0+OFFSET_STRUCT___OS_DCB+OFFSET_STRUCT___DCB_DUNIT
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

