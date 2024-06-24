  // Commodore 64 PRG executable file
.file [name="inner-increment-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Inner increment is not being done properly (screen++)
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
  .label i = 4
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z i
  sta.z i+1
  // [1] phi main::screen#2 = (char *) 1024 [phi:main->main::@1#1] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // [1] phi main::screen#2 = main::screen#1 [phi:main::@1->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] main::$3 = *main::screen#2 << 1 -- vbuaa=_deref_pbuz1_rol_1 
  ldy #0
  lda (screen),y
  asl
  // [3] CHAR_COUNTS[main::$3] = ++ CHAR_COUNTS[main::$3] -- pwuc1_derefidx_vbuaa=_inc_pwuc1_derefidx_vbuaa 
  tax
  inc CHAR_COUNTS,x
  bne !+
  inc CHAR_COUNTS+1,x
!:
  // [4] main::screen#1 = ++ main::screen#2 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [5] main::i#1 = ++ main::i#2 -- vwuz1=_inc_vwuz1 
  inc.z i
  bne !+
  inc.z i+1
!:
  // [6] if(main::i#1!=$3e8) goto main::@1 -- vwuz1_neq_vwuc1_then_la1 
  lda.z i+1
  cmp #>$3e8
  bne __b1
  lda.z i
  cmp #<$3e8
  bne __b1
  // main::@return
  // [7] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  CHAR_COUNTS: .fill 2*$100, 0

