  // Commodore 64 PRG executable file
.file [name="strncat-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test strncat() implementation
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call strncat
  // [11] phi from main to strncat [phi:main->strncat]
  // [11] phi strncat::source#7 = hello [phi:main->strncat#0] -- pbuz1=pbuc1 
  lda #<hello
  sta.z strncat.source
  lda #>hello
  sta.z strncat.source+1
  jsr strncat
  // [2] phi from main to main::@3 [phi:main->main::@3]
  // main::@3
  // [3] call strncat
  // [11] phi from main::@3 to strncat [phi:main::@3->strncat]
  // [11] phi strncat::source#7 = space [phi:main::@3->strncat#0] -- pbuz1=pbuc1 
  lda #<space
  sta.z strncat.source
  lda #>space
  sta.z strncat.source+1
  jsr strncat
  // [4] phi from main::@3 to main::@4 [phi:main::@3->main::@4]
  // main::@4
  // [5] call strncat
  // [11] phi from main::@4 to strncat [phi:main::@4->strncat]
  // [11] phi strncat::source#7 = world [phi:main::@4->strncat#0] -- pbuz1=pbuc1 
  lda #<world
  sta.z strncat.source
  lda #>world
  sta.z strncat.source+1
  jsr strncat
  // [6] phi from main::@4 to main::@1 [phi:main::@4->main::@1]
  // [6] phi main::i#2 = 0 [phi:main::@4->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [7] if(0!=build[main::i#2]) goto main::@2 -- 0_neq_pbuc1_derefidx_vbuxx_then_la1 
  lda build,x
  cmp #0
  bne __b2
  // main::@return
  // [8] return 
  rts
  // main::@2
__b2:
  // [9] SCREEN[main::i#2] = build[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda build,x
  sta SCREEN,x
  // [10] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [6] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [6] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // strncat
// Appends the first num characters of source to destination, plus a terminating null-character.
// If the length of the C string in source is less than num, only the content up to the terminating null-character is copied.
// char * strncat(char *destination, __zp(4) const char *source, __zp(6) unsigned int num)
strncat: {

    // constants

    // variables

  .label dst = 2
  .label num = 4
  .label source = 6
    // [12] phi from strncat to strncat::@1 [phi:strncat->strncat::@1]
  // [12] phi strncat::dst#3 = build [phi:strncat->strncat::@1#0] -- pbuz1=pbuc1 
  lda #<build
  sta.z dst
  lda #>build
  sta.z dst+1
// Skip the existing string at dest
  // strncat::@1
__b1:
  // [13] if(0!=*strncat::dst#3) goto strncat::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (dst),y
  cmp #0
  bne __b2
  // [14] phi from strncat::@1 to strncat::@3 [phi:strncat::@1->strncat::@3]
  // [14] phi strncat::num#4 = 5 [phi:strncat::@1->strncat::@3#0] -- vwuz1=vbuc1 
  lda #<5
  sta.z num
  tya
  sta.z num+1
  // [14] phi strncat::dst#5 = strncat::dst#3 [phi:strncat::@1->strncat::@3#1] -- register_copy 
  // [14] phi strncat::source#4 = strncat::source#7 [phi:strncat::@1->strncat::@3#2] -- register_copy 
// Copy up to num chars from src
  // strncat::@3
__b3:
  // [15] *strncat::dst#5 = *strncat::source#4 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (source),y
  sta (dst),y
  // [16] strncat::source#3 = ++ strncat::source#4 -- pbuz1=_inc_pbuz1 
  inc.z source
  bne !+
  inc.z source+1
!:
  // [17] if(0==strncat::num#4) goto strncat::@5 -- 0_eq_vwuz1_then_la1 
  lda.z num
  ora.z num+1
  beq __b5
  // strncat::@6
  // [18] if(0!=*strncat::dst#5) goto strncat::@4 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (dst),y
  cmp #0
  bne __b4
  // strncat::@5
__b5:
  // [19] *strncat::dst#5 = 0 -- _deref_pbuz1=vbuc1 
  // Add null-character
  lda #0
  tay
  sta (dst),y
  // strncat::@return
  // [20] return 
  rts
  // strncat::@4
__b4:
  // [21] strncat::num#3 = -- strncat::num#4 -- vwuz1=_dec_vwuz1 
  lda.z num
  bne !+
  dec.z num+1
!:
  dec.z num
  // [22] strncat::dst#2 = ++ strncat::dst#5 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [14] phi from strncat::@4 to strncat::@3 [phi:strncat::@4->strncat::@3]
  // [14] phi strncat::num#4 = strncat::num#3 [phi:strncat::@4->strncat::@3#0] -- register_copy 
  // [14] phi strncat::dst#5 = strncat::dst#2 [phi:strncat::@4->strncat::@3#1] -- register_copy 
  // [14] phi strncat::source#4 = strncat::source#3 [phi:strncat::@4->strncat::@3#2] -- register_copy 
  jmp __b3
  // strncat::@2
__b2:
  // [23] strncat::dst#1 = ++ strncat::dst#3 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [12] phi from strncat::@2 to strncat::@1 [phi:strncat::@2->strncat::@1]
  // [12] phi strncat::dst#3 = strncat::dst#1 [phi:strncat::@2->strncat::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  hello: .text "hello"
  .byte 0
.segment Data
  space: .text " "
  .byte 0
.segment Data
  world: .text "world war 3"
  .byte 0
.segment Data
  build: .fill $28, 0

