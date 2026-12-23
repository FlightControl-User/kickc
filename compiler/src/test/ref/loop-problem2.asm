  // Commodore 64 PRG executable file
.file [name="loop-problem2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants
  .label BORDER_COLOR = $d020
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call print_cls
  // [5] phi from main to print_cls [phi:main->print_cls]
  jsr print_cls
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call mode_ctrl
  // [11] phi from main::@1 to mode_ctrl [phi:main::@1->mode_ctrl]
  jsr mode_ctrl
  // main::@return
  // [4] return 
  rts
}

    // code segment
.segment Code
  // print_cls
// void print_cls()
print_cls: {

    // constants

    // variables

  .label sc = 2
    // [6] phi from print_cls to print_cls::@1 [phi:print_cls->print_cls::@1]
  // [6] phi print_cls::sc#2 = SCREEN [phi:print_cls->print_cls::@1#0] -- pbuz1=pbuc1 
  lda #<SCREEN
  sta.z sc
  lda #>SCREEN
  sta.z sc+1
  // print_cls::@1
__b1:
  // [7] if(print_cls::sc#2!=SCREEN+$3e8) goto print_cls::@2 -- pbuz1_neq_pbuc1_then_la1 
  lda.z sc+1
  cmp #>SCREEN+$3e8
  bne __b2
  lda.z sc
  cmp #<SCREEN+$3e8
  bne __b2
  // print_cls::@return
  // [8] return 
  rts
  // print_cls::@2
__b2:
  // [9] *print_cls::sc#2 = ' ' -- _deref_pbuz1=vbuc1 
  lda #' '
  ldy #0
  sta (sc),y
  // [10] print_cls::sc#1 = ++ print_cls::sc#2 -- pbuz1=_inc_pbuz1 
  inc.z sc
  bne !+
  inc.z sc+1
!:
  // [6] phi from print_cls::@2 to print_cls::@1 [phi:print_cls::@2->print_cls::@1]
  // [6] phi print_cls::sc#2 = print_cls::sc#1 [phi:print_cls::@2->print_cls::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // mode_ctrl
// void mode_ctrl()
mode_ctrl: {

    // constants

    // variables

    // mode_ctrl::@1
__b1:
  // [12] mode_ctrl::before#0 = *BORDER_COLOR -- vbuaa=_deref_pbuc1 
  lda BORDER_COLOR
  // [13] if(mode_ctrl::before#0==$ff) goto mode_ctrl::@2 -- vbuaa_eq_vbuc1_then_la1 
  cmp #$ff
  beq __b2
  // mode_ctrl::@3
  // [14] *BORDER_COLOR = 3 -- _deref_pbuc1=vbuc2 
  lda #3
  sta BORDER_COLOR
  jmp __b1
  // mode_ctrl::@2
__b2:
  // [15] *BORDER_COLOR = 2 -- _deref_pbuc1=vbuc2 
  lda #2
  sta BORDER_COLOR
  jmp __b1
}

    // File Data Internal or Ignore

