  // Commodore 64 PRG executable file
.file [name="global-pc-multiple.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$2000]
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
  // [1] if(*RASTER<$1e) goto main::@2 -- _deref_pbuc1_lt_vbuc2_then_la1 
  lda RASTER
  cmp #$1e
  bcc __b2
  // main::@3
  // [2] *BG_COLOR = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta BG_COLOR
  jmp __b1
  // [3] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
__b2:
  // [4] call incScreen
  jsr incScreen
  jmp __b1
}

    // code segment
.segment Code
  // incScreen
// void incScreen()
incScreen: {

    // constants

    // variables

    // [5] *BG_COLOR = *RASTER -- _deref_pbuc1=_deref_pbuc2 
  lda RASTER
  sta BG_COLOR
  // incScreen::@return
  // [6] return 
  rts
}

    // File Data Internal or Ignore

