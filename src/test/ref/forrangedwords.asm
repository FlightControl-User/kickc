  // Commodore 64 PRG executable file
.file [name="forrangedwords.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

  .label sw = 2
  .label w = 4
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::w#2 = 0 [phi:main->main::@1#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z w
  sta.z w+1
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::w#2 = main::w#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::$0 = byte0  main::w#2 -- vbuaa=_byte0_vwuz1 
  lda.z w
  // [3] *main::SCREEN = main::$0 -- _deref_pbuc1=vbuaa 
  sta SCREEN
  // [4] main::$1 = byte1  main::w#2 -- vbuaa=_byte1_vwuz1 
  lda.z w+1
  // [5] *(main::SCREEN+1) = main::$1 -- _deref_pbuc1=vbuaa 
  sta SCREEN+1
  // [6] main::w#1 = ++ main::w#2 -- vwuz1=_inc_vwuz1 
  inc.z w
  bne !+
  inc.z w+1
!:
  // [7] if(main::w#1!=0) goto main::@1 -- vwuz1_neq_0_then_la1 
  lda.z w
  ora.z w+1
  bne __b1
  // [8] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [8] phi main::sw#2 = -$7fff [phi:main::@1->main::@2#0] -- vwsz1=vwsc1 
  lda #<-$7fff
  sta.z sw
  lda #>-$7fff
  sta.z sw+1
  // [8] phi from main::@2 to main::@2 [phi:main::@2->main::@2]
  // [8] phi main::sw#2 = main::sw#1 [phi:main::@2->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [9] main::$3 = byte0  main::sw#2 -- vbuaa=_byte0_vwsz1 
  lda.z sw
  // [10] *(main::SCREEN+3) = main::$3 -- _deref_pbuc1=vbuaa 
  sta SCREEN+3
  // [11] main::$4 = byte1  main::sw#2 -- vbuaa=_byte1_vwsz1 
  lda.z sw+1
  // [12] *(main::SCREEN+4) = main::$4 -- _deref_pbuc1=vbuaa 
  sta SCREEN+4
  // [13] main::sw#1 = ++ main::sw#2 -- vwsz1=_inc_vwsz1 
  inc.z sw
  bne !+
  inc.z sw+1
!:
  // [14] if(main::sw#1!=$7fff) goto main::@2 -- vwsz1_neq_vwsc1_then_la1 
  lda.z sw+1
  cmp #>$7fff
  bne __b2
  lda.z sw
  cmp #<$7fff
  bne __b2
  // main::@return
  // [15] return 
  rts
}

    // File Data Internal or Ignore

