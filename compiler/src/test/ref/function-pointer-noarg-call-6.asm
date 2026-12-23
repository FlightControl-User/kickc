  // Commodore 64 PRG executable file
.file [name="function-pointer-noarg-call-6.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests calling into a function pointer with local variables
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // fn1
// void fn1()
fn1: {

    // constants

    // variables

  .label screen = 2
    // [9] phi from fn1 to fn1::@1 [phi:fn1->fn1::@1]
  // [9] phi fn1::screen#2 = (char *) 1024 [phi:fn1->fn1::@1#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // fn1::@1
__b1:
  // [10] if(fn1::screen#2<$400+$3e8) goto fn1::@2 -- pbuz1_lt_vwuc1_then_la1 
  lda.z screen+1
  cmp #>$400+$3e8
  bcc __b2
  bne !+
  lda.z screen
  cmp #<$400+$3e8
  bcc __b2
!:
  // fn1::@return
  // [11] return 
  rts
  // fn1::@2
__b2:
  // [12] *fn1::screen#2 = ++ *fn1::screen#2 -- _deref_pbuz1=_inc__deref_pbuz1 
  ldy #0
  lda (screen),y
  clc
  adc #1
  sta (screen),y
  // [13] fn1::screen#1 = ++ fn1::screen#2 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [9] phi from fn1::@2 to fn1::@1 [phi:fn1::@2->fn1::@1]
  // [9] phi fn1::screen#2 = fn1::screen#1 [phi:fn1::@2->fn1::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label cols = 4
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::cols#2 = (char *) 55296 [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<$d800
  sta.z cols
  lda #>$d800
  sta.z cols+1
  // main::@1
__b1:
  // [2] if(main::cols#2<$d800+$3e8) goto main::@2 -- pbuz1_lt_vwuc1_then_la1 
  lda.z cols+1
  cmp #>$d800+$3e8
  bcc __b2
  bne !+
  lda.z cols
  cmp #<$d800+$3e8
  bcc __b2
!:
  // main::@return
  // [3] return 
  rts
  // [4] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
__b2:
  // [5] callexecute fn1  -- call_vprc1 
  jsr fn1
  // main::@3
  // [6] *main::cols#2 = ++ *main::cols#2 -- _deref_pbuz1=_inc__deref_pbuz1 
  ldy #0
  lda (cols),y
  clc
  adc #1
  sta (cols),y
  // [7] main::cols#1 = ++ main::cols#2 -- pbuz1=_inc_pbuz1 
  inc.z cols
  bne !+
  inc.z cols+1
!:
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::cols#2 = main::cols#1 [phi:main::@3->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

