  // Commodore 64 PRG executable file
.file [name="default-font.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Show default font on screen
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // memset
// Copies the character c (an unsigned char) to the first num characters of the object pointed to by the argument str.
// void * memset(void *str, char c, unsigned int num)
memset: {

    // constants
  .const c = ' '
  .const num = $3e8
  .label str = SCREEN
  .label end = str+num

    // variables

  .label dst = 2
    // [14] phi from memset to memset::@1 [phi:memset->memset::@1]
  // [14] phi memset::dst#2 = (char *)memset::str#0 [phi:memset->memset::@1#0] -- pbuz1=pbuc1 
  lda #<str
  sta.z dst
  lda #>str
  sta.z dst+1
  // memset::@1
__b1:
  // [15] if(memset::dst#2!=memset::end#0) goto memset::@2 -- pbuz1_neq_pbuc1_then_la1 
  lda.z dst+1
  cmp #>end
  bne __b2
  lda.z dst
  cmp #<end
  bne __b2
  // memset::@return
  // [16] return 
  rts
  // memset::@2
__b2:
  // [17] *memset::dst#2 = memset::c#0 -- _deref_pbuz1=vbuc1 
  lda #c
  ldy #0
  sta (dst),y
  // [18] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [14] phi from memset::@2 to memset::@1 [phi:memset::@2->memset::@1]
  // [14] phi memset::dst#2 = memset::dst#1 [phi:memset::@2->memset::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label ch = 4
  .label x = 5
  .label screen = 6
    // [1] call memset
  // [13] phi from main to memset [phi:main->memset]
  jsr memset
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // [2] phi main::x#4 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z x
  // [2] phi main::screen#5 = SCREEN+$28+1 [phi:main->main::@1#1] -- pbuz1=pbuc1 
  lda #<SCREEN+$28+1
  sta.z screen
  lda #>SCREEN+$28+1
  sta.z screen+1
  // [2] phi main::ch#3 = 0 [phi:main->main::@1#2] -- vbuz1=vbuc1 
  lda #0
  sta.z ch
  // [2] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [2] phi main::x#4 = main::x#1 [phi:main::@3->main::@1#0] -- register_copy 
  // [2] phi main::screen#5 = main::screen#2 [phi:main::@3->main::@1#1] -- register_copy 
  // [2] phi main::ch#3 = main::ch#1 [phi:main::@3->main::@1#2] -- register_copy 
  // main::@1
__b1:
  // [3] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [3] phi main::y#2 = 0 [phi:main::@1->main::@2#0] -- vbuxx=vbuc1 
  ldx #0
  // [3] phi main::screen#3 = main::screen#5 [phi:main::@1->main::@2#1] -- register_copy 
  // [3] phi main::ch#2 = main::ch#3 [phi:main::@1->main::@2#2] -- register_copy 
  // [3] phi from main::@2 to main::@2 [phi:main::@2->main::@2]
  // [3] phi main::y#2 = main::y#1 [phi:main::@2->main::@2#0] -- register_copy 
  // [3] phi main::screen#3 = main::screen#1 [phi:main::@2->main::@2#1] -- register_copy 
  // [3] phi main::ch#2 = main::ch#1 [phi:main::@2->main::@2#2] -- register_copy 
  // main::@2
__b2:
  // [4] *main::screen#3 = main::ch#2 -- _deref_pbuz1=vbuz2 
  lda.z ch
  ldy #0
  sta (screen),y
  // [5] main::screen#1 = ++ main::screen#3 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [6] main::ch#1 = ++ main::ch#2 -- vbuz1=_inc_vbuz1 
  inc.z ch
  // [7] main::y#1 = ++ main::y#2 -- vbuxx=_inc_vbuxx 
  inx
  // [8] if(main::y#1!=$10) goto main::@2 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$10
  bne __b2
  // main::@3
  // [9] main::screen#2 = main::screen#1 + $28-$10 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28-$10
  clc
  adc.z screen
  sta.z screen
  bcc !+
  inc.z screen+1
!:
  // [10] main::x#1 = ++ main::x#4 -- vbuz1=_inc_vbuz1 
  inc.z x
  // [11] if(main::x#1!=$10) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #$10
  cmp.z x
  bne __b1
  // main::@return
  // [12] return 
  rts
}

    // File Data Internal or Ignore

