  // Commodore 64 PRG executable file
.file [name="sqr-delta.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // ifunc
// __zp($a) unsigned long ifunc(unsigned long a)
ifunc: {

    // constants
  .const a = 8

    // variables

  .label xsqr = 2
  .label x = 6
  .label delta = $a
  .label return = 6
    // [7] phi from ifunc to ifunc::@1 [phi:ifunc->ifunc::@1]
  // [7] phi ifunc::delta#2 = 3 [phi:ifunc->ifunc::@1#0] -- vduz1=vduc1 
  lda #<3
  sta.z delta
  lda #>3
  sta.z delta+1
  lda #<3>>$10
  sta.z delta+2
  lda #>3>>$10
  sta.z delta+3
  // [7] phi ifunc::x#3 = 1 [phi:ifunc->ifunc::@1#1] -- vduz1=vduc1 
  lda #<1
  sta.z x
  lda #>1
  sta.z x+1
  lda #<1>>$10
  sta.z x+2
  lda #>1>>$10
  sta.z x+3
  // [7] phi ifunc::xsqr#2 = 1 [phi:ifunc->ifunc::@1#2] -- vduz1=vduc1 
  lda #<1
  sta.z xsqr
  lda #>1
  sta.z xsqr+1
  lda #<1>>$10
  sta.z xsqr+2
  lda #>1>>$10
  sta.z xsqr+3
  // ifunc::@1
__b1:
  // [8] if(ifunc::xsqr#2<ifunc::a#0+1) goto ifunc::@2 -- vduz1_lt_vduc1_then_la1 
  lda.z xsqr+3
  cmp #>a+1>>$10
  bcc __b2
  bne !+
  lda.z xsqr+2
  cmp #<a+1>>$10
  bcc __b2
  bne !+
  lda.z xsqr+1
  cmp #>a+1
  bcc __b2
  bne !+
  lda.z xsqr
  cmp #<a+1
  bcc __b2
!:
  // ifunc::@3
  // [9] ifunc::return#0 = -- ifunc::x#3 -- vduz1=_dec_vduz1 
  lda.z return
  sec
  sbc #1
  sta.z return
  lda.z return+1
  sbc #0
  sta.z return+1
  lda.z return+2
  sbc #0
  sta.z return+2
  lda.z return+3
  sbc #0
  sta.z return+3
  // ifunc::@return
  // [10] return 
  rts
  // ifunc::@2
__b2:
  // [11] ifunc::x#1 = ++ ifunc::x#3 -- vduz1=_inc_vduz1 
  inc.z x
  bne !+
  inc.z x+1
  bne !+
  inc.z x+2
  bne !+
  inc.z x+3
!:
  // [12] ifunc::xsqr#1 = ifunc::xsqr#2 + ifunc::delta#2 -- vduz1=vduz1_plus_vduz2 
  clc
  lda.z xsqr
  adc.z delta
  sta.z xsqr
  lda.z xsqr+1
  adc.z delta+1
  sta.z xsqr+1
  lda.z xsqr+2
  adc.z delta+2
  sta.z xsqr+2
  lda.z xsqr+3
  adc.z delta+3
  sta.z xsqr+3
  // [13] ifunc::delta#1 = ifunc::delta#2 + 2 -- vduz1=vduz1_plus_vbuc1 
  lda.z delta
  clc
  adc #2
  sta.z delta
  bcc !+
  inc.z delta+1
  bne !+
  inc.z delta+2
  bne !+
  inc.z delta+3
!:
  // [7] phi from ifunc::@2 to ifunc::@1 [phi:ifunc::@2->ifunc::@1]
  // [7] phi ifunc::delta#2 = ifunc::delta#1 [phi:ifunc::@2->ifunc::@1#0] -- register_copy 
  // [7] phi ifunc::x#3 = ifunc::x#1 [phi:ifunc::@2->ifunc::@1#1] -- register_copy 
  // [7] phi ifunc::xsqr#2 = ifunc::xsqr#1 [phi:ifunc::@2->ifunc::@1#2] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label main__0 = 6
    // [1] call ifunc
  // [6] phi from main to ifunc [phi:main->ifunc]
  jsr ifunc
  // [2] ifunc::return#2 = ifunc::return#0
  // main::@1
  // [3] main::$0 = ifunc::return#2
  // [4] *SCREEN = main::$0 -- _deref_pduc1=vduz1 
  lda.z main__0
  sta SCREEN
  lda.z main__0+1
  sta SCREEN+1
  lda.z main__0+2
  sta SCREEN+2
  lda.z main__0+3
  sta SCREEN+3
  // main::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore

