  // Commodore 64 PRG executable file
.file [name="printf-11.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests printf function call rewriting
// A simple number - with the printf-sub funtions in the same file.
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
  // [8] phi screen#1 = screen#27 [phi:printf_str/printf_str::@2->printf_str::@1#0] -- register_copy 
  // [8] phi printf_str::str#3 = printf_str::str#5 [phi:printf_str/printf_str::@2->printf_str::@1#1] -- register_copy 
  // printf_str::@1
__b1:
  // [9] if(0!=*printf_str::str#3) goto printf_str::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (str),y
  cmp #0
  bne __b2
  // printf_str::@return
  // [10] return 
  rts
  // printf_str::@2
__b2:
  // [11] *screen#1 = *printf_str::str#3 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (str),y
  sta (screen),y
  // [12] screen#0 = ++ screen#1 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [13] printf_str::str#0 = ++ printf_str::str#3 -- pbuz1=_inc_pbuz1 
  inc.z str
  bne !+
  inc.z str+1
!:
  jmp __b1
}

    // code segment
.segment Code
  // printf_uint
// Print an unsigned int using a specific format
// Always prints hexadecimals - ignores min_length and flags
// void printf_uint(void (*putc)(char), unsigned int uvalue, char format_min_length, char format_justify_left, char format_sign_always, char format_zero_padding, char format_upper_case, char format_radix)
printf_uint: {

    // constants

    // variables

  // [14] *screen#1 = *printf_hextab -- _deref_pbuz1=_deref_pbuc1 
  lda printf_hextab
  ldy #0
  sta (screen),y
  // [15] screen#2 = ++ screen#1 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [16] *screen#2 = *(printf_hextab+byte1 main::pct&$f) -- _deref_pbuz1=_deref_pbuc1 
  lda printf_hextab+((>main.pct)&$f)
  ldy #0
  sta (screen),y
  // [17] screen#3 = ++ screen#2 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [18] *screen#3 = *(printf_hextab+byte0 main::pct>>4) -- _deref_pbuz1=_deref_pbuc1 
  lda printf_hextab+((<main.pct)>>4)
  ldy #0
  sta (screen),y
  // [19] screen#4 = ++ screen#3 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [20] *screen#4 = *(printf_hextab+byte0 main::pct&$f) -- _deref_pbuz1=_deref_pbuc1 
  lda printf_hextab+((<main.pct)&$f)
  ldy #0
  sta (screen),y
  // [21] screen#17 = ++ screen#4 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // printf_uint::@return
  // [22] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label pct = $156

    // variables

    // [1] call printf_str
  // [7] phi from main to printf_str [phi:main->printf_str]
  // [7] phi screen#27 = (char *) 1024 [phi:main->printf_str#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [7] phi printf_str::str#5 = main::str [phi:main->printf_str#1] -- pbuz1=pbuc1 
  lda #<str
  sta.z printf_str.str
  lda #>str
  sta.z printf_str.str+1
  jsr printf_str
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call printf_uint
  jsr printf_uint
  // [4] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [5] call printf_str
  // [7] phi from main::@2 to printf_str [phi:main::@2->printf_str]
  // [7] phi screen#27 = screen#17 [phi:main::@2->printf_str#0] -- register_copy 
  // [7] phi printf_str::str#5 = main::str1 [phi:main::@2->printf_str#1] -- pbuz1=pbuc1 
  lda #<str1
  sta.z printf_str.str
  lda #>str1
  sta.z printf_str.str+1
  jsr printf_str
  // main::@return
  // [6] return 
  rts
.segment Data
  str: .text "Commodore is "
  .byte 0
.segment Data
  str1: .text " cool"
  .byte 0
}

    // File Data Internal or Ignore
.segment Data
  printf_hextab: .text "0123456789abcdef"

