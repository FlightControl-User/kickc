  // Commodore 64 PRG executable file
.file [name="problem-struct-inline-parameter-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(print)
    // File Comments
// Illustrates problem with passing an inline struct value as a parameter
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // print
// void print(char c, char fmt_prefix, char fmt_postfix)
print: {

    // constants
  .const c = 'c'
  .const fmt_prefix = '-'
  .const fmt_postfix = '-'

    // variables

    // [0] *SCREEN = print::fmt_prefix#0 -- _deref_pbuc1=vbuc2 
  lda #fmt_prefix
  sta SCREEN
  // [1] *(SCREEN+1) = print::c#0 -- _deref_pbuc1=vbuc2 
  lda #c
  sta SCREEN+1
  // [2] *(SCREEN+2) = print::fmt_postfix#0 -- _deref_pbuc1=vbuc2 
  lda #fmt_postfix
  sta SCREEN+2
  // print::@return
  // [3] return 
  rts
}

    // File Data Internal or Ignore

