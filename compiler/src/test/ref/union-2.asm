  // Commodore 64 PRG executable file
.file [name="union-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal union with C-Standard behavior - union nested inside struct
  // Global constants and variables

    // constants
  .label WORD = 1
  .label OFFSET_STRUCT_JIG_DATA = 1
  .label SIZEOF_STRUCT_JIG = 3
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *((char *)&jig) = WORD -- _deref_pbuc1=vbuc2 
  lda #WORD
  sta jig
  // [1] *((unsigned int *)(union Data *)&jig+OFFSET_STRUCT_JIG_DATA) = $1234 -- _deref_pwuc1=vwuc2 
  lda #<$1234
  sta jig+OFFSET_STRUCT_JIG_DATA
  lda #>$1234
  sta jig+OFFSET_STRUCT_JIG_DATA+1
  // [2] *SCREEN = *((char *)&jig) -- _deref_pbuc1=_deref_pbuc2 
  lda jig
  sta SCREEN
  // [3] *(SCREEN+1) = *((char *)(union Data *)&jig+OFFSET_STRUCT_JIG_DATA) -- _deref_pbuc1=_deref_pbuc2 
  lda jig+OFFSET_STRUCT_JIG_DATA
  sta SCREEN+1
  // main::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  jig: .fill SIZEOF_STRUCT_JIG, 0

