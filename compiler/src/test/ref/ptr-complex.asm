  // Commodore 64 PRG executable file
.file [name="ptr-complex.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test some complex pointers
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  // RValue pointer expression (constant)
  .label screen = $400
  // Increment on a const named pointer
  .label BG_COLOR = $d020
  // LValue pointer expression (constant - through tmp variable)
  .label sc2 = screen+$51

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
// RValue pointer expression (variable)
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::screen[main::i#2] = (main::screen+$28)[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda screen+$28,x
  sta screen,x
  // [3] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [4] if(main::i#1!=$b) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$b
  bne __b1
  // main::@2
  // [5] *main::sc2#0 = *(main::screen+$79) -- _deref_pbuc1=_deref_pbuc2 
  lda screen+$79
  sta sc2
  // [6] *(main::screen+$52) = *(main::screen+$7a) -- _deref_pbuc1=_deref_pbuc2 
  // LValue pointer expression (constant - directly)
  lda screen+$7a
  sta screen+$52
  // [7] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // [7] phi main::j#2 = 0 [phi:main::@2->main::@3#0] -- vbuxx=vbuc1 
  ldx #0
// LValue pointer expression (variable - directly)
  // [7] phi from main::@3 to main::@3 [phi:main::@3->main::@3]
  // [7] phi main::j#2 = main::j#1 [phi:main::@3->main::@3#0] -- register_copy 
  // main::@3
__b3:
  // [8] (main::screen+$a0)[main::j#2] = (main::screen+$c8)[main::j#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda screen+$c8,x
  sta screen+$a0,x
  // [9] main::j#1 = ++ main::j#2 -- vbuxx=_inc_vbuxx 
  inx
  // [10] if(main::j#1!=$b) goto main::@3 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$b
  bne __b3
  // main::@4
  // [11] *((char *) 53280) = ++ *((char *) 53280) -- _deref_pbuc1=_inc__deref_pbuc1 
  inc $d020
  // [12] *((char *)$d000+$21) = -- *((char *)$d000+$21) -- _deref_pbuc1=_dec__deref_pbuc1 
  dec $d000+$21
  // [13] *main::BG_COLOR = ++ *main::BG_COLOR -- _deref_pbuc1=_inc__deref_pbuc1 
  inc BG_COLOR
  // main::@return
  // [14] return 
  rts
}

    // File Data Internal or Ignore

