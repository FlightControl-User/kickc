  // Commodore 64 PRG executable file
.file [name="loop-break-nested.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests break statement in a simple loop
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

  .label line = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::line#2 = (char *) 1024 [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z line
  lda #>$400
  sta.z line+1
  // main::@1
__b1:
  // [2] if(main::line#2>=$400+$28*$19) goto main::@return -- pbuz1_ge_vwuc1_then_la1 
  lda.z line+1
  cmp #>$400+$28*$19
  bcc !+
  bne __breturn
  lda.z line
  cmp #<$400+$28*$19
  bcs __breturn
!:
  // main::@2
  // [3] if(*main::line#2!='a') goto main::@3 -- _deref_pbuz1_neq_vbuc1_then_la1 
  ldy #0
  lda (line),y
  cmp #'a'
  bne __b2
  // main::@return
__breturn:
  // [4] return 
  rts
  // [5] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
__b2:
  // [5] phi main::i#2 = 0 [phi:main::@2->main::@3#0] -- vbuyy=vbuc1 
  ldy #0
  // [5] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [5] phi main::i#2 = main::i#1 [phi:main::@4->main::@3#0] -- register_copy 
  // main::@3
__b3:
  // [6] if(main::line#2[main::i#2]=='a') goto main::@5 -- pbuz1_derefidx_vbuyy_eq_vbuc1_then_la1 
  lda #'a'
  cmp (line),y
  beq __b5
  // main::@4
  // [7] main::line#2[main::i#2] = 'a' -- pbuz1_derefidx_vbuyy=vbuc1 
  sta (line),y
  // [8] main::i#1 = ++ main::i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [9] if(main::i#1!=$28) goto main::@3 -- vbuyy_neq_vbuc1_then_la1 
  cpy #$28
  bne __b3
  // main::@5
__b5:
  // [10] main::line#1 = main::line#2 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z line
  sta.z line
  bcc !+
  inc.z line+1
!:
  // [1] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [1] phi main::line#2 = main::line#1 [phi:main::@5->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

