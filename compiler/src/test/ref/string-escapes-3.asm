  // Commodore 64 PRG executable file
.file [name="string-escapes-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test using some simple supported string escape \n in both string and char
// Uses encoding PETSCII mixed
  // Global constants and variables

    // constants
.encoding "petscii_mixed"
  .label CH = '\n'
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label cursor = 2
  .label line = 4
  .label msg = 6
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::cursor#4 = (char *) 1024 [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z cursor
  lda #>$400
  sta.z cursor+1
  // [1] phi main::line#3 = (char *) 1024 [phi:main->main::@1#1] -- pbuz1=pbuc1 
  lda #<$400
  sta.z line
  lda #>$400
  sta.z line+1
  // [1] phi main::msg#2 = MESSAGE [phi:main->main::@1#2] -- pbuz1=pbuc1 
  lda #<MESSAGE
  sta.z msg
  lda #>MESSAGE
  sta.z msg+1
  // main::@1
__b1:
  // [2] if(0!=*main::msg#2) goto main::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (msg),y
  cmp #0
  bne __b2
  // main::@3
  // [3] *(SCREEN+$a0) = CH -- _deref_pbuc1=vbuc2 
  lda #CH
  sta SCREEN+$a0
  // main::@return
  // [4] return 
  rts
  // main::@2
__b2:
  // [5] if(*main::msg#2==' 'pm) goto main::@4 -- _deref_pbuz1_eq_vbuc1_then_la1 
  lda #'\n'
  ldy #0
  cmp (msg),y
  beq __b4
  // main::@8
  // [6] if(*main::msg#2=='\'pm) goto main::@5 -- _deref_pbuz1_eq_vbuc1_then_la1 
  lda #'\\'
  cmp (msg),y
  beq __b5
  // main::@6
  // [7] main::$0 = *main::msg#2 & $3f -- vbuaa=_deref_pbuz1_band_vbuc1 
  lda #$3f
  and (msg),y
  // [8] *main::cursor#4 = main::$0 -- _deref_pbuz1=vbuaa 
  sta (cursor),y
  // [9] main::cursor#3 = ++ main::cursor#4 -- pbuz1=_inc_pbuz1 
  inc.z cursor
  bne !+
  inc.z cursor+1
!:
  // [10] phi from main::@4 main::@5 main::@6 to main::@7 [phi:main::@4/main::@5/main::@6->main::@7]
  // [10] phi main::cursor#8 = main::cursor#1 [phi:main::@4/main::@5/main::@6->main::@7#0] -- register_copy 
  // [10] phi main::line#8 = main::line#11 [phi:main::@4/main::@5/main::@6->main::@7#1] -- register_copy 
  // main::@7
__b7:
  // [11] main::msg#1 = ++ main::msg#2 -- pbuz1=_inc_pbuz1 
  inc.z msg
  bne !+
  inc.z msg+1
!:
  // [1] phi from main::@7 to main::@1 [phi:main::@7->main::@1]
  // [1] phi main::cursor#4 = main::cursor#8 [phi:main::@7->main::@1#0] -- register_copy 
  // [1] phi main::line#3 = main::line#8 [phi:main::@7->main::@1#1] -- register_copy 
  // [1] phi main::msg#2 = main::msg#1 [phi:main::@7->main::@1#2] -- register_copy 
  jmp __b1
  // main::@5
__b5:
  // [12] main::cursor#2 = main::line#3 + $50 -- pbuz1=pbuz2_plus_vbuc1 
  lda #$50
  clc
  adc.z line
  sta.z cursor
  lda #0
  adc.z line+1
  sta.z cursor+1
  // [13] main::line#12 = main::cursor#2 -- pbuz1=pbuz2 
  lda.z cursor
  sta.z line
  lda.z cursor+1
  sta.z line+1
  jmp __b7
  // main::@4
__b4:
  // [14] main::cursor#1 = main::line#3 + $28 -- pbuz1=pbuz2_plus_vbuc1 
  lda #$28
  clc
  adc.z line
  sta.z cursor
  lda #0
  adc.z line+1
  sta.z cursor+1
  // [15] main::line#11 = main::cursor#1 -- pbuz1=pbuz2 
  lda.z cursor
  sta.z line
  lda.z cursor+1
  sta.z line+1
  jmp __b7
}

    // File Data Internal or Ignore
.segment Data
  MESSAGE: .text @"hello\nworld\\again"
  .byte 0

