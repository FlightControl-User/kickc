  // Commodore 64 PRG executable file
.file [name="varmodel-ma_mem-4.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test memory model
// Constant memory variables
  // Global constants and variables

    // constants
  .label a = 'a'

    // variables

  .label screen = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const b = 'b'

    // variables

    // [0] main::i = 0 -- vbum1=vbuc1 
  lda #0
  sta i
  // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi screen#7 = (char *) 1024 [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi screen#7 = screen#2 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] *screen#7 = a -- _deref_pbuz1=vbuc1 
  lda #a
  ldy #0
  sta (screen),y
  // [3] screen#0 = ++ screen#7 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [4] *screen#0 = main::b -- _deref_pbuz1=vbuc1 
  lda #b
  ldy #0
  sta (screen),y
  // [5] screen#1 = ++ screen#0 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [6] *screen#1 = main::i -- _deref_pbuz1=vbum2 
  lda i
  ldy #0
  sta (screen),y
  // [7] screen#2 = ++ screen#1 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [8] main::i = ++ main::i -- vbum1=_inc_vbum1 
  inc i
  // [9] if(main::i!=6) goto main::@1 -- vbum1_neq_vbuc1_then_la1 
  lda #6
  cmp i
  bne __b1
  // main::@return
  // [10] return 
  rts
.segment Data
  i: .byte 0
}

    // File Data Internal or Ignore

