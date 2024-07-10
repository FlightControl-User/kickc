  // Commodore 64 PRG executable file
.file [name="string-pointer-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test adding integer index to a pointer that is a literal string
// https://gitlab.com/camelot/kickc/issues/315
  // Global constants and variables

    // constants
  .label process_name = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call set_process_name
  // [3] phi from main to set_process_name [phi:main->set_process_name]
  jsr set_process_name
  // main::@return
  // [2] return 
  rts
.segment Data
  name: .text "keyboard"
  .byte 0
}

    // code segment
.segment Code
  // set_process_name
// void set_process_name(char *name)
set_process_name: {

    // constants

    // variables

  .label j = 2
  .label set_process_name__1 = 4
  .label set_process_name__2 = 6
    // [4] phi from set_process_name to set_process_name::@1 [phi:set_process_name->set_process_name::@1]
  // [4] phi set_process_name::j#2 = 0 [phi:set_process_name->set_process_name::@1#0] -- vwsz1=vwsc1 
  lda #<0
  sta.z j
  sta.z j+1
  // set_process_name::@1
__b1:
  // [5] if(set_process_name::j#2<$11) goto set_process_name::@2 -- vwsz1_lt_vwuc1_then_la1 
  lda.z j+1
  bmi __b2
  cmp #>$11
  bcc __b2
  bne !+
  lda.z j
  cmp #<$11
  bcc __b2
!:
  // set_process_name::@return
  // [6] return 
  rts
  // set_process_name::@2
__b2:
  // [7] set_process_name::$1 = main::name + set_process_name::j#2 -- pbuz1=pbuc1_plus_vwsz2 
  lda #<main.name
  clc
  adc.z j
  sta.z set_process_name__1
  lda #>main.name
  adc.z j+1
  sta.z set_process_name__1+1
  // [8] set_process_name::$2 = process_name + set_process_name::j#2 -- pbuz1=pbuc1_plus_vwsz2 
  lda #<process_name
  clc
  adc.z j
  sta.z set_process_name__2
  lda #>process_name
  adc.z j+1
  sta.z set_process_name__2+1
  // [9] *set_process_name::$2 = *set_process_name::$1 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (set_process_name__1),y
  sta (set_process_name__2),y
  // [10] set_process_name::j#1 = ++ set_process_name::j#2 -- vwsz1=_inc_vwsz1 
  inc.z j
  bne !+
  inc.z j+1
!:
  // [4] phi from set_process_name::@2 to set_process_name::@1 [phi:set_process_name::@2->set_process_name::@1]
  // [4] phi set_process_name::j#2 = set_process_name::j#1 [phi:set_process_name::@2->set_process_name::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

