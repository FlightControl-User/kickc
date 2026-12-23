  // Commodore 64 PRG executable file
.file [name="string-escapes-4.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test using some simple supported string escape
// Uses \xnn to add chars by hex-code
  // Global constants and variables

    // constants
.encoding "screencode_upper"
  .label CH = '\$de'
  .label SCREEN1 = $400
  .label SCREEN2 = $428

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *((char *) 53272) = $17 -- _deref_pbuc1=vbuc2 
  // Show mixed chars on screen
  lda #$17
  sta $d018
  // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [2] if(0!=MSG1[main::i#2]) goto main::@2 -- 0_neq_pbuc1_derefidx_vbuxx_then_la1 
  lda MSG1,x
  cmp #0
  bne __b2
  // main::@3
  // [3] *SCREEN2 = CH -- _deref_pbuc1=vbuc2 
  lda #CH
  sta SCREEN2
  // main::@return
  // [4] return 
  rts
  // main::@2
__b2:
  // [5] chrout::petscii = MSG1[main::i#2] -- vbuz1=pbuc1_derefidx_vbuxx 
  lda MSG1,x
  sta.z chrout.petscii
  // [6] call chrout
  jsr chrout
  // main::@4
  // [7] SCREEN1[main::i#2] = MSG2[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda MSG2,x
  sta SCREEN1,x
  // [8] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [1] phi from main::@4 to main::@1 [phi:main::@4->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@4->main::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // chrout
// void chrout(__zp(2) volatile char petscii)
chrout: {

    // constants

    // variables

  .label petscii = 2
    // kickasm( uses chrout::petscii) {{ jsr $ffd2      }}
  jsr $ffd2
    
  // chrout::@return
  // [10] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
.encoding "petscii_mixed"
  MSG1: .text "cAmElot"
  .byte 0
.segment Data
.encoding "screencode_upper"
  MSG2: .text "CAMELOT"
  .byte 0

