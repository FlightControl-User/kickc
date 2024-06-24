  // Commodore 64 PRG executable file
.file [name="string-escapes-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test using some simple supported string escape characters in PETSCII
  // Global constants and variables

    // constants
  .label memA = $ff

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label i = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // main::@1
__b1:
  // [2] if(0!=MESSAGE[main::i#2]) goto main::@2 -- 0_neq_pbuc1_derefidx_vbuz1_then_la1 
  ldy.z i
  lda MESSAGE,y
  cmp #0
  bne __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] chrout::c#0 = MESSAGE[main::i#2] -- vbuaa=pbuc1_derefidx_vbuz1 
  ldy.z i
  lda MESSAGE,y
  // [5] call chrout
  jsr chrout
  // main::@3
  // [6] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@3->main::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // chrout
// void chrout(__register(A) char c)
chrout: {

    // constants

    // variables

    // [7] *memA = chrout::c#0 -- _deref_pbuc1=vbuaa 
  sta.z memA
  // asm { ldamemA jsr$ffd2  }
  jsr $ffd2
  // chrout::@return
  // [9] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
.encoding "petscii_mixed"
  MESSAGE: .text @"hello\nworld\\"
  .byte 0

