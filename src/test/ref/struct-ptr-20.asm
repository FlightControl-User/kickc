  // Commodore 64 PRG executable file
.file [name="struct-ptr-20.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrates problem with conditions using negated struct references
  // Global constants and variables

    // constants
  .label SIZEOF_STRUCT_SETTING = 2
  .label OFFSET_STRUCT_SETTING_ID = 1
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const len = 3*SIZEOF_STRUCT_SETTING/SIZEOF_STRUCT_SETTING

    // variables

  .label setting = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::idx#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi main::setting#2 = settings [phi:main->main::@1#1] -- pssz1=pssc1 
  lda #<settings
  sta.z setting
  lda #>settings
  sta.z setting+1
  // main::@1
__b1:
  // [2] if(main::setting#2<settings+main::len#0*SIZEOF_STRUCT_SETTING) goto main::@2 -- pssz1_lt_pssc1_then_la1 
  lda.z setting+1
  cmp #>settings+len*SIZEOF_STRUCT_SETTING
  bcc __b2
  bne !+
  lda.z setting
  cmp #<settings+len*SIZEOF_STRUCT_SETTING
  bcc __b2
!:
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] if(0!=*((char *)main::setting#2)) goto main::@3 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (setting),y
  cmp #0
  bne __b3
  // main::@4
  // [5] SCREEN[main::idx#2] = ((char *)main::setting#2)[OFFSET_STRUCT_SETTING_ID] -- pbuc1_derefidx_vbuxx=pbuz1_derefidx_vbuc2 
  ldy #OFFSET_STRUCT_SETTING_ID
  lda (setting),y
  sta SCREEN,x
  // [6] main::idx#1 = ++ main::idx#2 -- vbuxx=_inc_vbuxx 
  inx
  // [7] phi from main::@2 main::@4 to main::@3 [phi:main::@2/main::@4->main::@3]
  // [7] phi main::idx#5 = main::idx#2 [phi:main::@2/main::@4->main::@3#0] -- register_copy 
  // main::@3
__b3:
  // [8] main::setting#1 = main::setting#2 + SIZEOF_STRUCT_SETTING -- pssz1=pssz1_plus_vbuc1 
  lda #SIZEOF_STRUCT_SETTING
  clc
  adc.z setting
  sta.z setting
  bcc !+
  inc.z setting+1
!:
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::idx#2 = main::idx#5 [phi:main::@3->main::@1#0] -- register_copy 
  // [1] phi main::setting#2 = main::setting#1 [phi:main::@3->main::@1#1] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  settings: .byte 0, 'a', 1, 'b', 0, 'c'

