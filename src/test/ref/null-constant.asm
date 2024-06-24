  // Commodore 64 PRG executable file
.file [name="null-constant.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test the NULL pointer
  // Global constants and variables

    // constants
  .label SIZEOF_POINTER = 2

    // variables

  .label screen = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label ptr = 4
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::ptr#2 = ptrs [phi:main->main::@1#0] -- qbuz1=qbuc1 
  lda #<ptrs
  sta.z ptr
  lda #>ptrs
  sta.z ptr+1
  // main::@1
__b1:
  // [2] if((char *)0!=*main::ptr#2) goto main::@2 -- pbuc1_neq__deref_qbuz1_then_la1 
  ldy #0
  tya
  cmp (ptr),y
  bne __b2
  iny
  cmp (ptr),y
  bne __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] *(*main::ptr#2) = 'a' -- _deref_(_deref_qbuz1)=vbuc1 
  lda #'a'
  pha
  ldy #1
  lda (ptr),y
  sta.z $ff
  dey
  lda (ptr),y
  sta.z $fe
  pla
  sta ($fe),y
  // [5] screen#0 = *main::ptr#2 -- pbuz1=_deref_qbuz2 
  ldy #0
  lda (ptr),y
  sta.z screen
  iny
  lda (ptr),y
  sta.z screen+1
  // [6] screen#0[1] = 'b' -- pbuz1_derefidx_vbuc1=vbuc2 
  lda #'b'
  ldy #1
  sta (screen),y
  // [7] main::ptr#1 = main::ptr#2 + SIZEOF_POINTER -- qbuz1=qbuz1_plus_vbuc1 
  lda #SIZEOF_POINTER
  clc
  adc.z ptr
  sta.z ptr
  bcc !+
  inc.z ptr+1
!:
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::ptr#2 = main::ptr#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  ptrs: .word $400, $450, $4a0, 0

