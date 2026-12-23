  // Commodore 64 PRG executable file
.file [name="declared-memory-var-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test declaring a variable as "memory", meaning it will be stored in memory and accessed through an implicit pointer (using load/store)
// Test a memory variable struct value
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_FOO_THING2 = 1

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400
  .label barp = bar

    // variables

    // [0] *main::SCREEN = *((char *)main::barp) -- _deref_pbuc1=_deref_pbuc2 
  lda barp
  sta SCREEN
  // [1] *(main::SCREEN+1) = *((char *)main::barp+OFFSET_STRUCT_FOO_THING2) -- _deref_pbuc1=_deref_pbuc2 
  lda barp+OFFSET_STRUCT_FOO_THING2
  sta SCREEN+1
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  bar: .byte 'a', 'b'

