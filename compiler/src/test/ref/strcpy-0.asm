  // Commodore 64 PRG executable file
.file [name="strcpy-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants
  .label dst1 = $400
  .label dst2 = $428

    // variables

    // code segment
.segment Code
  // str_cpy
// void str_cpy(__zp(2) char *dst, __zp(4) const char *src)
str_cpy: {

    // constants

    // variables

  .label dst = 2
  .label src = 4
    // [6] phi from str_cpy str_cpy::@1 to str_cpy::@1 [phi:str_cpy/str_cpy::@1->str_cpy::@1]
  // [6] phi str_cpy::dst#3 = str_cpy::dst#4 [phi:str_cpy/str_cpy::@1->str_cpy::@1#0] -- register_copy 
  // [6] phi str_cpy::src#3 = str_cpy::src#4 [phi:str_cpy/str_cpy::@1->str_cpy::@1#1] -- register_copy 
  // str_cpy::@1
__b1:
  // [7] *str_cpy::dst#3 = *str_cpy::src#3 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (src),y
  sta (dst),y
  // [8] str_cpy::$0 = *str_cpy::dst#3 -- vbuaa=_deref_pbuz1 
  lda (dst),y
  // [9] str_cpy::dst#0 = ++ str_cpy::dst#3 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [10] str_cpy::src#0 = ++ str_cpy::src#3 -- pbuz1=_inc_pbuz1 
  inc.z src
  bne !+
  inc.z src+1
!:
  // [11] if(0!=str_cpy::$0) goto str_cpy::@1 -- 0_neq_vbuaa_then_la1 
  cmp #0
  bne __b1
  // str_cpy::@return
  // [12] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call str_cpy
  // [5] phi from main to str_cpy [phi:main->str_cpy]
  // [5] phi str_cpy::dst#4 = dst1 [phi:main->str_cpy#0] -- pbuz1=pbuc1 
  lda #<dst1
  sta.z str_cpy.dst
  lda #>dst1
  sta.z str_cpy.dst+1
  // [5] phi str_cpy::src#4 = main::src [phi:main->str_cpy#1] -- pbuz1=pbuc1 
  lda #<src
  sta.z str_cpy.src
  lda #>src
  sta.z str_cpy.src+1
  jsr str_cpy
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call str_cpy
  // [5] phi from main::@1 to str_cpy [phi:main::@1->str_cpy]
  // [5] phi str_cpy::dst#4 = dst2 [phi:main::@1->str_cpy#0] -- pbuz1=pbuc1 
  lda #<dst2
  sta.z str_cpy.dst
  lda #>dst2
  sta.z str_cpy.dst+1
  // [5] phi str_cpy::src#4 = main::src1 [phi:main::@1->str_cpy#1] -- pbuz1=pbuc1 
  lda #<src1
  sta.z str_cpy.src
  lda #>src1
  sta.z str_cpy.src+1
  jsr str_cpy
  // main::@return
  // [4] return 
  rts
.segment Data
  src: .text "hello"
  .byte 0
.segment Data
  src1: .text "world"
  .byte 0
}

    // File Data Internal or Ignore

