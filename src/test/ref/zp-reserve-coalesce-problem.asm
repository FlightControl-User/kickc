  // Atari XL/XE executable XEX file with a single segment
// https://www.atarimax.com/jindroush.atari.org/afmtexe.html
.plugin "dk.camelot64.kickass.xexplugin.AtariXex"
.file [name="zp-reserve-coalesce-problem.xex", type="bin", segments="XexFile"]
.segmentdef XexFile [segments="Program", modify="XexFormat", _RunAddr=main]
.segmentdef Program [segments="Code, Data"]
.segmentdef Code [start=$2000]
.segmentdef Data [startAfter="Code"]
    // File Comments
// Demonstrates problem where reserved ZP addresses can still be coalesced if they are explicitly __address() assigned to variables
// https://gitlab.com/camelot/kickc/-/issues/550
  // Global constants and variables

    // constants
  .label lms = $a000

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call benchmarkCountdownFor
  jsr benchmarkCountdownFor
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call benchmarkLandscape
  // [14] phi from main::@1 to benchmarkLandscape [phi:main::@1->benchmarkLandscape]
  jsr benchmarkLandscape
  // main::@return
  // [4] return 
  rts
}

    // code segment
.segment Code
  // benchmarkCountdownFor
// void benchmarkCountdownFor()
benchmarkCountdownFor: {

    // constants

    // variables
  .label a = $41
  .label b = $4b

    // [5] benchmarkCountdownFor::a = 0 -- vbsz1=vbsc1 
  lda #0
  sta.z a
  // [6] benchmarkCountdownFor::b = 0 -- vbsz1=vbsc1 
  sta.z b
  // [7] benchmarkCountdownFor::a = 1 -- vbsz1=vbsc1 
  lda #1
  sta.z a
  // benchmarkCountdownFor::@1
__b1:
  // [8] if(benchmarkCountdownFor::a>=0) goto benchmarkCountdownFor::@2 -- vbsz1_ge_0_then_la1 
  lda.z a
  cmp #0
  bpl __b2
  // benchmarkCountdownFor::@return
  // [9] return 
  rts
  // benchmarkCountdownFor::@2
__b2:
  // [10] benchmarkCountdownFor::b = 9 -- vbsz1=vbsc1 
  lda #9
  sta.z b
  // benchmarkCountdownFor::@3
__b3:
  // [11] if(benchmarkCountdownFor::b>=0) goto benchmarkCountdownFor::@4 -- vbsz1_ge_0_then_la1 
  lda.z b
  cmp #0
  bpl __b4
  // benchmarkCountdownFor::@5
  // [12] benchmarkCountdownFor::a = -- benchmarkCountdownFor::a -- vbsz1=_dec_vbsz1 
  dec.z a
  jmp __b1
  // benchmarkCountdownFor::@4
__b4:
  // [13] benchmarkCountdownFor::b = -- benchmarkCountdownFor::b -- vbsz1=_dec_vbsz1 
  dec.z b
  jmp __b3
}

    // code segment
.segment Code
  // benchmarkLandscape
