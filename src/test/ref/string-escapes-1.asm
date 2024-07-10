  // Commodore 64 PRG executable file
.file [name="string-escapes-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test using some simple supported string escape \n in both string and char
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

  .label cursor = 2
  .label line = 4
  .label msg = 6
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::cursor#3 = (char *) 1024 [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z cursor
  lda #>$400
  sta.z cursor+1
  // [1] phi main::line#2 = (char *) 1024 [phi:main->main::@1#1] -- pbuz1=pbuc1 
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
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] if(*main::msg#2==' ') goto main::@3 -- _deref_pbuz1_eq_vbuc1_then_la1 
  lda #'\n'
  ldy #0
  cmp (msg),y
  beq __b3
  // main::@4
  // [5] *main::cursor#3 = *main::msg#2 -- _deref_pbuz1=_deref_pbuz2 
  lda (msg),y
  sta (cursor),y
  // [6] main::cursor#2 = ++ main::cursor#3 -- pbuz1=_inc_pbuz1 
  inc.z cursor
  bne !+
  inc.z cursor+1
!:
  // [7] phi from main::@3 main::@4 to main::@5 [phi:main::@3/main::@4->main::@5]
  // [7] phi main::cursor#6 = main::cursor#1 [phi:main::@3/main::@4->main::@5#0] -- register_copy 
  // [7] phi main::line#5 = main::line#8 [phi:main::@3/main::@4->main::@5#1] -- register_copy 
  // main::@5
__b5:
  // [8] main::msg#1 = ++ main::msg#2 -- pbuz1=_inc_pbuz1 
  inc.z msg
  bne !+
  inc.z msg+1
!:
  // [1] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [1] phi main::cursor#3 = main::cursor#6 [phi:main::@5->main::@1#0] -- register_copy 
  // [1] phi main::line#2 = main::line#5 [phi:main::@5->main::@1#1] -- register_copy 
  // [1] phi main::msg#2 = main::msg#1 [phi:main::@5->main::@1#2] -- register_copy 
  jmp __b1
  // main::@3
__b3:
  // [9] main::cursor#1 = main::line#2 + $28 -- pbuz1=pbuz2_plus_vbuc1 
  lda #$28
  clc
  adc.z line
  sta.z cursor
  lda #0
  adc.z line+1
  sta.z cursor+1
  // [10] main::line#8 = main::cursor#1 -- pbuz1=pbuz2 
  lda.z cursor
  sta.z line
  lda.z cursor+1
  sta.z line+1
  jmp __b5
}

    // File Data Internal or Ignore
.segment Data
  MESSAGE: .text @"hello\nworld"
  .byte 0

