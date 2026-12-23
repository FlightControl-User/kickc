  // Commodore 64 PRG executable file
.file [name="incd020-2.prg", type="prg", segments="Program"]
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

    // main::@1
__b1:
  // [1] *((char *) 53280) = ++ *((char *) 53280) -- _deref_pbuc1=_inc__deref_pbuc1 
  inc $d020
  // [2] if(*((char *) 53280)<$ff) goto main::@1 -- _deref_pbuc1_lt_vbuc2_then_la1 
  lda $d020
  cmp #$ff
  bcc __b1
  // main::@return
  // [3] return 
  rts
}

    // File Data Internal or Ignore

