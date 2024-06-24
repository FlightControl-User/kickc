  // Commodore 64 PRG executable file
.file [name="printf-10.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests printf function call rewriting
// A simple string - with the printf-sub funtions in the same file.
  // Global constants and variables

    // constants
  .label STACK_BASE = $103

    // variables

  .label screen = 2
    // code segment
.segment Code
  // printf_str
// void printf_str(void (*putc)(char), __zp(2) char *str)
printf_str: {

    // constants

    // variables

  .label str = 4
    // [8] phi from printf_str printf_str::@2 to printf_str::@1 [phi:printf_str/printf_str::@2->printf_str::@1]
  // [8] phi screen#1 = screen#25 [phi:printf_str/printf_str::@2->printf_str::@1#0] -- register_copy 
  // [8] phi printf_str::str#4 = printf_str::str#6 [phi:printf_str/printf_str::@2->printf_str::@1#1] -- register_copy 
  // printf_str::@1
__b1:
  // [9] if(0!=*printf_str::str#4) goto printf_str::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (str),y
  cmp #0
  bne __b2
  // printf_str::@return
  // [10] return 
  rts
  // printf_str::@2
__b2:
  // [11] *screen#1 = *printf_str::str#4 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (str),y
  sta (screen),y
  // [12] screen#0 = ++ screen#1 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [13] printf_str::str#0 = ++ printf_str::str#4 -- pbuz1=_inc_pbuz1 
  inc.z str
  bne !+
  inc.z str+1
!:
  jmp __b1
}

    // code segment
.segment Code
  // printf_string
// Print a string value using a specific format
// Handles justification and min length
// void printf_string(void (*putc)(char), char *str, char format_min_length, char format_justify_left)
printf_string: {

    // constants

    // variables

    // [15] call printf_str
  // [7] phi from printf_string to printf_str [phi:printf_string->printf_str]
  // [7] phi screen#25 = screen#1 [phi:printf_string->printf_str#0] -- register_copy 
  // [7] phi printf_str::str#6 = main::name [phi:printf_string->printf_str#1] -- pbuz1=pbuc1 
  lda #<main.name
  sta.z printf_str.str
  lda #>main.name
  sta.z printf_str.str+1
  jsr printf_str
  // printf_string::@return
  // [16] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call printf_str
  // [7] phi from main to printf_str [phi:main->printf_str]
  // [7] phi screen#25 = (char *) 1024 [phi:main->printf_str#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [7] phi printf_str::str#6 = main::str [phi:main->printf_str#1] -- pbuz1=pbuc1 
  lda #<str
  sta.z printf_str.str
  lda #>str
  sta.z printf_str.str+1
  jsr printf_str
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call printf_string
  // [14] phi from main::@1 to printf_string [phi:main::@1->printf_string]
  jsr printf_string
  // [4] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [5] call printf_str
  // [7] phi from main::@2 to printf_str [phi:main::@2->printf_str]
  // [7] phi screen#25 = screen#1 [phi:main::@2->printf_str#0] -- register_copy 
  // [7] phi printf_str::str#6 = main::str1 [phi:main::@2->printf_str#1] -- pbuz1=pbuc1 
  lda #<str1
  sta.z printf_str.str
  lda #>str1
  sta.z printf_str.str+1
  jsr printf_str
  // main::@return
  // [6] return 
  rts
.segment Data
  name: .text "Jesper"
  .byte 0
.segment Data
  str: .text "Hello, I am "
  .byte 0
.segment Data
  str1: .text ". who are you?"
  .byte 0
}

    // File Data Internal or Ignore

