  // Commodore 64 PRG executable file
.file [name="emptyblock-error.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(mode)
    // File Comments
// Error cleaning up unused blocks
  // Global constants and variables

    // constants
  .label B = $1000

    // variables

    // code segment
.segment Code
  // mode
// void mode()
mode: {

    // constants

    // variables

    // mode::@1
__b1:
  // [1] if(*B!=0) goto mode::@1 -- _deref_pbuc1_neq_0_then_la1 
  lda B
  bne __b1
  // [2] phi from mode::@1 to mode::@2 [phi:mode::@1->mode::@2]
  // mode::@2
  jmp __b1
}

    // File Data Internal or Ignore

