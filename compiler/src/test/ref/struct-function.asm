  // Commodore 64 PRG executable file
.file [name="struct-function.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_MENU_ITEM_CODE = 2
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // file
// void file()
file: {

    // constants

    // variables

    // [9] *SCREEN = 'f' -- _deref_pbuc1=vbuc2 
  lda #'f'
  sta SCREEN
  // file::@return
  // [10] return 
  rts
}

    // code segment
.segment Code
  // exit
// void exit()
exit: {

    // constants

    // variables

    // [7] *(SCREEN+1) = 'x' -- _deref_pbuc1=vbuc2 
  lda #'x'
  sta SCREEN+1
  // exit::@return
  // [8] return 
  rts
}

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
  // [2] if(main::i#2<2) goto main::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z i
  cmp #2
  bcc __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] main::$2 = main::i#2 << 2 -- vbuaa=vbuz1_rol_2 
  lda.z i
  asl
  asl
  // [5] callexecute *(((void (**)())menu+OFFSET_STRUCT_MENU_ITEM_CODE)[main::$2])  -- call__deref_(qprc1_derefidx_vbuaa) 
  tay
  lda menu+OFFSET_STRUCT_MENU_ITEM_CODE,y
  sta !+ +1
  lda menu+OFFSET_STRUCT_MENU_ITEM_CODE+1,y
  sta !+ +2
!:
  jsr 0
  // main::@3
  // [6] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@3->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  menu: .word menu_item_text, file, menu_item_text1, exit
.segment Data
  menu_item_text: .text "File"
  .byte 0
.segment Data
  menu_item_text1: .text "Exit"
  .byte 0

