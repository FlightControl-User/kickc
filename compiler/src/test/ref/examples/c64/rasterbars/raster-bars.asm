  // Commodore 64 PRG executable file
.file [name="raster-bars.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
/// @file
/// Commodore 64 Registers and Constants
/// @file
/// The MOS 6526 Complex Interface Adapter (CIA)
///
/// http://archive.6502.org/datasheets/mos_6526_cia_recreated.pdf
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_MOS6569_VICII_RASTER = $12
  .label OFFSET_STRUCT_MOS6569_VICII_BG_COLOR = $21
  .label OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR = $20
  /// The VIC-II MOS 6567/6569
  .label VICII = $d000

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
  // [1] if(*((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER)!=$a) goto main::@1 -- _deref_pbuc1_neq_vbuc2_then_la1 
  lda #$a
  cmp VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER
  bne __b1
  // main::@2
__b2:
  // [2] if(*((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER)!=$b) goto main::@2 -- _deref_pbuc1_neq_vbuc2_then_la1 
  lda #$b
  cmp VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER
  bne __b2
  // [3] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [4] call raster
  jsr raster
  jmp __b1
}

    // code segment
.segment Code
  // raster
// void raster()
raster: {

    // constants

    // variables

    // asm { nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop  }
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
  // [6] raster::col#0 = *rastercols -- vbuaa=_deref_pbuc1 
  lda rastercols
  // [7] phi from raster to raster::@1 [phi:raster->raster::@1]
  // [7] phi raster::i#2 = 0 [phi:raster->raster::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [7] phi raster::col#2 = raster::col#0 [phi:raster->raster::@1#1] -- register_copy 
  // [7] phi from raster::@1 to raster::@1 [phi:raster::@1->raster::@1]
  // [7] phi raster::i#2 = raster::i#1 [phi:raster::@1->raster::@1#0] -- register_copy 
  // [7] phi raster::col#2 = raster::col#1 [phi:raster::@1->raster::@1#1] -- register_copy 
  // raster::@1
__b1:
  // [8] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BG_COLOR) = raster::col#2 -- _deref_pbuc1=vbuaa 
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_BG_COLOR
  // [9] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) = raster::col#2 -- _deref_pbuc1=vbuaa 
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR
  // [10] raster::i#1 = ++ raster::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [11] raster::col#1 = rastercols[raster::i#1] -- vbuaa=pbuc1_derefidx_vbuxx 
  lda rastercols,x
  // asm { nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop  }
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
  // [13] if(raster::col#1!=$ff) goto raster::@1 -- vbuaa_neq_vbuc1_then_la1 
  cmp #$ff
  bne __b1
  // raster::@return
  // [14] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  rastercols: .byte $b, 0, $b, $b, $c, $b, $c, $c, $f, $c, $f, $f, 1, $f, 1, 1, $f, 1, $f, $f, $c, $f, $c, $c, $b, $c, $b, $b, 0, $b, 0, $ff

