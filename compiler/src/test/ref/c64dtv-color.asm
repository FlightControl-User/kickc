  // Commodore 64 PRG executable file
.file [name="c64dtv-color.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test C64DTV v2 256-colors and the 16-color redefinable palette
  // Global constants and variables

    // constants
  .label DTV_FEATURE_ENABLE = 1
  .label DTV_BORDER_OFF = 2
  .label DTV_HIGHCOLOR = 4
  .label DTV_BADLINE_OFF = $20
  /// $D012 RASTER Raster counter
  .label RASTER = $d012
  /// $D021 Background Color 0
  .label BG_COLOR = $d021
  /// Feature enables or disables the extra C64 DTV features
  .label DTV_FEATURE = $d03f
  /// Controls the graphics modes of the C64 DTV
  .label DTV_CONTROL = $d03c
  /// Defines colors for the 16 first colors ($00-$0f)
  .label DTV_PALETTE = $d200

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
  // [1] *DTV_FEATURE = DTV_FEATURE_ENABLE -- _deref_pbuc1=vbuc2 
  lda #DTV_FEATURE_ENABLE
  sta DTV_FEATURE
  // [2] *DTV_CONTROL = DTV_HIGHCOLOR|DTV_BORDER_OFF|DTV_BADLINE_OFF -- _deref_pbuc1=vbuc2 
  lda #DTV_HIGHCOLOR|DTV_BORDER_OFF|DTV_BADLINE_OFF
  sta DTV_CONTROL
  // main::@1
__b1:
  // [3] if(*RASTER!=$40) goto main::@1 -- _deref_pbuc1_neq_vbuc2_then_la1 
  lda #$40
  cmp RASTER
  bne __b1
  // main::@2
  // [4] *BG_COLOR = 0 -- _deref_pbuc1=vbuc2 
  // Create rasterbars
  lda #0
  sta BG_COLOR
  // [5] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // [5] phi main::r#2 = $31 [phi:main::@2->main::@3#0] -- vbuxx=vbuc1 
  ldx #$31
  // [5] phi from main::@3 to main::@3 [phi:main::@3->main::@3]
  // [5] phi main::r#2 = main::r#1 [phi:main::@3->main::@3#0] -- register_copy 
  // main::@3
__b3:
  // asm { nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop  }
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  // [7] *BG_COLOR = ++ *BG_COLOR -- _deref_pbuc1=_inc__deref_pbuc1 
  inc BG_COLOR
  // [8] main::r#1 = ++ main::r#2 -- vbuxx=_inc_vbuxx 
  inx
  // [9] if(main::r#1!=0) goto main::@3 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b3
  // [10] phi from main::@3 to main::@4 [phi:main::@3->main::@4]
  // [10] phi main::c#2 = 0 [phi:main::@3->main::@4#0] -- vbuxx=vbuc1 
  ldx #0
// Rotate palette
  // [10] phi from main::@4 to main::@4 [phi:main::@4->main::@4]
  // [10] phi main::c#2 = main::c#1 [phi:main::@4->main::@4#0] -- register_copy 
  // main::@4
__b4:
  // [11] DTV_PALETTE[main::c#2] = main::palette[main::c#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda palette,x
  sta DTV_PALETTE,x
  // [12] main::palette[main::c#2] = ++ main::palette[main::c#2] -- pbuc1_derefidx_vbuxx=_inc_pbuc1_derefidx_vbuxx 
  inc palette,x
  // [13] main::c#1 = ++ main::c#2 -- vbuxx=_inc_vbuxx 
  inx
  // [14] if(main::c#1!=$10) goto main::@4 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$10
  bne __b4
  jmp __b1
.segment Data
  palette: .byte 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, $a, $b, $c, $d, $e, $f
}

    // File Data Internal or Ignore

