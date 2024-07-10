  // Commodore 64 PRG executable file
.file [name="pointer-anding.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test binary ANDing pointers by Clay Cowgill
  // Global constants and variables

    // constants
  .label SIZEOF_INT = 2

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label main__0 = 2
  .label pos_ptr = 4
  .label vram_ptr = 6
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi main::vram_ptr#3 = (char *) 1064 [phi:main->main::@1#1] -- pbuz1=pbuc1 
  lda #<$428
  sta.z vram_ptr
  lda #>$428
  sta.z vram_ptr+1
  // [1] phi main::pos_ptr#2 = (int *) 1024 [phi:main->main::@1#2] -- pwsz1=pwsc1 
  lda #<$400
  sta.z pos_ptr
  lda #>$400
  sta.z pos_ptr+1
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // [1] phi main::vram_ptr#3 = main::vram_ptr#2 [phi:main::@1->main::@1#1] -- register_copy 
  // [1] phi main::pos_ptr#2 = main::pos_ptr#1 [phi:main::@1->main::@1#2] -- register_copy 
  // main::@1
__b1:
  // [2] *main::pos_ptr#2 = $55aa -- _deref_pwsz1=vwsc1 
  ldy #0
  lda #<$55aa
  sta (pos_ptr),y
  iny
  lda #>$55aa
  sta (pos_ptr),y
  // [3] main::$0 = *main::pos_ptr#2 & $aa55 -- vwsz1=_deref_pwsz2_band_vwsc1 
  ldy #0
  lda (pos_ptr),y
  and #<$aa55
  sta.z main__0
  iny
  lda (pos_ptr),y
  and #>$aa55
  sta.z main__0+1
  // [4] main::$1 = byte0  main::$0 -- vbuaa=_byte0_vwsz1 
  lda.z main__0
  // [5] *main::vram_ptr#3 = main::$1 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (vram_ptr),y
  // [6] main::vram_ptr#1 = ++ main::vram_ptr#3 -- pbuz1=_inc_pbuz1 
  inc.z vram_ptr
  bne !+
  inc.z vram_ptr+1
!:
  // [7] main::$2 = byte1  *main::pos_ptr#2 -- vbuaa=_byte1__deref_pwsz1 
  ldy #1
  lda (pos_ptr),y
  // [8] *main::vram_ptr#1 = main::$2 -- _deref_pbuz1=vbuaa 
  // stores 0x00
  ldy #0
  sta (vram_ptr),y
  // [9] main::vram_ptr#2 = ++ main::vram_ptr#1 -- pbuz1=_inc_pbuz1 
  inc.z vram_ptr
  bne !+
  inc.z vram_ptr+1
!:
  // [10] main::pos_ptr#1 = main::pos_ptr#2 + SIZEOF_INT -- pwsz1=pwsz1_plus_vbuc1 
  lda #SIZEOF_INT
  clc
  adc.z pos_ptr
  sta.z pos_ptr
  bcc !+
  inc.z pos_ptr+1
!:
  // [11] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [12] if(main::i#1!=3) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #3
  bne __b1
  // main::@return
  // [13] return 
  rts
}

    // File Data Internal or Ignore

