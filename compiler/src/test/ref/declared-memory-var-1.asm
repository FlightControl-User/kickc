  // Commodore 64 PRG executable file
.file [name="declared-memory-var-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test declaring a variable as "memory", meaning it will be stored in memory and accessed through an implicit pointer (using load/store)
// Test a pointer to a memory variable
  // Global constants and variables

    // constants
  .label SCREEN = $400
  .label idx_p = idx

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] SCREEN[main::i#2] = *idx_p -- pbuc1_derefidx_vbuxx=_deref_pbuc2 
  lda idx_p
  sta SCREEN,x
  // [3] *idx_p = *idx_p + main::i#2 -- _deref_pbuc1=_deref_pbuc1_plus_vbuxx 
  txa
  clc
  adc idx_p
  sta idx_p
  // [4] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [5] if(main::i#1!=6) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #6
  bne __b1
  // main::@return
  // [6] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  idx: .byte 0

