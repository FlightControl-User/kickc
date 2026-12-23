  // Commodore 64 PRG executable file
.file [name="loop-break-continue.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Illustrates both break & continue statements in a loop
// Prints a message ending at NUL skipping all spaces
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

  .label screen = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::screen#2 = (char *) 1024 [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [1] phi main::i#2 = 0 [phi:main->main::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [2] if(main::str[main::i#2]!=0) goto main::@2 -- pbuc1_derefidx_vbuxx_neq_0_then_la1 
  lda str,x
  cmp #0
  bne __b2
  // main::@return
__breturn:
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] if(main::str[main::i#2]==' ') goto main::@4 -- pbuc1_derefidx_vbuxx_eq_vbuc2_then_la1 
  lda str,x
  cmp #' '
  beq __b4
  // main::@3
  // [5] *main::screen#2 = main::str[main::i#2] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda str,x
  ldy #0
  sta (screen),y
  // [6] main::screen#1 = ++ main::screen#2 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [7] phi from main::@2 main::@3 to main::@4 [phi:main::@2/main::@3->main::@4]
  // [7] phi main::screen#5 = main::screen#2 [phi:main::@2/main::@3->main::@4#0] -- register_copy 
  // main::@4
__b4:
  // [8] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [9] if(main::i#1==0) goto main::@return -- vbuxx_eq_0_then_la1 
  cpx #0
  beq __breturn
  // [1] phi from main::@4 to main::@1 [phi:main::@4->main::@1]
  // [1] phi main::screen#2 = main::screen#5 [phi:main::@4->main::@1#0] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@4->main::@1#1] -- register_copy 
  jmp __b1
.segment Data
  str: .text "hello brave new world"
  .byte 0
}

    // File Data Internal or Ignore

