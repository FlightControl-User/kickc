  // Commodore 64 PRG executable file
.file [name="struct-49.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Structs with char* pointer members
// https://gitlab.com/camelot/kickc/-/issues/397
  // Global constants and variables

    // constants
  .label SIZEOF_STRUCT_TEXTDESC = 3
  .label OFFSET_STRUCT_TEXTDESC_MSG = 1

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label msg = 2
  .label txt = 4
  .label screen = 6
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::screen#6 = (char *) 1024 [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [1] phi main::txt#2 = Text [phi:main->main::@1#1] -- pssz1=pssc1 
  lda #<Text
  sta.z txt
  lda #>Text
  sta.z txt+1
  // [1] phi main::i#2 = 0 [phi:main->main::@1#2] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [2] if(main::i#2<$c*SIZEOF_STRUCT_TEXTDESC/SIZEOF_STRUCT_TEXTDESC) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$c*SIZEOF_STRUCT_TEXTDESC/SIZEOF_STRUCT_TEXTDESC
  bcc __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] main::msg#0 = ((char **)main::txt#2)[OFFSET_STRUCT_TEXTDESC_MSG] -- pbuz1=qbuz2_derefidx_vbuc1 
  ldy #OFFSET_STRUCT_TEXTDESC_MSG
  lda (txt),y
  sta.z msg
  iny
  lda (txt),y
  sta.z msg+1
  // [5] phi from main::@2 main::@4 to main::@3 [phi:main::@2/main::@4->main::@3]
  // [5] phi main::screen#3 = main::screen#6 [phi:main::@2/main::@4->main::@3#0] -- register_copy 
  // [5] phi main::msg#2 = main::msg#0 [phi:main::@2/main::@4->main::@3#1] -- register_copy 
  // main::@3
__b3:
  // [6] if(0!=*main::msg#2) goto main::@4 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (msg),y
  cmp #0
  bne __b4
  // main::@5
  // [7] *main::screen#3 = ' ' -- _deref_pbuz1=vbuc1 
  lda #' '
  sta (screen),y
  // [8] main::screen#2 = ++ main::screen#3 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [9] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [10] main::txt#1 = main::txt#2 + SIZEOF_STRUCT_TEXTDESC -- pssz1=pssz1_plus_vbuc1 
  lda #SIZEOF_STRUCT_TEXTDESC
  clc
  adc.z txt
  sta.z txt
  bcc !+
  inc.z txt+1
!:
  // [1] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [1] phi main::screen#6 = main::screen#2 [phi:main::@5->main::@1#0] -- register_copy 
  // [1] phi main::txt#2 = main::txt#1 [phi:main::@5->main::@1#1] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@5->main::@1#2] -- register_copy 
  jmp __b1
  // main::@4
__b4:
  // [11] *main::screen#3 = *main::msg#2 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (msg),y
  sta (screen),y
  // [12] main::screen#1 = ++ main::screen#3 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [13] main::msg#1 = ++ main::msg#2 -- pbuz1=_inc_pbuz1 
  inc.z msg
  bne !+
  inc.z msg+1
!:
  jmp __b3
}

    // File Data Internal or Ignore
.segment Data
  Text: .byte 2
  .word __0_msg
  .byte 4
  .word __0_msg1
  .byte 5
  .word __0_msg2
  .byte 9
  .word __0_msg3
  .byte $b
  .word __0_msg4
  .byte $c
  .word __0_msg5
  .byte $d
  .word __0_msg6
  .byte $e
  .word __0_msg10
  .byte $f
  .word __0_msg8
  .byte $12
  .word __0_msg9
  .byte $13
  .word __0_msg10
  .byte $17
  .word __0_msg11
.segment Data
  __0_msg: .text "Wolfgang Amadeus Mozart"
  .byte 0
.segment Data
  __0_msg1: .text @"\"Eine kleine Nachtmusik\""
  .byte 0
.segment Data
  __0_msg2: .text "(KV 525)"
  .byte 0
.segment Data
  __0_msg3: .text "Ported to the SID in 1987 by"
  .byte 0
.segment Data
  __0_msg4: .text "Joachim von Bassewitz"
  .byte 0
.segment Data
  __0_msg5: .text "(joachim@von-bassewitz.de)"
  .byte 0
.segment Data
  __0_msg6: .text "and"
  .byte 0
.segment Data
  __0_msg8: .text "(ullrich@von-bassewitz.de)"
  .byte 0
.segment Data
  __0_msg9: .text "C Implementation by"
  .byte 0
.segment Data
  __0_msg10: .text "Ullrich von Bassewitz"
  .byte 0
.segment Data
  __0_msg11: .text "Press any key to quit..."
  .byte 0

