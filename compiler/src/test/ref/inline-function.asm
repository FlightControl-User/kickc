  // Commodore 64 PRG executable file
.file [name="inline-function.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test inline function
// Splits screen so upper half is lower case and lower half lower case
  // Global constants and variables

    // constants
  .label RASTER = $d012
  .label D018 = $d018
  .label BG_COLOR = $d021
  .label screen = $400
  .label charset1 = $1000
  .label charset2 = $1800

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const toD0181_return = screen/$40|charset1/$400
  .const toD0182_return = screen/$40|charset2/$400

    // variables

    // asm { sei  }
  sei
  // main::@1
__b1:
  // [1] if(*RASTER!=$ff) goto main::@1 -- _deref_pbuc1_neq_vbuc2_then_la1 
  lda #$ff
  cmp RASTER
  bne __b1
  // [2] phi from main::@1 to main::toD0181 [phi:main::@1->main::toD0181]
  // main::toD0181
  // main::@3
  // [3] *D018 = main::toD0181_return#0 -- _deref_pbuc1=vbuc2 
  lda #toD0181_return
  sta D018
  // [4] *BG_COLOR = 6 -- _deref_pbuc1=vbuc2 
  lda #6
  sta BG_COLOR
  // main::@2
__b2:
  // [5] if(*RASTER!=$62) goto main::@2 -- _deref_pbuc1_neq_vbuc2_then_la1 
  lda #$62
  cmp RASTER
  bne __b2
  // [6] phi from main::@2 to main::toD0182 [phi:main::@2->main::toD0182]
  // main::toD0182
  // main::@4
  // [7] *D018 = main::toD0182_return#0 -- _deref_pbuc1=vbuc2 
  lda #toD0182_return
  sta D018
  // [8] *BG_COLOR = $b -- _deref_pbuc1=vbuc2 
  lda #$b
  sta BG_COLOR
  jmp __b1
}

    // File Data Internal or Ignore

