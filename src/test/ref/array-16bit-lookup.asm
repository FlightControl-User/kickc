  // Commodore 64 PRG executable file
.file [name="array-16bit-lookup.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test KickC performance for 16-bit array lookup function from article "Optimizing C array lookups for the 6502"
// http://8bitworkshop.com/blog/compilers/2019/03/17/cc65-optimization.html
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

  .label main__0 = 4
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::idx#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::idx#2 = main::idx#1 [phi:main::@2->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] getValue::index#0 = main::idx#2 -- vwuz1=vbuxx 
  txa
  sta.z getValue.index
  lda #0
  sta.z getValue.index+1
  // [3] call getValue
  jsr getValue
  // [4] getValue::return#0 = getValue::return#1
  // main::@2
  // [5] main::$0 = getValue::return#0
  // [6] main::$2 = main::idx#2 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [7] main::SCREEN[main::$2] = main::$0 -- pwuc1_derefidx_vbuaa=vwuz1 
  tay
  lda.z main__0
  sta SCREEN,y
  lda.z main__0+1
  sta SCREEN+1,y
  // [8] main::idx#1 = ++ main::idx#2 -- vbuxx=_inc_vbuxx 
  inx
  // [9] if(main::idx#1!=$81) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$81
  bne __b1
  // main::@return
  // [10] return 
  rts
}

    // code segment
.segment Code
  // getValue
// __zp(4) unsigned int getValue(__zp(2) unsigned int index)
getValue: {

    // constants

    // variables

  .label index = 2
  .label return = 4
    // [11] getValue::$0 = getValue::index#0 & $7f -- vbuaa=vwuz1_band_vbuc1 
  lda #$7f
  and.z index
  // [12] getValue::$3 = getValue::$0 << 1 -- vbuaa=vbuaa_rol_1 
  asl
  // [13] getValue::$1 = arr16[getValue::$3] & $ff -- vbuaa=pwuc1_derefidx_vbuaa_band_vbuc2 
  tay
  lda #$ff
  and arr16,y
  // [14] getValue::$2 = getValue::$1 >> 1 -- vbuaa=vbuaa_ror_1 
  lsr
  // [15] getValue::return#1 = (unsigned int)getValue::$2 -- vwuz1=_word_vbuaa 
  sta.z return
  lda #0
  sta.z return+1
  // getValue::@return
  // [16] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  arr16: .fill 2*$80, 0

