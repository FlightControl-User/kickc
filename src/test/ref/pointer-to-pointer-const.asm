  // Commodore 64 PRG executable file
.file [name="pointer-to-pointer-const.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrates const pointer to pointer
  // Global constants and variables

    // constants
  .label IRQ = $fffe

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *IRQ = (void *) 4099 -- _deref_qvoc1=pvoc2 
  lda #<$1003
  sta IRQ
  lda #>$1003
  sta IRQ+1
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

