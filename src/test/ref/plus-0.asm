  // Commodore 64 PRG executable file
.file [name="plus-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests elimination of plus 0
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call fill
  // [5] phi from main to fill [phi:main->fill]
  // [5] phi fill::ch#4 = 'a' [phi:main->fill#0] -- vbuxx=vbuc1 
  ldx #'a'
  // [5] phi fill::screen#4 = (char *) 1024 [phi:main->fill#1] -- pbuz1=pbuc1 
  lda #<$400
  sta.z fill.screen
  lda #>$400
  sta.z fill.screen+1
  jsr fill
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call fill
  // [5] phi from main::@1 to fill [phi:main::@1->fill]
  // [5] phi fill::ch#4 = 'b' [phi:main::@1->fill#0] -- vbuxx=vbuc1 
  ldx #'b'
  // [5] phi fill::screen#4 = (char *) 8192 [phi:main::@1->fill#1] -- pbuz1=pbuc1 
  lda #<$2000
  sta.z fill.screen
  lda #>$2000
  sta.z fill.screen+1
  jsr fill
  // main::@return
  // [4] return 
  rts
}

    // code segment
.segment Code
  // fill
// void fill(__zp(6) char *screen, __register(X) char ch)
fill: {

    // constants

    // variables

  .label fill__7 = 2
  .label screen = 4
  .label fill__5 = 6
    // [6] phi from fill to fill::@1 [phi:fill->fill::@1]
  // [6] phi fill::i#4 = 0 [phi:fill->fill::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [6] phi from fill::@3 to fill::@1 [phi:fill::@3->fill::@1]
  // [6] phi fill::i#4 = fill::i#1 [phi:fill::@3->fill::@1#0] -- register_copy 
  // fill::@1
  // fill::@2
__b2:
  // [7] fill::screen#4[fill::i#4] = fill::ch#4 -- pbuz1_derefidx_vbuyy=vbuxx 
  txa
  sta (screen),y
  // fill::@2_1
  // [8] fill::$5 = fill::screen#4 + 1*$28 -- pbuz1=pbuz2_plus_vbuc1 
  lda #1*$28
  clc
  adc.z screen
  sta.z fill__5
  lda #0
  adc.z screen+1
  sta.z fill__5+1
  // [9] fill::$5[fill::i#4] = fill::ch#4 -- pbuz1_derefidx_vbuyy=vbuxx 
  txa
  sta (fill__5),y
  // fill::@2_2
  // [10] fill::$7 = fill::screen#4 + 2*$28 -- pbuz1=pbuz2_plus_vbuc1 
  lda #2*$28
  clc
  adc.z screen
  sta.z fill__7
  lda #0
  adc.z screen+1
  sta.z fill__7+1
  // [11] fill::$7[fill::i#4] = fill::ch#4 -- pbuz1_derefidx_vbuyy=vbuxx 
  txa
  sta (fill__7),y
  // fill::@3
  // [12] fill::i#1 = ++ fill::i#4 -- vbuyy=_inc_vbuyy 
  iny
  // [13] if(fill::i#1!=$28) goto fill::@1 -- vbuyy_neq_vbuc1_then_la1 
  cpy #$28
  bne __b2
  // fill::@return
  // [14] return 
  rts
}

    // File Data Internal or Ignore

