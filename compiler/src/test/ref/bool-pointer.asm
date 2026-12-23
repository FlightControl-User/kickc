  // Commodore 64 PRG executable file
.file [name="bool-pointer.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests a pointer to a boolean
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

    // [0] *((bool *) 1024) = true -- _deref_pboc1=vboc2 
  lda #1
  sta $400
  // [1] *((bool *) 1024+1) = false -- _deref_pboc1=vboc2 
  lda #0
  sta $400+1
  // [2] *((bool *) 1024+2) = true -- _deref_pboc1=vboc2 
  lda #1
  sta $400+2
  // [3] if(*((bool *) 1024+2)) goto main::@1 -- _deref_pboc1_then_la1 
  cmp #0
  bne __b1
  rts
  // main::@1
__b1:
  // [4] *((bool *) 1024+3) = true -- _deref_pboc1=vboc2 
  lda #1
  sta $400+3
  // main::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore

