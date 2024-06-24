  // Commodore 64 PRG executable file
.file [name="index-sizeof-reuse-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test that the multiplication of a idx*sizeof(element) is reused inside loops
  // Global constants and variables

    // constants
  .label VICII_RASTER = $d012
  .label VICII_BG_COLOR = $d020
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label line = 2
  .label i = 4
  .label main__11 = 5
    // asm { sei  }
  sei
// Wait for raster refresh
  // main::@1
__b1:
  // [1] if(*VICII_RASTER!=$ff) goto main::@1 -- _deref_pbuc1_neq_vbuc2_then_la1 
  lda #$ff
  cmp VICII_RASTER
  bne __b1
  // main::@2
  // [2] *VICII_BG_COLOR = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta VICII_BG_COLOR
  // [3] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // [3] phi main::line#2 = SCREEN [phi:main::@2->main::@3#0] -- pbuz1=pbuc1 
  lda #<SCREEN
  sta.z line
  lda #>SCREEN
  sta.z line+1
  // [3] phi main::i#2 = 0 [phi:main::@2->main::@3#1] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // main::@3
__b3:
  // [4] if(main::i#2<$19) goto main::@4 -- vbuz1_lt_vbuc1_then_la1 
  lda.z i
  cmp #$19
  bcc __b4
  // main::@5
  // [5] *VICII_BG_COLOR = $f -- _deref_pbuc1=vbuc2 
  lda #$f
  sta VICII_BG_COLOR
  jmp __b1
  // main::@4
__b4:
  // [6] main::$7 = main::i#2 << 1 -- vbuxx=vbuz1_rol_1 
  lda.z i
  asl
  tax
  // [7] main::$9 = (char)entities[main::$7] -- vbuaa=_byte_pwuc1_derefidx_vbuxx 
  lda entities,x
  // [8] main::line#2[main::$9] = ' ' -- pbuz1_derefidx_vbuaa=vbuc1 
  // Delete old symbol
  tay
  lda #' '
  sta (line),y
  // [9] entities[main::$7] = entities[main::$7] + 1 -- pwuc1_derefidx_vbuxx=pwuc1_derefidx_vbuxx_plus_1 
  // Move by velocity
  inc entities,x
  bne !+
  inc entities+1,x
!:
  // [10] if(entities[main::$7]<$27+1) goto main::@6 -- pwuc1_derefidx_vbuxx_lt_vbuc2_then_la1 
  lda entities+1,x
  bne !+
  lda entities,x
  cmp #$27+1
  bcc __b6
!:
  // main::@7
  // [11] entities[main::$7] = 0 -- pwuc1_derefidx_vbuxx=vbuc2 
  lda #0
  sta entities,x
  sta entities+1,x
  // main::@6
__b6:
  // [12] main::$11 = main::line#2 + entities[main::$7] -- pbuz1=pbuz2_plus_pwuc1_derefidx_vbuxx 
  clc
  lda.z line
  adc entities,x
  sta.z main__11
  lda.z line+1
  adc entities+1,x
  sta.z main__11+1
  // [13] *main::$11 = '*' -- _deref_pbuz1=vbuc1 
  // Draw symbol
  lda #'*'
  ldy #0
  sta (main__11),y
  // [14] main::line#1 = main::line#2 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  // Next line
  lda #$28
  clc
  adc.z line
  sta.z line
  bcc !+
  inc.z line+1
!:
  // [15] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [3] phi from main::@6 to main::@3 [phi:main::@6->main::@3]
  // [3] phi main::line#2 = main::line#1 [phi:main::@6->main::@3#0] -- register_copy 
  // [3] phi main::i#2 = main::i#1 [phi:main::@6->main::@3#1] -- register_copy 
  jmp __b3
}

    // File Data Internal or Ignore
.segment Data
  entities: .fill 2*$19, 0

