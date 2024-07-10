  // Commodore 64 PRG executable file
.file [name="global-pc.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$1000]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test setting the program PC through a #pc directive
  // Global constants and variables

    // constants
  .label BG_COLOR = $d021
  .label RASTER = $d012

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // asm { sei  }
  sei
  // main::@1
__b1:
  // [1] main::col#0 = *RASTER -- vbuaa=_deref_pbuc1 
  lda RASTER
  // [2] *BG_COLOR = main::col#0 -- _deref_pbuc1=vbuaa 
  sta BG_COLOR
  jmp __b1
}

    // File Data Internal or Ignore

