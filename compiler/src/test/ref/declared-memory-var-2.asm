  // Commodore 64 PRG executable file
.file [name="declared-memory-var-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test declaring a variable as "memory", meaning it will be stored in memory and accessed through an implicit pointer (using load/store)
// Test a memory variable containing a pointer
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

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] *cursor = '*' -- _deref_pbum1=vbuc1 
  lda #'*'
  ldy cursor
  sty.z $fe
  ldy cursor+1
  sty.z $ff
  ldy #0
  sta ($fe),y
  // [3] cursor = cursor + $29 -- pbum1=pbum1_plus_vbuc1 
  lda #$29
  clc
  adc cursor
  sta cursor
  bcc !+
  inc cursor+1
!:
  // [4] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [5] if(main::i#1!=$19) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$19
  bne __b1
  // main::@return
  // [6] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  cursor: .word SCREEN

