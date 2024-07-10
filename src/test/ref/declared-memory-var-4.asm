  // Commodore 64 PRG executable file
.file [name="declared-memory-var-4.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test declaring a variable as "memory", meaning it will be stored in memory and accessed through an implicit pointer (using load/store)
// Test a memory variable struct value - containing a fixed size array
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_FOO_THING2 = 1
  .label OFFSET_STRUCT_FOO_THING3 = 2

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400
  .label barp = bar

    // variables

    // [0] *main::SCREEN = *((char *)main::barp) -- _deref_pbuc1=_deref_pbuc2 
  lda barp
  sta SCREEN
  // [1] *(main::SCREEN+1) = *((char *)main::barp+OFFSET_STRUCT_FOO_THING2) -- _deref_pbuc1=_deref_pbuc2 
  lda barp+OFFSET_STRUCT_FOO_THING2
  sta SCREEN+1
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // [2] phi main::i#4 = 2 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #2
  // [2] phi main::j#2 = 0 [phi:main->main::@1#1] -- vbuyy=vbuc1 
  ldy #0
  // [2] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [2] phi main::i#4 = main::i#3 [phi:main::@1->main::@1#0] -- register_copy 
  // [2] phi main::j#2 = main::j#1 [phi:main::@1->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [3] main::SCREEN[main::i#4] = ((char *)main::barp+OFFSET_STRUCT_FOO_THING3)[main::j#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuyy 
  lda barp+OFFSET_STRUCT_FOO_THING3,y
  sta SCREEN,x
  // [4] main::i#3 = ++ main::i#4 -- vbuxx=_inc_vbuxx 
  inx
  // [5] main::j#1 = ++ main::j#2 -- vbuyy=_inc_vbuyy 
  iny
  // [6] if(main::j#1!=$c) goto main::@1 -- vbuyy_neq_vbuc1_then_la1 
  cpy #$c
  bne __b1
  // main::@return
  // [7] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  bar: .byte 'a', 'b'
  .text "qwe"
  .byte 0
  .fill 8, 0