// void benchmarkLandscape()
benchmarkLandscape: {

    // constants

    // variables

  .label benchmarkLandscape__5 = $80
  .label c = $81
  .label screenAddress = $82
  .label stop = $84
  .label x = $85
  .label z = $86
    // [15] phi from benchmarkLandscape to benchmarkLandscape::@1 [phi:benchmarkLandscape->benchmarkLandscape::@1]
  // [15] phi benchmarkLandscape::z#8 = 0 [phi:benchmarkLandscape->benchmarkLandscape::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z z
  // [15] phi from benchmarkLandscape::@5 to benchmarkLandscape::@1 [phi:benchmarkLandscape::@5->benchmarkLandscape::@1]
  // [15] phi benchmarkLandscape::z#8 = benchmarkLandscape::z#1 [phi:benchmarkLandscape::@5->benchmarkLandscape::@1#0] -- register_copy 
  // benchmarkLandscape::@1
__b1:
  // [16] phi from benchmarkLandscape::@1 to benchmarkLandscape::@2 [phi:benchmarkLandscape::@1->benchmarkLandscape::@2]
  // [16] phi benchmarkLandscape::i#2 = 0 [phi:benchmarkLandscape::@1->benchmarkLandscape::@2#0] -- vbuxx=vbuc1 
  ldx #0
  // [16] phi from benchmarkLandscape::@2 to benchmarkLandscape::@2 [phi:benchmarkLandscape::@2->benchmarkLandscape::@2]
  // [16] phi benchmarkLandscape::i#2 = benchmarkLandscape::i#1 [phi:benchmarkLandscape::@2->benchmarkLandscape::@2#0] -- register_copy 
  // benchmarkLandscape::@2
__b2:
  // [17] benchmarkLandscape::colHeight[benchmarkLandscape::i#2] = landscapeBase[benchmarkLandscape::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda landscapeBase,x
  sta colHeight,x
  // [18] benchmarkLandscape::i#1 = ++ benchmarkLandscape::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [19] if(benchmarkLandscape::i#1!=$e) goto benchmarkLandscape::@2 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$e
  bne __b2
  // [20] phi from benchmarkLandscape::@2 to benchmarkLandscape::@3 [phi:benchmarkLandscape::@2->benchmarkLandscape::@3]
  // [20] phi benchmarkLandscape::x#2 = $27 [phi:benchmarkLandscape::@2->benchmarkLandscape::@3#0] -- vbsz1=vbsc1 
  lda #$27
  sta.z x
  // benchmarkLandscape::@3
__b3:
  // [21] if(benchmarkLandscape::x#2>=0) goto benchmarkLandscape::@4 -- vbsz1_ge_0_then_la1 
  lda.z x
  cmp #0
  bpl __b4
  // benchmarkLandscape::@5
  // [22] benchmarkLandscape::z#1 = ++ benchmarkLandscape::z#8 -- vbuz1=_inc_vbuz1 
  inc.z z
  // [23] if(benchmarkLandscape::z#1!=$a) goto benchmarkLandscape::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #$a
  cmp.z z
  bne __b1
  // benchmarkLandscape::@return
  // [24] return 
  rts
  // benchmarkLandscape::@4
__b4:
  // [25] benchmarkLandscape::screenAddress#0 = lms + benchmarkLandscape::x#2 -- pbuz1=pbuc1_plus_vbsz2 
  clc
  lda.z x
  adc #<lms
  sta.z screenAddress
  lda.z x
  ora #$7f
  bmi !+
  lda #0
!:
  adc #>lms
  sta.z screenAddress+1
  // [26] phi from benchmarkLandscape::@4 to benchmarkLandscape::@6 [phi:benchmarkLandscape::@4->benchmarkLandscape::@6]
  // [26] phi benchmarkLandscape::screenAddress#4 = benchmarkLandscape::screenAddress#0 [phi:benchmarkLandscape::@4->benchmarkLandscape::@6#0] -- register_copy 
  // [26] phi benchmarkLandscape::start#5 = 0 [phi:benchmarkLandscape::@4->benchmarkLandscape::@6#1] -- vbuxx=vbuc1 
  ldx #0
  // [26] phi benchmarkLandscape::c#2 = $d [phi:benchmarkLandscape::@4->benchmarkLandscape::@6#2] -- vbsz1=vbsc1 
  lda #$d
  sta.z c
  // benchmarkLandscape::@6
__b6:
  // [27] if(benchmarkLandscape::c#2>=0) goto benchmarkLandscape::@7 -- vbsz1_ge_0_then_la1 
  lda.z c
  cmp #0
  bpl __b7
  // benchmarkLandscape::@8
  // [28] benchmarkLandscape::x#1 = -- benchmarkLandscape::x#2 -- vbsz1=_dec_vbsz1 
  dec.z x
  // [20] phi from benchmarkLandscape::@8 to benchmarkLandscape::@3 [phi:benchmarkLandscape::@8->benchmarkLandscape::@3]
  // [20] phi benchmarkLandscape::x#2 = benchmarkLandscape::x#1 [phi:benchmarkLandscape::@8->benchmarkLandscape::@3#0] -- register_copy 
  jmp __b3
  // benchmarkLandscape::@7
__b7:
  // [29] benchmarkLandscape::stop#0 = benchmarkLandscape::colHeight[(char)benchmarkLandscape::c#2] -- vbuz1=pbuc1_derefidx_vbuz2 
  ldy.z c
  lda colHeight,y
  sta.z stop
  // [30] phi from benchmarkLandscape::@10 benchmarkLandscape::@7 to benchmarkLandscape::@9 [phi:benchmarkLandscape::@10/benchmarkLandscape::@7->benchmarkLandscape::@9]
  // [30] phi benchmarkLandscape::screenAddress#2 = benchmarkLandscape::screenAddress#1 [phi:benchmarkLandscape::@10/benchmarkLandscape::@7->benchmarkLandscape::@9#0] -- register_copy 
  // [30] phi benchmarkLandscape::start#3 = benchmarkLandscape::start#1 [phi:benchmarkLandscape::@10/benchmarkLandscape::@7->benchmarkLandscape::@9#1] -- register_copy 
  // benchmarkLandscape::@9
__b9:
  // [31] if(benchmarkLandscape::start#3<benchmarkLandscape::stop#0) goto benchmarkLandscape::@10 -- vbuxx_lt_vbuz1_then_la1 
  cpx.z stop
  bcc __b10
  // benchmarkLandscape::@11
  // [32] benchmarkLandscape::c#1 = -- benchmarkLandscape::c#2 -- vbsz1=_dec_vbsz1 
  dec.z c
  // [33] benchmarkLandscape::start#7 = benchmarkLandscape::stop#0 -- vbuxx=vbuz1 
  ldx.z stop
  // [26] phi from benchmarkLandscape::@11 to benchmarkLandscape::@6 [phi:benchmarkLandscape::@11->benchmarkLandscape::@6]
  // [26] phi benchmarkLandscape::screenAddress#4 = benchmarkLandscape::screenAddress#2 [phi:benchmarkLandscape::@11->benchmarkLandscape::@6#0] -- register_copy 
  // [26] phi benchmarkLandscape::start#5 = benchmarkLandscape::start#7 [phi:benchmarkLandscape::@11->benchmarkLandscape::@6#1] -- register_copy 
  // [26] phi benchmarkLandscape::c#2 = benchmarkLandscape::c#1 [phi:benchmarkLandscape::@11->benchmarkLandscape::@6#2] -- register_copy 
  jmp __b6
  // benchmarkLandscape::@10
__b10:
  // [34] benchmarkLandscape::$5 = *benchmarkLandscape::screenAddress#2 & $f -- vbuz1=_deref_pbuz2_band_vbuc1 
  lda #$f
  ldy #0
  and (screenAddress),y
  sta.z benchmarkLandscape__5
  // [35] benchmarkLandscape::$6 = (char)benchmarkLandscape::c#2 << 4 -- vbuaa=vbuz1_rol_4 
  lda.z c
  asl
  asl
  asl
  asl
  // [36] benchmarkLandscape::$7 = benchmarkLandscape::$5 | benchmarkLandscape::$6 -- vbuaa=vbuz1_bor_vbuaa 
  ora.z benchmarkLandscape__5
  // [37] *benchmarkLandscape::screenAddress#2 = benchmarkLandscape::$7 -- _deref_pbuz1=vbuaa 
  sta (screenAddress),y
  // [38] benchmarkLandscape::screenAddress#1 = benchmarkLandscape::screenAddress#2 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z screenAddress
  sta.z screenAddress
  bcc !+
  inc.z screenAddress+1
!:
  // [39] benchmarkLandscape::start#1 = ++ benchmarkLandscape::start#3 -- vbuxx=_inc_vbuxx 
  inx
  jmp __b9
.segment Data
  colHeight: .fill $e, 0
}

    // File Data Internal or Ignore
.segment Data
landscapeBase:
.fill 14, 0
	

