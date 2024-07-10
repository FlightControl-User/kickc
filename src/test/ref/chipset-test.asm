  // Commodore 64 PRG executable file
.file [name="chipset-test.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test ATARI chipset variations
// Pointer to struct versus MAcro pointer to struct
  // Global constants and variables

    // constants
  .label PIA2 = $d300

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *((char *)(struct __pia *) 54016) = 7 -- _deref_pbuc1=vbuc2 
  lda #7
  sta $d300
  // [1] *((char *)PIA2) = 7 -- _deref_pbuc1=vbuc2 
  sta PIA2
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

