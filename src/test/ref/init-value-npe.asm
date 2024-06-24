  // Commodore 64 PRG executable file
.file [name="init-value-npe.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(memset)
    // File Comments
// https://gitlab.com/camelot/kickc/-/issues/650
  // Global constants and variables

    // constants
  .label myscreen = $7000

    // variables

    // code segment
.segment Code
  // memset
// void memset(void *str)
memset: {

    // constants
  .label str = myscreen
  .label dst = str

    // variables

    // [0] *memset::dst#0 = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta dst
  // memset::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

