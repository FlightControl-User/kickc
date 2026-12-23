  // Commodore 64 PRG executable file
.file [name="fillscreen-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Fill screen using a pointer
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

  .label dst = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::dst#2 = SCREEN [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<SCREEN
  sta.z dst
  lda #>SCREEN
  sta.z dst+1
  // main::@1
__b1:
  // [2] if(main::dst#2!=SCREEN+$3e8) goto main::@2 -- pbuz1_neq_pbuc1_then_la1 
  lda.z dst+1
  cmp #>SCREEN+$3e8
  bne __b2
  lda.z dst
  cmp #<SCREEN+$3e8
  bne __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] *main::dst#2 = ' ' -- _deref_pbuz1=vbuc1 
  lda #' '
  ldy #0
  sta (dst),y
  // [5] main::dst#1 = ++ main::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::dst#2 = main::dst#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

