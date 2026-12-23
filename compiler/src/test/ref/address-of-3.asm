  // Commodore 64 PRG executable file
.file [name="address-of-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test address-of an array element
  // Global constants and variables

    // constants
  .label SIZEOF_INT = 2
  .label SCREEN = $400

    // variables

  .label idx = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label i = 5
    // [1] call print
  // [11] phi from main to print [phi:main->print]
  // [11] phi print::p#3 = VALS [phi:main->print#0] -- pwsz1=pwsc1 
  lda #<VALS
  sta.z print.p
  lda #>VALS
  sta.z print.p+1
  // [11] phi idx#13 = 0 [phi:main->print#1] -- vbuz1=vbuc1 
  lda #0
  sta.z idx
  jsr print
  // [2] phi from main to main::@2 [phi:main->main::@2]
  // main::@2
  // [3] call print
  // [11] phi from main::@2 to print [phi:main::@2->print]
  // [11] phi print::p#3 = VALS+1*SIZEOF_INT [phi:main::@2->print#0] -- pwsz1=pwsc1 
  lda #<VALS+1*SIZEOF_INT
  sta.z print.p
  lda #>VALS+1*SIZEOF_INT
  sta.z print.p+1
  // [11] phi idx#13 = idx#14 [phi:main::@2->print#1] -- register_copy 
  jsr print
  // [4] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [4] phi main::i#2 = 2 [phi:main::@2->main::@1#0] -- vbuz1=vbuc1 
  lda #2
  sta.z i
  // [4] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [4] phi main::i#2 = main::i#1 [phi:main::@3->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [5] main::$5 = main::i#2 << 1 -- vbuaa=vbuz1_rol_1 
  lda.z i
  asl
  // [6] print::p#2 = VALS + main::$5 -- pwsz1=pwsc1_plus_vbuaa 
  clc
  adc #<VALS
  sta.z print.p
  lda #>VALS
  adc #0
  sta.z print.p+1
  // [7] call print
  // [11] phi from main::@1 to print [phi:main::@1->print]
  // [11] phi print::p#3 = print::p#2 [phi:main::@1->print#0] -- register_copy 
  // [11] phi idx#13 = idx#14 [phi:main::@1->print#1] -- register_copy 
  jsr print
  // main::@3
  // [8] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [9] if(main::i#1!=4) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #4
  cmp.z i
  bne __b1
  // main::@return
  // [10] return 
  rts
}

    // code segment
.segment Code
  // print
// void print(__zp(3) int *p)
print: {

    // constants

    // variables

  .label p = 3
    // [12] print::$0 = idx#13 << 1 -- vbuaa=vbuz1_rol_1 
  lda.z idx
  asl
  // [13] SCREEN[print::$0] = *print::p#3 -- pwsc1_derefidx_vbuaa=_deref_pwsz1 
  tax
  ldy #0
  lda (p),y
  sta SCREEN,x
  iny
  lda (p),y
  sta SCREEN+1,x
  // [14] idx#14 = ++ idx#13 -- vbuz1=_inc_vbuz1 
  inc.z idx
  // print::@return
  // [15] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  VALS: .word 1, 2, 3, 4

