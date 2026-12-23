  // Commodore 64 PRG executable file
.file [name="memcpy-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test memcpy on strings (
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // memcpy
// Copy block of memory (forwards)
// Copies the values of num bytes from the location pointed to by source directly to the memory block pointed to by destination.
// void * memcpy(__zp(4) void *destination, __zp(2) void *source, __zp(6) unsigned int num)
memcpy: {

    // constants

    // variables

  .label destination = 2
  .label dst = 2
  .label num = 4
  .label source = 6
  .label src = 6
  .label src_end = 4
    // [19] memcpy::src_end#0 = (char *)memcpy::source#2 + memcpy::num#2 -- pbuz1=pbuz2_plus_vwuz1 
  clc
  lda.z src_end
  adc.z source
  sta.z src_end
  lda.z src_end+1
  adc.z source+1
  sta.z src_end+1
  // [20] memcpy::src#4 = (char *)memcpy::source#2
  // [21] memcpy::dst#4 = (char *)memcpy::destination#2
  // [22] phi from memcpy memcpy::@2 to memcpy::@1 [phi:memcpy/memcpy::@2->memcpy::@1]
  // [22] phi memcpy::dst#2 = memcpy::dst#4 [phi:memcpy/memcpy::@2->memcpy::@1#0] -- register_copy 
  // [22] phi memcpy::src#2 = memcpy::src#4 [phi:memcpy/memcpy::@2->memcpy::@1#1] -- register_copy 
  // memcpy::@1
__b1:
  // [23] if(memcpy::src#2!=memcpy::src_end#0) goto memcpy::@2 -- pbuz1_neq_pbuz2_then_la1 
  lda.z src+1
  cmp.z src_end+1
  bne __b2
  lda.z src
  cmp.z src_end
  bne __b2
  // memcpy::@return
  // [24] return 
  rts
  // memcpy::@2
__b2:
  // [25] *memcpy::dst#2 = *memcpy::src#2 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (src),y
  sta (dst),y
  // [26] memcpy::dst#1 = ++ memcpy::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [27] memcpy::src#1 = ++ memcpy::src#2 -- pbuz1=_inc_pbuz1 
  inc.z src
  bne !+
  inc.z src+1
!:
  jmp __b1
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label camelot = 8
  .label reigns = $a
  .label sc = $c
  .label sc2 = $e
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi main::sc#2 = SCREEN [phi:main->main::@1#1] -- pbuz1=pbuc1 
  lda #<SCREEN
  sta.z sc
  lda #>SCREEN
  sta.z sc+1
  // [1] phi main::camelot#2 = CAMELOT [phi:main->main::@1#2] -- pbuz1=pbuc1 
  lda #<CAMELOT
  sta.z camelot
  lda #>CAMELOT
  sta.z camelot+1
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // [1] phi main::sc#2 = main::sc#1 [phi:main::@1->main::@1#1] -- register_copy 
  // [1] phi main::camelot#2 = main::camelot#1 [phi:main::@1->main::@1#2] -- register_copy 
  // main::@1
__b1:
  // [2] *main::sc#2 = *main::camelot#2 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (camelot),y
  sta (sc),y
  // [3] main::sc#1 = ++ main::sc#2 -- pbuz1=_inc_pbuz1 
  inc.z sc
  bne !+
  inc.z sc+1
!:
  // [4] main::camelot#1 = ++ main::camelot#2 -- pbuz1=_inc_pbuz1 
  inc.z camelot
  bne !+
  inc.z camelot+1
!:
  // [5] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [6] if(main::i#1!=7) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #7
  bne __b1
  // [7] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [7] phi main::i1#2 = 0 [phi:main::@1->main::@2#0] -- vbuxx=vbuc1 
  ldx #0
  // [7] phi main::sc2#2 = SCREEN+$28 [phi:main::@1->main::@2#1] -- pbuz1=pbuc1 
  lda #<SCREEN+$28
  sta.z sc2
  lda #>SCREEN+$28
  sta.z sc2+1
  // [7] phi main::reigns#2 = main::reigns#0 [phi:main::@1->main::@2#2] -- pbuz1=pbuc1 
  lda #<reigns_1
  sta.z reigns
  lda #>reigns_1
  sta.z reigns+1
  // [7] phi from main::@2 to main::@2 [phi:main::@2->main::@2]
  // [7] phi main::i1#2 = main::i1#1 [phi:main::@2->main::@2#0] -- register_copy 
  // [7] phi main::sc2#2 = main::sc2#1 [phi:main::@2->main::@2#1] -- register_copy 
  // [7] phi main::reigns#2 = main::reigns#1 [phi:main::@2->main::@2#2] -- register_copy 
  // main::@2
__b2:
  // [8] *main::sc2#2 = *main::reigns#2 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (reigns),y
  sta (sc2),y
  // [9] main::sc2#1 = ++ main::sc2#2 -- pbuz1=_inc_pbuz1 
  inc.z sc2
  bne !+
  inc.z sc2+1
!:
  // [10] main::reigns#1 = ++ main::reigns#2 -- pbuz1=_inc_pbuz1 
  inc.z reigns
  bne !+
  inc.z reigns+1
!:
  // [11] main::i1#1 = ++ main::i1#2 -- vbuxx=_inc_vbuxx 
  inx
  // [12] if(main::i1#1!=6) goto main::@2 -- vbuxx_neq_vbuc1_then_la1 
  cpx #6
  bne __b2
  // [13] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [14] call memcpy
  // [18] phi from main::@3 to memcpy [phi:main::@3->memcpy]
  // [18] phi memcpy::num#2 = 7 [phi:main::@3->memcpy#0] -- vwuz1=vbuc1 
  lda #<7
  sta.z memcpy.num
  lda #>7
  sta.z memcpy.num+1
  // [18] phi memcpy::destination#2 = (void *)SCREEN+$a [phi:main::@3->memcpy#1] -- pvoz1=pvoc1 
  lda #<SCREEN+$a
  sta.z memcpy.destination
  lda #>SCREEN+$a
  sta.z memcpy.destination+1
  // [18] phi memcpy::source#2 = (void *)CAMELOT [phi:main::@3->memcpy#2] -- pvoz1=pvoc1 
  lda #<CAMELOT
  sta.z memcpy.source
  lda #>CAMELOT
  sta.z memcpy.source+1
  jsr memcpy
  // [15] phi from main::@3 to main::@4 [phi:main::@3->main::@4]
  // main::@4
  // [16] call memcpy
  // [18] phi from main::@4 to memcpy [phi:main::@4->memcpy]
  // [18] phi memcpy::num#2 = 5 [phi:main::@4->memcpy#0] -- vwuz1=vbuc1 
  lda #<5
  sta.z memcpy.num
  lda #>5
  sta.z memcpy.num+1
  // [18] phi memcpy::destination#2 = (void *)SCREEN+$32 [phi:main::@4->memcpy#1] -- pvoz1=pvoc1 
  lda #<SCREEN+$32
  sta.z memcpy.destination
  lda #>SCREEN+$32
  sta.z memcpy.destination+1
  // [18] phi memcpy::source#2 = (void *)main::$5 [phi:main::@4->memcpy#2] -- pvoz1=pvoc1 
  lda #<main__5
  sta.z memcpy.source
  lda #>main__5
  sta.z memcpy.source+1
  jsr memcpy
  // main::@return
  // [17] return 
  rts
.segment Data
  main__5: .text "rules"
  .byte 0
.segment Data
  reigns_1: .text "reigns"
  .byte 0
}

    // File Data Internal or Ignore
.segment Data
  CAMELOT: .text "camelot"
  .byte 0

