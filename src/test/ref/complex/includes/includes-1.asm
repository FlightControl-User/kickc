  // Commodore 64 PRG executable file
.file [name="includes-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Includes a system library - ignores the local file with the same name
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // strlen
// Computes the length of the string str up to but not including the terminating null character.
// __zp(4) unsigned int strlen(__zp(2) char *str)
strlen: {

    // constants

    // variables

  .label str = 2
  .label len = 4
  .label return = 4
    // [7] phi from strlen to strlen::@1 [phi:strlen->strlen::@1]
  // [7] phi strlen::len#2 = 0 [phi:strlen->strlen::@1#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z len
  sta.z len+1
  // [7] phi strlen::str#2 = STR [phi:strlen->strlen::@1#1] -- pbuz1=pbuc1 
  lda #<STR
  sta.z str
  lda #>STR
  sta.z str+1
  // strlen::@1
__b1:
  // [8] if(0!=*strlen::str#2) goto strlen::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (str),y
  cmp #0
  bne __b2
  // strlen::@return
  // [9] return 
  rts
  // strlen::@2
__b2:
  // [10] strlen::len#1 = ++ strlen::len#2 -- vwuz1=_inc_vwuz1 
  inc.z len
  bne !+
  inc.z len+1
!:
  // [11] strlen::str#0 = ++ strlen::str#2 -- pbuz1=_inc_pbuz1 
  inc.z str
  bne !+
  inc.z str+1
!:
  // [7] phi from strlen::@2 to strlen::@1 [phi:strlen::@2->strlen::@1]
  // [7] phi strlen::len#2 = strlen::len#1 [phi:strlen::@2->strlen::@1#0] -- register_copy 
  // [7] phi strlen::str#2 = strlen::str#0 [phi:strlen::@2->strlen::@1#1] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label main__0 = 4
    // [1] call strlen
  // [6] phi from main to strlen [phi:main->strlen]
  jsr strlen
  // [2] strlen::return#2 = strlen::len#2
  // main::@1
  // [3] main::$0 = strlen::return#2
  // [4] *SCREEN = (char)main::$0 -- _deref_pbuc1=_byte_vwuz1 
  lda.z main__0
  sta SCREEN
  // main::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  STR: .text "camelot!"
  .byte 0

