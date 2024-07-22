  // Commodore 64 PRG executable file
.file [name="printf-lib.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
  // Global constants and variables

    // constants
  .label DECIMAL = $a
  .label HEXADECIMAL = $10
  .label char_test = 'T'
  .label STACK_BASE = $103

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [8] callexecute clrscr  -- call_var_near 
  jsr printf_lib.clrscr
  // [9] printf_str::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_str.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_str.putc+1
  // [10] printf_str::s = main::s -- pbuz1=pbuc1 
  lda #<s
  sta.z printf_lib.printf_str.s
  lda #>s
  sta.z printf_lib.printf_str.s+1
  // [11] callexecute printf_str  -- call_var_near 
  jsr printf_lib.printf_str
  // [12] printf_str::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_str.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_str.putc+1
  // [13] printf_str::s = main::s1 -- pbuz1=pbuc1 
  lda #<s1
  sta.z printf_lib.printf_str.s
  lda #>s1
  sta.z printf_lib.printf_str.s+1
  // [14] callexecute printf_str  -- call_var_near 
  jsr printf_lib.printf_str
  // [15] stackpush(char) = 'a' -- _stackpushbyte_=vbuc1 
  lda #'a'
  pha
  // [16] callexecute cputc  -- call_stack_near 
  jsr printf_lib.cputc
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [18] printf_str::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_str.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_str.putc+1
  // [19] printf_str::s = main::s2 -- pbuz1=pbuc1 
  lda #<s2
  sta.z printf_lib.printf_str.s
  lda #>s2
  sta.z printf_lib.printf_str.s+1
  // [20] callexecute printf_str  -- call_var_near 
  jsr printf_lib.printf_str
  // [21] printf_str::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_str.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_str.putc+1
  // [22] printf_str::s = main::s3 -- pbuz1=pbuc1 
  lda #<s3
  sta.z printf_lib.printf_str.s
  lda #>s3
  sta.z printf_lib.printf_str.s+1
  // [23] callexecute printf_str  -- call_var_near 
  jsr printf_lib.printf_str
  // [24] printf_uint::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_uint.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_uint.putc+1
  // [25] printf_uint::uvalue = 0 -- vwum1=vwuc1 
  lda #<0
  sta printf_lib.printf_uint.uvalue
  sta printf_lib.printf_uint.uvalue+1
  // [26] printf_uint::format_min_length = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_uint.format_min_length
  // [27] printf_uint::format_justify_left = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_uint.format_justify_left
  // [28] printf_uint::format_sign_always = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_uint.format_sign_always
  // [29] printf_uint::format_zero_padding = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_uint.format_zero_padding
  // [30] printf_uint::format_upper_case = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_uint.format_upper_case
  // [31] printf_uint::format_radix = DECIMAL -- vbum1=vbuc1 
  lda #DECIMAL
  sta printf_lib.printf_uint.format_radix
  // [32] callexecute printf_uint  -- call_var_near 
  jsr printf_lib.printf_uint
  // [33] printf_str::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_str.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_str.putc+1
  // [34] printf_str::s = main::s4 -- pbuz1=pbuc1 
  lda #<s4
  sta.z printf_lib.printf_str.s
  lda #>s4
  sta.z printf_lib.printf_str.s+1
  // [35] callexecute printf_str  -- call_var_near 
  jsr printf_lib.printf_str
  // [36] printf_uint::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_uint.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_uint.putc+1
  // [37] printf_uint::uvalue = (unsigned int)1<<$10-1 -- vwum1=vwuc1 
  lda #<(1<<$10)-1
  sta printf_lib.printf_uint.uvalue
  lda #>(1<<$10)-1
  sta printf_lib.printf_uint.uvalue+1
  // [38] printf_uint::format_min_length = 0 -- vbum1=vbuc1 
  lda #0
  sta printf_lib.printf_uint.format_min_length
  // [39] printf_uint::format_justify_left = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_uint.format_justify_left
  // [40] printf_uint::format_sign_always = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_uint.format_sign_always
  // [41] printf_uint::format_zero_padding = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_uint.format_zero_padding
  // [42] printf_uint::format_upper_case = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_uint.format_upper_case
  // [43] printf_uint::format_radix = DECIMAL -- vbum1=vbuc1 
  lda #DECIMAL
  sta printf_lib.printf_uint.format_radix
  // [44] callexecute printf_uint  -- call_var_near 
  jsr printf_lib.printf_uint
  // [45] printf_str::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_str.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_str.putc+1
  // [46] printf_str::s = main::s2 -- pbuz1=pbuc1 
  lda #<s2
  sta.z printf_lib.printf_str.s
  lda #>s2
  sta.z printf_lib.printf_str.s+1
  // [47] callexecute printf_str  -- call_var_near 
  jsr printf_lib.printf_str
  // [48] printf_str::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_str.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_str.putc+1
  // [49] printf_str::s = main::s6 -- pbuz1=pbuc1 
  lda #<s6
  sta.z printf_lib.printf_str.s
  lda #>s6
  sta.z printf_lib.printf_str.s+1
  // [50] callexecute printf_str  -- call_var_near 
  jsr printf_lib.printf_str
  // [51] printf_sint::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_sint.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_sint.putc+1
  // [52] printf_sint::value = (int)-1<<$f -- vwsm1=vwsc1 
  lda #<-(1<<$f)
  sta printf_lib.printf_sint.value
  lda #>-(1<<$f)
  sta printf_lib.printf_sint.value+1
  // [53] printf_sint::format_min_length = 0 -- vbum1=vbuc1 
  lda #0
  sta printf_lib.printf_sint.format_min_length
  // [54] printf_sint::format_justify_left = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_sint.format_justify_left
  // [55] printf_sint::format_sign_always = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_sint.format_sign_always
  // [56] printf_sint::format_zero_padding = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_sint.format_zero_padding
  // [57] printf_sint::format_upper_case = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_sint.format_upper_case
  // [58] printf_sint::format_radix = DECIMAL -- vbum1=vbuc1 
  lda #DECIMAL
  sta printf_lib.printf_sint.format_radix
  // [59] callexecute printf_sint  -- call_var_near 
  jsr printf_lib.printf_sint
  // [60] printf_str::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_str.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_str.putc+1
  // [61] printf_str::s = main::s4 -- pbuz1=pbuc1 
  lda #<s4
  sta.z printf_lib.printf_str.s
  lda #>s4
  sta.z printf_lib.printf_str.s+1
  // [62] callexecute printf_str  -- call_var_near 
  jsr printf_lib.printf_str
  // [63] printf_sint::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_sint.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_sint.putc+1
  // [64] printf_sint::value = (int)1<<$f-1 -- vwsm1=vwsc1 
  lda #<(1<<$f)-1
  sta printf_lib.printf_sint.value
  lda #>(1<<$f)-1
  sta printf_lib.printf_sint.value+1
  // [65] printf_sint::format_min_length = 0 -- vbum1=vbuc1 
  lda #0
  sta printf_lib.printf_sint.format_min_length
  // [66] printf_sint::format_justify_left = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_sint.format_justify_left
  // [67] printf_sint::format_sign_always = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_sint.format_sign_always
  // [68] printf_sint::format_zero_padding = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_sint.format_zero_padding
  // [69] printf_sint::format_upper_case = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_sint.format_upper_case
  // [70] printf_sint::format_radix = DECIMAL -- vbum1=vbuc1 
  lda #DECIMAL
  sta printf_lib.printf_sint.format_radix
  // [71] callexecute printf_sint  -- call_var_near 
  jsr printf_lib.printf_sint
  // [72] printf_str::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_str.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_str.putc+1
  // [73] printf_str::s = main::s2 -- pbuz1=pbuc1 
  lda #<s2
  sta.z printf_lib.printf_str.s
  lda #>s2
  sta.z printf_lib.printf_str.s+1
  // [74] callexecute printf_str  -- call_var_near 
  jsr printf_lib.printf_str
  // [75] printf_str::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_str.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_str.putc+1
  // [76] printf_str::s = main::s9 -- pbuz1=pbuc1 
  lda #<s9
  sta.z printf_lib.printf_str.s
  lda #>s9
  sta.z printf_lib.printf_str.s+1
  // [77] callexecute printf_str  -- call_var_near 
  jsr printf_lib.printf_str
  // [78] printf_ulong::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_ulong.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_ulong.putc+1
  // [79] printf_ulong::uvalue = 0 -- vdum1=vduc1 
  lda #<0
  sta printf_lib.printf_ulong.uvalue
  sta printf_lib.printf_ulong.uvalue+1
  lda #<0>>$10
  sta printf_lib.printf_ulong.uvalue+2
  lda #>0>>$10
  sta printf_lib.printf_ulong.uvalue+3
  // [80] printf_ulong::format_min_length = 0 -- vbum1=vbuc1 
  lda #0
  sta printf_lib.printf_ulong.format_min_length
  // [81] printf_ulong::format_justify_left = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_ulong.format_justify_left
  // [82] printf_ulong::format_sign_always = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_ulong.format_sign_always
  // [83] printf_ulong::format_zero_padding = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_ulong.format_zero_padding
  // [84] printf_ulong::format_upper_case = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_ulong.format_upper_case
  // [85] printf_ulong::format_radix = DECIMAL -- vbum1=vbuc1 
  lda #DECIMAL
  sta printf_lib.printf_ulong.format_radix
  // [86] callexecute printf_ulong  -- call_var_near 
  jsr printf_lib.printf_ulong
  // [87] printf_str::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_str.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_str.putc+1
  // [88] printf_str::s = main::s4 -- pbuz1=pbuc1 
  lda #<s4
  sta.z printf_lib.printf_str.s
  lda #>s4
  sta.z printf_lib.printf_str.s+1
  // [89] callexecute printf_str  -- call_var_near 
  jsr printf_lib.printf_str
  // [90] printf_ulong::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_ulong.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_ulong.putc+1
  // [91] printf_ulong::uvalue = 1<<$20-1 -- vdum1=vduc1 
  lda #<(1<<$20)-1
  sta printf_lib.printf_ulong.uvalue
  lda #>(1<<$20)-1
  sta printf_lib.printf_ulong.uvalue+1
  lda #<(1<<$20)-1>>$10
  sta printf_lib.printf_ulong.uvalue+2
  lda #>(1<<$20)-1>>$10
  sta printf_lib.printf_ulong.uvalue+3
  // [92] printf_ulong::format_min_length = 0 -- vbum1=vbuc1 
  lda #0
  sta printf_lib.printf_ulong.format_min_length
  // [93] printf_ulong::format_justify_left = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_ulong.format_justify_left
  // [94] printf_ulong::format_sign_always = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_ulong.format_sign_always
  // [95] printf_ulong::format_zero_padding = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_ulong.format_zero_padding
  // [96] printf_ulong::format_upper_case = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_ulong.format_upper_case
  // [97] printf_ulong::format_radix = DECIMAL -- vbum1=vbuc1 
  lda #DECIMAL
  sta printf_lib.printf_ulong.format_radix
  // [98] callexecute printf_ulong  -- call_var_near 
  jsr printf_lib.printf_ulong
  // [99] printf_str::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_str.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_str.putc+1
  // [100] printf_str::s = main::s2 -- pbuz1=pbuc1 
  lda #<s2
  sta.z printf_lib.printf_str.s
  lda #>s2
  sta.z printf_lib.printf_str.s+1
  // [101] callexecute printf_str  -- call_var_near 
  jsr printf_lib.printf_str
  // [102] printf_str::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_str.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_str.putc+1
  // [103] printf_str::s = main::s12 -- pbuz1=pbuc1 
  lda #<s12
  sta.z printf_lib.printf_str.s
  lda #>s12
  sta.z printf_lib.printf_str.s+1
  // [104] callexecute printf_str  -- call_var_near 
  jsr printf_lib.printf_str
  // [105] printf_slong::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_slong.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_slong.putc+1
  // [106] printf_slong::value = (long)-1<<$1f -- vdsm1=vdsc1 
  lda #<-(1<<$1f)
  sta printf_lib.printf_slong.value
  lda #>-(1<<$1f)
  sta printf_lib.printf_slong.value+1
  lda #<-(1<<$1f)>>$10
  sta printf_lib.printf_slong.value+2
  lda #>-(1<<$1f)>>$10
  sta printf_lib.printf_slong.value+3
  // [107] printf_slong::format_min_length = 0 -- vbum1=vbuc1 
  lda #0
  sta printf_lib.printf_slong.format_min_length
  // [108] printf_slong::format_justify_left = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_slong.format_justify_left
  // [109] printf_slong::format_sign_always = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_slong.format_sign_always
  // [110] printf_slong::format_zero_padding = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_slong.format_zero_padding
  // [111] printf_slong::format_upper_case = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_slong.format_upper_case
  // [112] printf_slong::format_radix = DECIMAL -- vbum1=vbuc1 
  lda #DECIMAL
  sta printf_lib.printf_slong.format_radix
  // [113] callexecute printf_slong  -- call_var_near 
  jsr printf_lib.printf_slong
  // [114] printf_str::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_str.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_str.putc+1
  // [115] printf_str::s = main::s4 -- pbuz1=pbuc1 
  lda #<s4
  sta.z printf_lib.printf_str.s
  lda #>s4
  sta.z printf_lib.printf_str.s+1
  // [116] callexecute printf_str  -- call_var_near 
  jsr printf_lib.printf_str
  // [117] printf_slong::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_slong.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_slong.putc+1
  // [118] printf_slong::value = (long)1<<$1f-1 -- vdsm1=vdsc1 
  lda #<(1<<$1f)-1
  sta printf_lib.printf_slong.value
  lda #>(1<<$1f)-1
  sta printf_lib.printf_slong.value+1
  lda #<(1<<$1f)-1>>$10
  sta printf_lib.printf_slong.value+2
  lda #>(1<<$1f)-1>>$10
  sta printf_lib.printf_slong.value+3
  // [119] printf_slong::format_min_length = 0 -- vbum1=vbuc1 
  lda #0
  sta printf_lib.printf_slong.format_min_length
  // [120] printf_slong::format_justify_left = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_slong.format_justify_left
  // [121] printf_slong::format_sign_always = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_slong.format_sign_always
  // [122] printf_slong::format_zero_padding = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_slong.format_zero_padding
  // [123] printf_slong::format_upper_case = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_slong.format_upper_case
  // [124] printf_slong::format_radix = DECIMAL -- vbum1=vbuc1 
  lda #DECIMAL
  sta printf_lib.printf_slong.format_radix
  // [125] callexecute printf_slong  -- call_var_near 
  jsr printf_lib.printf_slong
  // [126] printf_str::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_str.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_str.putc+1
  // [127] printf_str::s = main::s2 -- pbuz1=pbuc1 
  lda #<s2
  sta.z printf_lib.printf_str.s
  lda #>s2
  sta.z printf_lib.printf_str.s+1
  // [128] callexecute printf_str  -- call_var_near 
  jsr printf_lib.printf_str
  // [129] printf_str::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_str.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_str.putc+1
  // [130] printf_str::s = main::s15 -- pbuz1=pbuc1 
  lda #<s15
  sta.z printf_lib.printf_str.s
  lda #>s15
  sta.z printf_lib.printf_str.s+1
  // [131] callexecute printf_str  -- call_var_near 
  jsr printf_lib.printf_str
  // [132] printf_uchar::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_uchar.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_uchar.putc+1
  // [133] printf_uchar::uvalue = 0 -- vbum1=vbuc1 
  lda #0
  sta printf_lib.printf_uchar.uvalue
  // [134] printf_uchar::format_min_length = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_uchar.format_min_length
  // [135] printf_uchar::format_justify_left = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_uchar.format_justify_left
  // [136] printf_uchar::format_sign_always = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_uchar.format_sign_always
  // [137] printf_uchar::format_zero_padding = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_uchar.format_zero_padding
  // [138] printf_uchar::format_upper_case = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_uchar.format_upper_case
  // [139] printf_uchar::format_radix = DECIMAL -- vbum1=vbuc1 
  lda #DECIMAL
  sta printf_lib.printf_uchar.format_radix
  // [140] callexecute printf_uchar  -- call_var_near 
  jsr printf_lib.printf_uchar
  // [141] printf_str::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_str.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_str.putc+1
  // [142] printf_str::s = main::s4 -- pbuz1=pbuc1 
  lda #<s4
  sta.z printf_lib.printf_str.s
  lda #>s4
  sta.z printf_lib.printf_str.s+1
  // [143] callexecute printf_str  -- call_var_near 
  jsr printf_lib.printf_str
  // [144] printf_uchar::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_uchar.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_uchar.putc+1
  // [145] printf_uchar::uvalue = 1<<8-1 -- vbum1=vbuc1 
  lda #(1<<8)-1
  sta printf_lib.printf_uchar.uvalue
  // [146] printf_uchar::format_min_length = 0 -- vbum1=vbuc1 
  lda #0
  sta printf_lib.printf_uchar.format_min_length
  // [147] printf_uchar::format_justify_left = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_uchar.format_justify_left
  // [148] printf_uchar::format_sign_always = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_uchar.format_sign_always
  // [149] printf_uchar::format_zero_padding = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_uchar.format_zero_padding
  // [150] printf_uchar::format_upper_case = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_uchar.format_upper_case
  // [151] printf_uchar::format_radix = DECIMAL -- vbum1=vbuc1 
  lda #DECIMAL
  sta printf_lib.printf_uchar.format_radix
  // [152] callexecute printf_uchar  -- call_var_near 
  jsr printf_lib.printf_uchar
  // [153] printf_str::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_str.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_str.putc+1
  // [154] printf_str::s = main::s2 -- pbuz1=pbuc1 
  lda #<s2
  sta.z printf_lib.printf_str.s
  lda #>s2
  sta.z printf_lib.printf_str.s+1
  // [155] callexecute printf_str  -- call_var_near 
  jsr printf_lib.printf_str
  // [156] printf_str::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_str.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_str.putc+1
  // [157] printf_str::s = main::s18 -- pbuz1=pbuc1 
  lda #<s18
  sta.z printf_lib.printf_str.s
  lda #>s18
  sta.z printf_lib.printf_str.s+1
  // [158] callexecute printf_str  -- call_var_near 
  jsr printf_lib.printf_str
  // [159] printf_schar::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_schar.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_schar.putc+1
  // [160] printf_schar::value = (signed char)-1<<7 -- vbsm1=vbsc1 
  lda #-(1<<7)
  sta printf_lib.printf_schar.value
  // [161] printf_schar::format_min_length = 0 -- vbum1=vbuc1 
  lda #0
  sta printf_lib.printf_schar.format_min_length
  // [162] printf_schar::format_justify_left = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_schar.format_justify_left
  // [163] printf_schar::format_sign_always = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_schar.format_sign_always
  // [164] printf_schar::format_zero_padding = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_schar.format_zero_padding
  // [165] printf_schar::format_upper_case = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_schar.format_upper_case
  // [166] printf_schar::format_radix = DECIMAL -- vbum1=vbuc1 
  lda #DECIMAL
  sta printf_lib.printf_schar.format_radix
  // [167] callexecute printf_schar  -- call_var_near 
  jsr printf_lib.printf_schar
  // [168] printf_str::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_str.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_str.putc+1
  // [169] printf_str::s = main::s4 -- pbuz1=pbuc1 
  lda #<s4
  sta.z printf_lib.printf_str.s
  lda #>s4
  sta.z printf_lib.printf_str.s+1
  // [170] callexecute printf_str  -- call_var_near 
  jsr printf_lib.printf_str
  // [171] printf_schar::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_schar.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_schar.putc+1
  // [172] printf_schar::value = (signed char)1<<7-1 -- vbsm1=vbsc1 
  lda #(1<<7)-1
  sta printf_lib.printf_schar.value
  // [173] printf_schar::format_min_length = 0 -- vbum1=vbuc1 
  lda #0
  sta printf_lib.printf_schar.format_min_length
  // [174] printf_schar::format_justify_left = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_schar.format_justify_left
  // [175] printf_schar::format_sign_always = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_schar.format_sign_always
  // [176] printf_schar::format_zero_padding = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_schar.format_zero_padding
  // [177] printf_schar::format_upper_case = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_schar.format_upper_case
  // [178] printf_schar::format_radix = DECIMAL -- vbum1=vbuc1 
  lda #DECIMAL
  sta printf_lib.printf_schar.format_radix
  // [179] callexecute printf_schar  -- call_var_near 
  jsr printf_lib.printf_schar
  // [180] printf_str::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_str.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_str.putc+1
  // [181] printf_str::s = main::s2 -- pbuz1=pbuc1 
  lda #<s2
  sta.z printf_lib.printf_str.s
  lda #>s2
  sta.z printf_lib.printf_str.s+1
  // [182] callexecute printf_str  -- call_var_near 
  jsr printf_lib.printf_str
  // [183] printf_str::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_str.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_str.putc+1
  // [184] printf_str::s = main::s21 -- pbuz1=pbuc1 
  lda #<s21
  sta.z printf_lib.printf_str.s
  lda #>s21
  sta.z printf_lib.printf_str.s+1
  // [185] callexecute printf_str  -- call_var_near 
  jsr printf_lib.printf_str
  // [186] printf_uint::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_uint.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_uint.putc+1
  // [187] printf_uint::uvalue = 0 -- vwum1=vwuc1 
  lda #<0
  sta printf_lib.printf_uint.uvalue
  sta printf_lib.printf_uint.uvalue+1
  // [188] printf_uint::format_min_length = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_uint.format_min_length
  // [189] printf_uint::format_justify_left = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_uint.format_justify_left
  // [190] printf_uint::format_sign_always = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_uint.format_sign_always
  // [191] printf_uint::format_zero_padding = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_uint.format_zero_padding
  // [192] printf_uint::format_upper_case = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_uint.format_upper_case
  // [193] printf_uint::format_radix = HEXADECIMAL -- vbum1=vbuc1 
  lda #HEXADECIMAL
  sta printf_lib.printf_uint.format_radix
  // [194] callexecute printf_uint  -- call_var_near 
  jsr printf_lib.printf_uint
  // [195] printf_str::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_str.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_str.putc+1
  // [196] printf_str::s = main::s4 -- pbuz1=pbuc1 
  lda #<s4
  sta.z printf_lib.printf_str.s
  lda #>s4
  sta.z printf_lib.printf_str.s+1
  // [197] callexecute printf_str  -- call_var_near 
  jsr printf_lib.printf_str
  // [198] printf_uint::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_uint.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_uint.putc+1
  // [199] printf_uint::uvalue = (unsigned int)(char *) 65535 -- vwum1=vwuc1 
  lda #<$ffff
  sta printf_lib.printf_uint.uvalue
  lda #>$ffff
  sta printf_lib.printf_uint.uvalue+1
  // [200] printf_uint::format_min_length = 0 -- vbum1=vbuc1 
  lda #0
  sta printf_lib.printf_uint.format_min_length
  // [201] printf_uint::format_justify_left = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_uint.format_justify_left
  // [202] printf_uint::format_sign_always = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_uint.format_sign_always
  // [203] printf_uint::format_zero_padding = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_uint.format_zero_padding
  // [204] printf_uint::format_upper_case = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_uint.format_upper_case
  // [205] printf_uint::format_radix = HEXADECIMAL -- vbum1=vbuc1 
  lda #HEXADECIMAL
  sta printf_lib.printf_uint.format_radix
  // [206] callexecute printf_uint  -- call_var_near 
  jsr printf_lib.printf_uint
  // [207] printf_str::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_str.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_str.putc+1
  // [208] printf_str::s = main::s2 -- pbuz1=pbuc1 
  lda #<s2
  sta.z printf_lib.printf_str.s
  lda #>s2
  sta.z printf_lib.printf_str.s+1
  // [209] callexecute printf_str  -- call_var_near 
  jsr printf_lib.printf_str
  // [210] printf_str::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_str.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_str.putc+1
  // [211] printf_str::s = main::s24 -- pbuz1=pbuc1 
  lda #<s24
  sta.z printf_lib.printf_str.s
  lda #>s24
  sta.z printf_lib.printf_str.s+1
  // [212] callexecute printf_str  -- call_var_near 
  jsr printf_lib.printf_str
  // [213] printf_uchar::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_uchar.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_uchar.putc+1
  // [214] printf_uchar::uvalue = char_test -- vbum1=vbuc1 
  lda #char_test
  sta printf_lib.printf_uchar.uvalue
  // [215] printf_uchar::format_min_length = 3 -- vbum1=vbuc1 
  lda #3
  sta printf_lib.printf_uchar.format_min_length
  // [216] printf_uchar::format_justify_left = 0 -- vbum1=vbuc1 
  lda #0
  sta printf_lib.printf_uchar.format_justify_left
  // [217] printf_uchar::format_sign_always = 0 -- vbum1=vbuc1 
  sta printf_lib.printf_uchar.format_sign_always
  // [218] printf_uchar::format_zero_padding = 1 -- vbum1=vbuc1 
  lda #1
  sta printf_lib.printf_uchar.format_zero_padding
  // [219] printf_uchar::format_upper_case = 0 -- vbum1=vbuc1 
  lda #0
  sta printf_lib.printf_uchar.format_upper_case
  // [220] printf_uchar::format_radix = HEXADECIMAL -- vbum1=vbuc1 
  lda #HEXADECIMAL
  sta printf_lib.printf_uchar.format_radix
  // [221] callexecute printf_uchar  -- call_var_near 
  jsr printf_lib.printf_uchar
  // [222] printf_str::putc = &cputc -- pprz1=pprc1 
  lda #<printf_lib.cputc
  sta.z printf_lib.printf_str.putc
  lda #>printf_lib.cputc
  sta.z printf_lib.printf_str.putc+1
  // [223] printf_str::s = main::s2 -- pbuz1=pbuc1 
  lda #<s2
  sta.z printf_lib.printf_str.s
  lda #>s2
  sta.z printf_lib.printf_str.s+1
  // [224] callexecute printf_str  -- call_var_near 
  jsr printf_lib.printf_str
  // main::@return
  // [225] return 
  rts
.segment Data
  s: .text @"demonstration of printf library\n\n"
  .byte 0
.segment Data
  s1: .text "char = "
  .byte 0
.segment Data
  s2: .text @"\n"
  .byte 0
.segment Data
  s3: .text "unsigned int = "
  .byte 0
.segment Data
  s4: .text " to "
  .byte 0
.segment Data
  s6: .text "signed int = "
  .byte 0
.segment Data
  s9: .text "unsigned long = "
  .byte 0
.segment Data
  s12: .text "signed long = "
  .byte 0
.segment Data
  s15: .text "unsigned char = "
  .byte 0
.segment Data
  s18: .text "signed char = "
  .byte 0
.segment Data
  s21: .text "pointer address = "
  .byte 0
.segment Data
  s24: .text "hexadecimal char = "
  .byte 0
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // [1] phi from __start to __start::__init1 [phi:__start->__start::__init1]
  // __start::__init1
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call __printf_lib_start
  // [244] phi from __start::@1 to __printf_lib_start [phi:__start::@1->__printf_lib_start]
  jsr printf_lib.__printf_lib_start
  // [4] phi from __start::@1 to __start::@2 [phi:__start::@1->__start::@2]
  // __start::@2
  // [5] callexecute main  -- call_vprc1 
  jsr main
  // __start::@return
  // [6] return 
  rts
}

    // File Data Internal or Ignore

.namespace printf_lib {
    // File Comments
/* Generate a library for printing. */
  // Global constants and variables

    // constants
  .label LIGHT_BLUE = $e
  .label BINARY = 2
  .label OCTAL = 8
  .label DECIMAL = $a
  .label HEXADECIMAL = $10
  .label OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS = 1
  .label STACK_BASE = $103
  .label SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER = $c
  /// Color Ram
  .label COLORRAM = $d800
  /// Default address of screen character matrix
  .label DEFAULT_SCREEN = $400

    // variables

  .label conio_line_color = 2
  .label conio_line_text = 4
    // code segment
.segment Code
  // clrscr
// clears the screen and moves the cursor to the upper left-hand corner of the screen.
// void printf_lib.clrscr()
clrscr: {

    // constants

    // variables

  .label line_cols = 6
  .label line_text = $a
    // [215] phi from clrscr to clrscr::@1 [phi:clrscr->clrscr::@1]
  // [215] phi clrscr::line_cols#5 = COLORRAM [phi:clrscr->clrscr::@1#0] -- pbuz1=pbuc1 
  lda #<COLORRAM
  sta.z line_cols
  lda #>COLORRAM
  sta.z line_cols+1
  // [215] phi clrscr::line_text#5 = DEFAULT_SCREEN [phi:clrscr->clrscr::@1#1] -- pbuz1=pbuc1 
  lda #<DEFAULT_SCREEN
  sta.z line_text
  lda #>DEFAULT_SCREEN
  sta.z line_text+1
  // [215] phi clrscr::l#2 = 0 [phi:clrscr->clrscr::@1#2] -- vbuxx=vbuc1 
  ldx #0
  // clrscr::@1
__b1:
  // [216] if(clrscr::l#2<$19) goto clrscr::@3 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19
  bcc __b2
  // clrscr::@2
  // [217] conio_cursor_x = 0 -- vbum1=vbuc1 
  lda #0
  sta conio_cursor_x
  // [218] conio_cursor_y = 0 -- vbum1=vbuc1 
  sta conio_cursor_y
  // [219] conio_line_text = DEFAULT_SCREEN -- pbuz1=pbuc1 
  lda #<DEFAULT_SCREEN
  sta.z conio_line_text
  lda #>DEFAULT_SCREEN
  sta.z conio_line_text+1
  // [220] conio_line_color = COLORRAM -- pbuz1=pbuc1 
  lda #<COLORRAM
  sta.z conio_line_color
  lda #>COLORRAM
  sta.z conio_line_color+1
  // clrscr::@return
  // [221] return 
  rts
  // [222] phi from clrscr::@1 to clrscr::@3 [phi:clrscr::@1->clrscr::@3]
__b2:
  // [222] phi clrscr::c#2 = 0 [phi:clrscr::@1->clrscr::@3#0] -- vbuyy=vbuc1 
  ldy #0
  // clrscr::@3
__b3:
  // [223] if(clrscr::c#2<$28) goto clrscr::@4 -- vbuyy_lt_vbuc1_then_la1 
  cpy #$28
  bcc __b4
  // clrscr::@5
  // [224] clrscr::line_text#1 = clrscr::line_text#5 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z line_text
  sta.z line_text
  bcc !+
  inc.z line_text+1
!:
  // [225] clrscr::line_cols#1 = clrscr::line_cols#5 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z line_cols
  sta.z line_cols
  bcc !+
  inc.z line_cols+1
!:
  // [226] clrscr::l#1 = ++ clrscr::l#2 -- vbuxx=_inc_vbuxx 
  inx
  // [215] phi from clrscr::@5 to clrscr::@1 [phi:clrscr::@5->clrscr::@1]
  // [215] phi clrscr::line_cols#5 = clrscr::line_cols#1 [phi:clrscr::@5->clrscr::@1#0] -- register_copy 
  // [215] phi clrscr::line_text#5 = clrscr::line_text#1 [phi:clrscr::@5->clrscr::@1#1] -- register_copy 
  // [215] phi clrscr::l#2 = clrscr::l#1 [phi:clrscr::@5->clrscr::@1#2] -- register_copy 
  jmp __b1
  // clrscr::@4
__b4:
  // [227] clrscr::line_text#5[clrscr::c#2] = ' ' -- pbuz1_derefidx_vbuyy=vbuc1 
  lda #' '
  sta (line_text),y
  // [228] clrscr::line_cols#5[clrscr::c#2] = conio_textcolor -- pbuz1_derefidx_vbuyy=vbum2 
  lda conio_textcolor
  sta (line_cols),y
  // [229] clrscr::c#1 = ++ clrscr::c#2 -- vbuyy=_inc_vbuyy 
  iny
  // [222] phi from clrscr::@4 to clrscr::@3 [phi:clrscr::@4->clrscr::@3]
  // [222] phi clrscr::c#2 = clrscr::c#1 [phi:clrscr::@4->clrscr::@3#0] -- register_copy 
  jmp __b3
}

    // code segment
.segment Code
  // gotoxy
// Set the cursor to the specified position
// void printf_lib.gotoxy(__mem() char x, __mem() char y)
gotoxy: {

    // constants

    // variables

  .label gotoxy__5 = 6
  .label gotoxy__6 = 8
    // [199] if(gotoxy::y<$19+1) goto gotoxy::@1 -- vbum1_lt_vbuc1_then_la1 
  lda y
  cmp #$19+1
  bcc __b1
  // gotoxy::@3
  // [200] gotoxy::y = 0 -- vbum1=vbuc1 
  lda #0
  sta y
  // gotoxy::@1
__b1:
  // [201] if(gotoxy::x<$28) goto gotoxy::@2 -- vbum1_lt_vbuc1_then_la1 
  lda x
  cmp #$28
  bcc __b2
  // gotoxy::@4
  // [202] gotoxy::x = 0 -- vbum1=vbuc1 
  lda #0
  sta x
  // gotoxy::@2
__b2:
  // [203] conio_cursor_x = gotoxy::x -- vbum1=vbum2 
  lda x
  sta conio_cursor_x
  // [204] conio_cursor_y = gotoxy::y -- vbum1=vbum2 
  lda y
  sta conio_cursor_y
  // [205] gotoxy::$7 = (unsigned int)gotoxy::y -- vwum1=_word_vbum2 
  lda y
  sta gotoxy__7
  lda #0
  sta gotoxy__7+1
  // [206] gotoxy::$8 = gotoxy::$7 << 2 -- vwum1=vwum2_rol_2 
  lda gotoxy__7
  asl
  sta gotoxy__8
  lda gotoxy__7+1
  rol
  sta gotoxy__8+1
  asl gotoxy__8
  rol gotoxy__8+1
  // [207] gotoxy::$9 = gotoxy::$8 + gotoxy::$7 -- vwum1=vwum2_plus_vwum1 
  clc
  lda gotoxy__9
  adc gotoxy__8
  sta gotoxy__9
  lda gotoxy__9+1
  adc gotoxy__8+1
  sta gotoxy__9+1
  // [208] gotoxy::line_offset#0 = gotoxy::$9 << 3 -- vwum1=vwum1_rol_3 
  asl line_offset
  rol line_offset+1
  asl line_offset
  rol line_offset+1
  asl line_offset
  rol line_offset+1
  // [209] gotoxy::$5 = DEFAULT_SCREEN + gotoxy::line_offset#0 -- pbuz1=pbuc1_plus_vwum2 
  lda line_offset
  clc
  adc #<DEFAULT_SCREEN
  sta.z gotoxy__5
  lda line_offset+1
  adc #>DEFAULT_SCREEN
  sta.z gotoxy__5+1
  // [210] conio_line_text = gotoxy::$5 -- pbuz1=pbuz2 
  lda.z gotoxy__5
  sta.z conio_line_text
  lda.z gotoxy__5+1
  sta.z conio_line_text+1
  // [211] gotoxy::$6 = COLORRAM + gotoxy::line_offset#0 -- pbuz1=pbuc1_plus_vwum2 
  lda line_offset
  clc
  adc #<COLORRAM
  sta.z gotoxy__6
  lda line_offset+1
  adc #>COLORRAM
  sta.z gotoxy__6+1
  // [212] conio_line_color = gotoxy::$6 -- pbuz1=pbuz2 
  lda.z gotoxy__6
  sta.z conio_line_color
  lda.z gotoxy__6+1
  sta.z conio_line_color+1
  // gotoxy::@return
  // [213] return 
  rts
.segment Data
  x: .byte 0
.segment Data
  y: .byte 0
.segment Data
  gotoxy__7: .word 0
.segment Data
  .label line_offset = gotoxy__7
.segment Data
  gotoxy__8: .word 0
.segment Data
  .label gotoxy__9 = gotoxy__7
}

    // code segment
.segment Code
  // cputc
// Output one character at the current cursor position
// Moves the cursor forward. Scrolls the entire screen if needed
// void printf_lib.cputc(__register(A) char c)
cputc: {

    // constants
  .const OFFSET_STACK_C = 0

    // variables

    // [177] cputc::c#0 = stackidx(char,cputc::OFFSET_STACK_C) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_C,x
  // [178] if(cputc::c#0==' ') goto cputc::@1 -- vbuaa_eq_vbuc1_then_la1 
  cmp #'\n'
  beq __b1
  // cputc::@2
  // [179] conio_line_text[conio_cursor_x] = cputc::c#0 -- pbuz1_derefidx_vbum2=vbuaa 
  ldy conio_cursor_x
  sta (conio_line_text),y
  // [180] conio_line_color[conio_cursor_x] = conio_textcolor -- pbuz1_derefidx_vbum2=vbum3 
  lda conio_textcolor
  sta (conio_line_color),y
  // [181] conio_cursor_x = ++ conio_cursor_x -- vbum1=_inc_vbum1 
  inc conio_cursor_x
  // [182] if(conio_cursor_x!=$28) goto cputc::@return -- vbum1_neq_vbuc1_then_la1 
  lda #$28
  cmp conio_cursor_x
  bne __breturn
  // [183] phi from cputc::@2 to cputc::@3 [phi:cputc::@2->cputc::@3]
  // cputc::@3
  // [184] callexecute cputln  -- call_var_near 
  jsr printf_lib.cputln
  // cputc::@return
__breturn:
  // [185] return 
  rts
  // [186] phi from cputc to cputc::@1 [phi:cputc->cputc::@1]
  // cputc::@1
__b1:
  // [187] callexecute cputln  -- call_var_near 
  jsr printf_lib.cputln
  rts
}

    // code segment
.segment Code
  // cputln
// Print a newline
// void printf_lib.cputln()
cputln: {

    // constants

    // variables

    // [171] conio_line_text = conio_line_text + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z conio_line_text
  sta.z conio_line_text
  bcc !+
  inc.z conio_line_text+1
!:
  // [172] conio_line_color = conio_line_color + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z conio_line_color
  sta.z conio_line_color
  bcc !+
  inc.z conio_line_color+1
!:
  // [173] conio_cursor_x = 0 -- vbum1=vbuc1 
  lda #0
  sta conio_cursor_x
  // [174] conio_cursor_y = ++ conio_cursor_y -- vbum1=_inc_vbum1 
  inc conio_cursor_y
  // [175] call cscroll
  jsr cscroll
  // cputln::@return
  // [176] return 
  rts
}

    // code segment
.segment Code
  // memcpy
// Copy block of memory (forwards)
// Copies the values of num bytes from the location pointed to by source directly to the memory block pointed to by destination.
// void * memcpy(__zp(2) void *destination, __zp(4) void *source, unsigned int num)
memcpy: {

    // constants

    // variables

  .label destination = $a
  .label dst = $a
  .label source = $c
  .label src = $c
  .label src_end = 8
    // [426] memcpy::src_end#0 = (char *)memcpy::source#2 + (unsigned int)$19*$28-$28 -- pbuz1=pbuz2_plus_vwuc1 
  lda.z source
  clc
  adc #<$19*$28-$28
  sta.z src_end
  lda.z source+1
  adc #>$19*$28-$28
  sta.z src_end+1
  // [427] memcpy::src#4 = (char *)memcpy::source#2
  // [428] memcpy::dst#4 = (char *)memcpy::destination#2
  // [429] phi from memcpy memcpy::@2 to memcpy::@1 [phi:memcpy/memcpy::@2->memcpy::@1]
  // [429] phi memcpy::dst#2 = memcpy::dst#4 [phi:memcpy/memcpy::@2->memcpy::@1#0] -- register_copy 
  // [429] phi memcpy::src#2 = memcpy::src#4 [phi:memcpy/memcpy::@2->memcpy::@1#1] -- register_copy 
  // memcpy::@1
__b1:
  // [430] if(memcpy::src#2!=memcpy::src_end#0) goto memcpy::@2 -- pbuz1_neq_pbuz2_then_la1 
  lda.z src+1
  cmp.z src_end+1
  bne __b2
  lda.z src
  cmp.z src_end
  bne __b2
  // memcpy::@return
  // [431] return 
  rts
  // memcpy::@2
__b2:
  // [432] *memcpy::dst#2 = *memcpy::src#2 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (src),y
  sta (dst),y
  // [433] memcpy::dst#1 = ++ memcpy::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [434] memcpy::src#1 = ++ memcpy::src#2 -- pbuz1=_inc_pbuz1 
  inc.z src
  bne !+
  inc.z src+1
!:
  jmp __b1
}

    // code segment
.segment Code
  // memset
// Copies the character c (an unsigned char) to the first num characters of the object pointed to by the argument str.
// void * memset(__zp(2) void *str, __register(X) char c, unsigned int num)
memset: {

    // constants

    // variables

  .label dst = $a
  .label end = $c
  .label str = $a
    // memset::@1
  // [436] memset::end#0 = (char *)memset::str#3 + $28 -- pbuz1=pbuz2_plus_vbuc1 
  lda #$28
  clc
  adc.z str
  sta.z end
  lda #0
  adc.z str+1
  sta.z end+1
  // [437] memset::dst#4 = (char *)memset::str#3
  // [438] phi from memset::@1 memset::@3 to memset::@2 [phi:memset::@1/memset::@3->memset::@2]
  // [438] phi memset::dst#2 = memset::dst#4 [phi:memset::@1/memset::@3->memset::@2#0] -- register_copy 
  // memset::@2
__b2:
  // [439] if(memset::dst#2!=memset::end#0) goto memset::@3 -- pbuz1_neq_pbuz2_then_la1 
  lda.z dst+1
  cmp.z end+1
  bne __b3
  lda.z dst
  cmp.z end
  bne __b3
  // memset::@return
  // [440] return 
  rts
  // memset::@3
__b3:
  // [441] *memset::dst#2 = memset::c#4 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (dst),y
  // [442] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  jmp __b2
}

    // code segment
.segment Code
  // strlen
// Computes the length of the string str up to but not including the terminating null character.
// __mem() unsigned int strlen(__zp(2) char *str)
strlen: {

    // constants

    // variables

  .label str = $a
    // [388] phi from strlen to strlen::@1 [phi:strlen->strlen::@1]
  // [388] phi strlen::len#2 = 0 [phi:strlen->strlen::@1#0] -- vwum1=vwuc1 
  lda #<0
  sta len
  sta len+1
  // [388] phi strlen::str#2 = (char *)&printf_number_buffer::buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:strlen->strlen::@1#1] -- pbuz1=pbuc1 
  lda #<printf_number_buffer.buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z str
  lda #>printf_number_buffer.buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z str+1
  // strlen::@1
__b1:
  // [389] if(0!=*strlen::str#2) goto strlen::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (str),y
  cmp #0
  bne __b2
  // strlen::@return
  // [390] return 
  rts
  // strlen::@2
__b2:
  // [391] strlen::len#1 = ++ strlen::len#2 -- vwum1=_inc_vwum1 
  inc len
  bne !+
  inc len+1
!:
  // [392] strlen::str#0 = ++ strlen::str#2 -- pbuz1=_inc_pbuz1 
  inc.z str
  bne !+
  inc.z str+1
!:
  // [388] phi from strlen::@2 to strlen::@1 [phi:strlen::@2->strlen::@1]
  // [388] phi strlen::len#2 = strlen::len#1 [phi:strlen::@2->strlen::@1#0] -- register_copy 
  // [388] phi strlen::str#2 = strlen::str#0 [phi:strlen::@2->strlen::@1#1] -- register_copy 
  jmp __b1
.segment Data
  len: .word 0
.segment Data
  .label return = len
}

    // code segment
.segment Code
  // toupper
// Convert lowercase alphabet to uppercase
// Returns uppercase equivalent to c, if such value exists, else c remains unchanged
// __register(A) char toupper(__register(A) char ch)
toupper: {

    // constants

    // variables

    // [443] if(toupper::ch#0<'a') goto toupper::@return -- vbuaa_lt_vbuc1_then_la1 
  cmp #'a'
  bcc __breturn
  // toupper::@2
  // [444] if(toupper::ch#0<='z') goto toupper::@1 -- vbuaa_le_vbuc1_then_la1 
  cmp #'z'
  bcc __b1
  beq __b1
  // [446] phi from toupper toupper::@1 toupper::@2 to toupper::@return [phi:toupper/toupper::@1/toupper::@2->toupper::@return]
  // [446] phi toupper::return#2 = toupper::ch#0 [phi:toupper/toupper::@1/toupper::@2->toupper::@return#0] -- register_copy 
  rts
  // toupper::@1
__b1:
  // [445] toupper::return#0 = toupper::ch#0 + 'A'-'a' -- vbuaa=vbuaa_plus_vbuc1 
  clc
  adc #'A'-'a'
  // toupper::@return
__breturn:
  // [447] return 
  rts
}

    // code segment
.segment Code
  // strupr
// Converts a string to uppercase.
// char * strupr(char *str)
strupr: {

    // constants
  .label str = printf_number_buffer.buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS

    // variables

  .label src = $a
    // [402] phi from strupr to strupr::@1 [phi:strupr->strupr::@1]
  // [402] phi strupr::src#2 = strupr::str#0 [phi:strupr->strupr::@1#0] -- pbuz1=pbuc1 
  lda #<str
  sta.z src
  lda #>str
  sta.z src+1
  // strupr::@1
__b1:
  // [403] if(0!=*strupr::src#2) goto strupr::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (src),y
  cmp #0
  bne __b2
  // strupr::@return
  // [404] return 
  rts
  // strupr::@2
__b2:
  // [405] toupper::ch#0 = *strupr::src#2 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (src),y
  // [406] call toupper
  jsr toupper
  // [407] toupper::return#3 = toupper::return#2
  // strupr::@3
  // [408] strupr::$0 = toupper::return#3
  // [409] *strupr::src#2 = strupr::$0 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (src),y
  // [410] strupr::src#1 = ++ strupr::src#2 -- pbuz1=_inc_pbuz1 
  inc.z src
  bne !+
  inc.z src+1
!:
  // [402] phi from strupr::@3 to strupr::@1 [phi:strupr::@3->strupr::@1]
  // [402] phi strupr::src#2 = strupr::src#1 [phi:strupr::@3->strupr::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // cscroll
// Scroll the entire screen if the cursor is beyond the last line
// void cscroll()
cscroll: {

    // constants

    // variables

    // [363] if(conio_cursor_y!=$19) goto cscroll::@return -- vbum1_neq_vbuc1_then_la1 
  lda #$19
  cmp conio_cursor_y
  bne __breturn
  // cscroll::@1
  // [364] if(0!=conio_scroll_enable) goto cscroll::@3 -- 0_neq_vbum1_then_la1 
  lda conio_scroll_enable
  bne __b3
  // cscroll::@2
  // [365] gotoxy::x = 0 -- vbum1=vbuc1 
  lda #0
  sta printf_lib.gotoxy.x
  // [366] gotoxy::y = 0 -- vbum1=vbuc1 
  sta printf_lib.gotoxy.y
  // [367] callexecute gotoxy  -- call_var_near 
  jsr printf_lib.gotoxy
  // cscroll::@return
__breturn:
  // [368] return 
  rts
  // [369] phi from cscroll::@1 to cscroll::@3 [phi:cscroll::@1->cscroll::@3]
  // cscroll::@3
__b3:
  // [370] call memcpy
  // [425] phi from cscroll::@3 to memcpy [phi:cscroll::@3->memcpy]
  // [425] phi memcpy::destination#2 = (void *)DEFAULT_SCREEN [phi:cscroll::@3->memcpy#0] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN
  sta.z memcpy.destination
  lda #>DEFAULT_SCREEN
  sta.z memcpy.destination+1
  // [425] phi memcpy::source#2 = (void *)DEFAULT_SCREEN+$28 [phi:cscroll::@3->memcpy#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN+$28
  sta.z memcpy.source
  lda #>DEFAULT_SCREEN+$28
  sta.z memcpy.source+1
  jsr memcpy
  // [371] phi from cscroll::@3 to cscroll::@4 [phi:cscroll::@3->cscroll::@4]
  // cscroll::@4
  // [372] call memcpy
  // [425] phi from cscroll::@4 to memcpy [phi:cscroll::@4->memcpy]
  // [425] phi memcpy::destination#2 = (void *)COLORRAM [phi:cscroll::@4->memcpy#0] -- pvoz1=pvoc1 
  lda #<COLORRAM
  sta.z memcpy.destination
  lda #>COLORRAM
  sta.z memcpy.destination+1
  // [425] phi memcpy::source#2 = (void *)COLORRAM+$28 [phi:cscroll::@4->memcpy#1] -- pvoz1=pvoc1 
  lda #<COLORRAM+$28
  sta.z memcpy.source
  lda #>COLORRAM+$28
  sta.z memcpy.source+1
  jsr memcpy
  // [373] phi from cscroll::@4 to cscroll::@5 [phi:cscroll::@4->cscroll::@5]
  // cscroll::@5
  // [374] call memset
  // [435] phi from cscroll::@5 to memset [phi:cscroll::@5->memset]
  // [435] phi memset::c#4 = ' ' [phi:cscroll::@5->memset#0] -- vbuxx=vbuc1 
  ldx #' '
  // [435] phi memset::str#3 = (void *)DEFAULT_SCREEN+(unsigned int)$19*$28-$28 [phi:cscroll::@5->memset#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN+$19*$28-$28
  sta.z memset.str
  lda #>DEFAULT_SCREEN+$19*$28-$28
  sta.z memset.str+1
  jsr memset
  // cscroll::@6
  // [375] memset::c#1 = conio_textcolor -- vbuxx=vbum1 
  ldx conio_textcolor
  // [376] call memset
  // [435] phi from cscroll::@6 to memset [phi:cscroll::@6->memset]
  // [435] phi memset::c#4 = memset::c#1 [phi:cscroll::@6->memset#0] -- register_copy 
  // [435] phi memset::str#3 = (void *)COLORRAM+(unsigned int)$19*$28-$28 [phi:cscroll::@6->memset#1] -- pvoz1=pvoc1 
  lda #<COLORRAM+$19*$28-$28
  sta.z memset.str
  lda #>COLORRAM+$19*$28-$28
  sta.z memset.str+1
  jsr memset
  // cscroll::@7
  // [377] conio_line_text = conio_line_text - $28 -- pbuz1=pbuz1_minus_vbuc1 
  sec
  lda.z conio_line_text
  sbc #$28
  sta.z conio_line_text
  lda.z conio_line_text+1
  sbc #0
  sta.z conio_line_text+1
  // [378] conio_line_color = conio_line_color - $28 -- pbuz1=pbuz1_minus_vbuc1 
  sec
  lda.z conio_line_color
  sbc #$28
  sta.z conio_line_color
  lda.z conio_line_color+1
  sbc #0
  sta.z conio_line_color+1
  // [379] conio_cursor_y = -- conio_cursor_y -- vbum1=_dec_vbum1 
  dec conio_cursor_y
  rts
}

    // code segment
.segment Code
  // conio_c64_init
// Set initial cursor position
// void printf_lib.conio_c64_init()
conio_c64_init: {

    // constants
  // Position cursor at current line
  .label BASIC_CURSOR_LINE = $d6

    // variables

    // [118] conio_c64_init::line#0 = *conio_c64_init::BASIC_CURSOR_LINE -- vbuxx=_deref_pbuc1 
  ldx.z BASIC_CURSOR_LINE
  // [119] if(conio_c64_init::line#0<$19) goto conio_c64_init::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19
  bcc __b1
  // [121] phi from conio_c64_init to conio_c64_init::@1 [phi:conio_c64_init->conio_c64_init::@1]
  // [121] phi conio_c64_init::line#2 = $19-1 [phi:conio_c64_init->conio_c64_init::@1#0] -- vbuxx=vbuc1 
  ldx #$19-1
  // [120] phi from conio_c64_init to conio_c64_init::@2 [phi:conio_c64_init->conio_c64_init::@2]
  // conio_c64_init::@2
  // [121] phi from conio_c64_init::@2 to conio_c64_init::@1 [phi:conio_c64_init::@2->conio_c64_init::@1]
  // [121] phi conio_c64_init::line#2 = conio_c64_init::line#0 [phi:conio_c64_init::@2->conio_c64_init::@1#0] -- register_copy 
  // conio_c64_init::@1
__b1:
  // [122] gotoxy::x = 0 -- vbum1=vbuc1 
  lda #0
  sta gotoxy.x
  // [123] gotoxy::y = conio_c64_init::line#2 -- vbum1=vbuxx 
  stx gotoxy.y
  // [124] callexecute gotoxy  -- call_var_near 
  jsr printf_lib.gotoxy
  // conio_c64_init::@return
  // [125] return 
  rts
}

    // code segment
.segment Code
  // utoa
// Converts unsigned number value to a string representing it in RADIX format.
// If the leading digits are zero they are not included in the string.
// - value : The number to be converted to RADIX
// - buffer : receives the string representing the number and zero-termination.
// - radix : The radix to convert the number to (from the enum RADIX)
// void utoa(__mem() unsigned int value, __zp(8) char *buffer, __register(A) char radix)
utoa: {

    // constants

    // variables

  .label buffer = 6
  .label digit_values = $a
    // [302] if(utoa::radix#2==DECIMAL) goto utoa::@1 -- vbuaa_eq_vbuc1_then_la1 
  cmp #DECIMAL
  beq __b2
  // utoa::@2
  // [303] if(utoa::radix#2==HEXADECIMAL) goto utoa::@1 -- vbuaa_eq_vbuc1_then_la1 
  cmp #HEXADECIMAL
  beq __b3
  // utoa::@3
  // [304] if(utoa::radix#2==OCTAL) goto utoa::@1 -- vbuaa_eq_vbuc1_then_la1 
  cmp #OCTAL
  beq __b4
  // utoa::@4
  // [305] if(utoa::radix#2==BINARY) goto utoa::@1 -- vbuaa_eq_vbuc1_then_la1 
  cmp #BINARY
  beq __b5
  // utoa::@5
  // [306] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS) = 'e' -- _deref_pbuc1=vbuc2 
  // Unknown radix
  lda #'e'
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  // [307] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+1) = 'r' -- _deref_pbuc1=vbuc2 
  lda #'r'
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+1
  // [308] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+2) = 'r' -- _deref_pbuc1=vbuc2 
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+2
  // [309] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+3) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+3
  // utoa::@return
  // [310] return 
  rts
  // [311] phi from utoa to utoa::@1 [phi:utoa->utoa::@1]
__b2:
  // [311] phi utoa::digit_values#8 = RADIX_DECIMAL_VALUES [phi:utoa->utoa::@1#0] -- pwuz1=pwuc1 
  lda #<RADIX_DECIMAL_VALUES
  sta.z digit_values
  lda #>RADIX_DECIMAL_VALUES
  sta.z digit_values+1
  // [311] phi utoa::max_digits#7 = 5 [phi:utoa->utoa::@1#1] -- vbum1=vbuc1 
  lda #5
  sta max_digits
  jmp __b1
  // [311] phi from utoa::@2 to utoa::@1 [phi:utoa::@2->utoa::@1]
__b3:
  // [311] phi utoa::digit_values#8 = RADIX_HEXADECIMAL_VALUES [phi:utoa::@2->utoa::@1#0] -- pwuz1=pwuc1 
  lda #<RADIX_HEXADECIMAL_VALUES
  sta.z digit_values
  lda #>RADIX_HEXADECIMAL_VALUES
  sta.z digit_values+1
  // [311] phi utoa::max_digits#7 = 4 [phi:utoa::@2->utoa::@1#1] -- vbum1=vbuc1 
  lda #4
  sta max_digits
  jmp __b1
  // [311] phi from utoa::@3 to utoa::@1 [phi:utoa::@3->utoa::@1]
__b4:
  // [311] phi utoa::digit_values#8 = RADIX_OCTAL_VALUES [phi:utoa::@3->utoa::@1#0] -- pwuz1=pwuc1 
  lda #<RADIX_OCTAL_VALUES
  sta.z digit_values
  lda #>RADIX_OCTAL_VALUES
  sta.z digit_values+1
  // [311] phi utoa::max_digits#7 = 6 [phi:utoa::@3->utoa::@1#1] -- vbum1=vbuc1 
  lda #6
  sta max_digits
  jmp __b1
  // [311] phi from utoa::@4 to utoa::@1 [phi:utoa::@4->utoa::@1]
__b5:
  // [311] phi utoa::digit_values#8 = RADIX_BINARY_VALUES [phi:utoa::@4->utoa::@1#0] -- pwuz1=pwuc1 
  lda #<RADIX_BINARY_VALUES
  sta.z digit_values
  lda #>RADIX_BINARY_VALUES
  sta.z digit_values+1
  // [311] phi utoa::max_digits#7 = $10 [phi:utoa::@4->utoa::@1#1] -- vbum1=vbuc1 
  lda #$10
  sta max_digits
  // utoa::@1
__b1:
  // [312] phi from utoa::@1 to utoa::@6 [phi:utoa::@1->utoa::@6]
  // [312] phi utoa::buffer#10 = (char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:utoa::@1->utoa::@6#0] -- pbuz1=pbuc1 
  lda #<printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer
  lda #>printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer+1
  // [312] phi utoa::started#2 = 0 [phi:utoa::@1->utoa::@6#1] -- vbuxx=vbuc1 
  ldx #0
  // [312] phi utoa::value#3 = utoa::value#10 [phi:utoa::@1->utoa::@6#2] -- register_copy 
  // [312] phi utoa::digit#2 = 0 [phi:utoa::@1->utoa::@6#3] -- vbum1=vbuc1 
  txa
  sta digit
  // utoa::@6
__b6:
  // [313] utoa::$4 = utoa::max_digits#7 - 1 -- vbuaa=vbum1_minus_1 
  lda max_digits
  sec
  sbc #1
  // [314] if(utoa::digit#2<utoa::$4) goto utoa::@7 -- vbum1_lt_vbuaa_then_la1 
  cmp digit
  beq !+
  bcs __b7
!:
  // utoa::@8
  // [315] utoa::$11 = (char)utoa::value#3 -- vbuxx=_byte_vwum1 
  ldx value
  // [316] *utoa::buffer#10 = DIGITS[utoa::$11] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  ldy #0
  sta (buffer),y
  // [317] utoa::buffer#3 = ++ utoa::buffer#10 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [318] *utoa::buffer#3 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (buffer),y
  rts
  // utoa::@7
__b7:
  // [319] utoa::$10 = utoa::digit#2 << 1 -- vbuaa=vbum1_rol_1 
  lda digit
  asl
  // [320] utoa::digit_value#0 = utoa::digit_values#8[utoa::$10] -- vwum1=pwuz2_derefidx_vbuaa 
  tay
  lda (digit_values),y
  sta digit_value
  iny
  lda (digit_values),y
  sta digit_value+1
  // [321] if(0!=utoa::started#2) goto utoa::@10 -- 0_neq_vbuxx_then_la1 
  cpx #0
  bne __b10
  // utoa::@12
  // [322] if(utoa::value#3>=utoa::digit_value#0) goto utoa::@10 -- vwum1_ge_vwum2_then_la1 
  cmp value+1
  bne !+
  lda digit_value
  cmp value
  beq __b10
!:
  bcc __b10
  // [323] phi from utoa::@12 to utoa::@9 [phi:utoa::@12->utoa::@9]
  // [323] phi utoa::buffer#15 = utoa::buffer#10 [phi:utoa::@12->utoa::@9#0] -- register_copy 
  // [323] phi utoa::started#4 = utoa::started#2 [phi:utoa::@12->utoa::@9#1] -- register_copy 
  // [323] phi utoa::value#7 = utoa::value#3 [phi:utoa::@12->utoa::@9#2] -- register_copy 
  // utoa::@9
__b9:
  // [324] utoa::digit#1 = ++ utoa::digit#2 -- vbum1=_inc_vbum1 
  inc digit
  // [312] phi from utoa::@9 to utoa::@6 [phi:utoa::@9->utoa::@6]
  // [312] phi utoa::buffer#10 = utoa::buffer#15 [phi:utoa::@9->utoa::@6#0] -- register_copy 
  // [312] phi utoa::started#2 = utoa::started#4 [phi:utoa::@9->utoa::@6#1] -- register_copy 
  // [312] phi utoa::value#3 = utoa::value#7 [phi:utoa::@9->utoa::@6#2] -- register_copy 
  // [312] phi utoa::digit#2 = utoa::digit#1 [phi:utoa::@9->utoa::@6#3] -- register_copy 
  jmp __b6
  // utoa::@10
__b10:
  // [325] utoa_append::buffer#0 = utoa::buffer#10
  // [326] utoa_append::value#0 = utoa::value#3
  // [327] utoa_append::sub#0 = utoa::digit_value#0
  // [328] call utoa_append
  // [411] phi from utoa::@10 to utoa_append [phi:utoa::@10->utoa_append]
  jsr utoa_append
  // [329] utoa_append::return#0 = utoa_append::value#2
  // utoa::@11
  // [330] utoa::value#0 = utoa_append::return#0
  // [331] utoa::buffer#4 = ++ utoa::buffer#10 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [323] phi from utoa::@11 to utoa::@9 [phi:utoa::@11->utoa::@9]
  // [323] phi utoa::buffer#15 = utoa::buffer#4 [phi:utoa::@11->utoa::@9#0] -- register_copy 
  // [323] phi utoa::started#4 = 1 [phi:utoa::@11->utoa::@9#1] -- vbuxx=vbuc1 
  ldx #1
  // [323] phi utoa::value#7 = utoa::value#0 [phi:utoa::@11->utoa::@9#2] -- register_copy 
  jmp __b9
.segment Data
  digit_value: .word 0
.segment Data
  digit: .byte 0
.segment Data
  value: .word 0
.segment Data
  max_digits: .byte 0
}

    // code segment
.segment Code
  // ultoa
// Converts unsigned number value to a string representing it in RADIX format.
// If the leading digits are zero they are not included in the string.
// - value : The number to be converted to RADIX
// - buffer : receives the string representing the number and zero-termination.
// - radix : The radix to convert the number to (from the enum RADIX)
// void ultoa(__mem() unsigned long value, __zp(8) char *buffer, __register(A) char radix)
ultoa: {

    // constants

    // variables

  .label buffer = 6
  .label digit_values = $a
    // [333] if(ultoa::radix#2==DECIMAL) goto ultoa::@1 -- vbuaa_eq_vbuc1_then_la1 
  cmp #DECIMAL
  beq __b2
  // ultoa::@2
  // [334] if(ultoa::radix#2==HEXADECIMAL) goto ultoa::@1 -- vbuaa_eq_vbuc1_then_la1 
  cmp #HEXADECIMAL
  beq __b3
  // ultoa::@3
  // [335] if(ultoa::radix#2==OCTAL) goto ultoa::@1 -- vbuaa_eq_vbuc1_then_la1 
  cmp #OCTAL
  beq __b4
  // ultoa::@4
  // [336] if(ultoa::radix#2==BINARY) goto ultoa::@1 -- vbuaa_eq_vbuc1_then_la1 
  cmp #BINARY
  beq __b5
  // ultoa::@5
  // [337] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS) = 'e' -- _deref_pbuc1=vbuc2 
  // Unknown radix
  lda #'e'
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  // [338] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+1) = 'r' -- _deref_pbuc1=vbuc2 
  lda #'r'
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+1
  // [339] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+2) = 'r' -- _deref_pbuc1=vbuc2 
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+2
  // [340] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+3) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+3
  // ultoa::@return
  // [341] return 
  rts
  // [342] phi from ultoa to ultoa::@1 [phi:ultoa->ultoa::@1]
__b2:
  // [342] phi ultoa::digit_values#8 = RADIX_DECIMAL_VALUES_LONG [phi:ultoa->ultoa::@1#0] -- pduz1=pduc1 
  lda #<RADIX_DECIMAL_VALUES_LONG
  sta.z digit_values
  lda #>RADIX_DECIMAL_VALUES_LONG
  sta.z digit_values+1
  // [342] phi ultoa::max_digits#7 = $a [phi:ultoa->ultoa::@1#1] -- vbum1=vbuc1 
  lda #$a
  sta max_digits
  jmp __b1
  // [342] phi from ultoa::@2 to ultoa::@1 [phi:ultoa::@2->ultoa::@1]
__b3:
  // [342] phi ultoa::digit_values#8 = RADIX_HEXADECIMAL_VALUES_LONG [phi:ultoa::@2->ultoa::@1#0] -- pduz1=pduc1 
  lda #<RADIX_HEXADECIMAL_VALUES_LONG
  sta.z digit_values
  lda #>RADIX_HEXADECIMAL_VALUES_LONG
  sta.z digit_values+1
  // [342] phi ultoa::max_digits#7 = 8 [phi:ultoa::@2->ultoa::@1#1] -- vbum1=vbuc1 
  lda #8
  sta max_digits
  jmp __b1
  // [342] phi from ultoa::@3 to ultoa::@1 [phi:ultoa::@3->ultoa::@1]
__b4:
  // [342] phi ultoa::digit_values#8 = RADIX_OCTAL_VALUES_LONG [phi:ultoa::@3->ultoa::@1#0] -- pduz1=pduc1 
  lda #<RADIX_OCTAL_VALUES_LONG
  sta.z digit_values
  lda #>RADIX_OCTAL_VALUES_LONG
  sta.z digit_values+1
  // [342] phi ultoa::max_digits#7 = $b [phi:ultoa::@3->ultoa::@1#1] -- vbum1=vbuc1 
  lda #$b
  sta max_digits
  jmp __b1
  // [342] phi from ultoa::@4 to ultoa::@1 [phi:ultoa::@4->ultoa::@1]
__b5:
  // [342] phi ultoa::digit_values#8 = RADIX_BINARY_VALUES_LONG [phi:ultoa::@4->ultoa::@1#0] -- pduz1=pduc1 
  lda #<RADIX_BINARY_VALUES_LONG
  sta.z digit_values
  lda #>RADIX_BINARY_VALUES_LONG
  sta.z digit_values+1
  // [342] phi ultoa::max_digits#7 = $20 [phi:ultoa::@4->ultoa::@1#1] -- vbum1=vbuc1 
  lda #$20
  sta max_digits
  // ultoa::@1
__b1:
  // [343] phi from ultoa::@1 to ultoa::@6 [phi:ultoa::@1->ultoa::@6]
  // [343] phi ultoa::buffer#10 = (char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:ultoa::@1->ultoa::@6#0] -- pbuz1=pbuc1 
  lda #<printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer
  lda #>printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer+1
  // [343] phi ultoa::started#2 = 0 [phi:ultoa::@1->ultoa::@6#1] -- vbuxx=vbuc1 
  ldx #0
  // [343] phi ultoa::value#3 = ultoa::value#10 [phi:ultoa::@1->ultoa::@6#2] -- register_copy 
  // [343] phi ultoa::digit#2 = 0 [phi:ultoa::@1->ultoa::@6#3] -- vbum1=vbuc1 
  txa
  sta digit
  // ultoa::@6
__b6:
  // [344] ultoa::$4 = ultoa::max_digits#7 - 1 -- vbuaa=vbum1_minus_1 
  lda max_digits
  sec
  sbc #1
  // [345] if(ultoa::digit#2<ultoa::$4) goto ultoa::@7 -- vbum1_lt_vbuaa_then_la1 
  cmp digit
  beq !+
  bcs __b7
!:
  // ultoa::@8
  // [346] ultoa::$11 = (char)ultoa::value#3 -- vbuaa=_byte_vdum1 
  lda value
  // [347] *ultoa::buffer#10 = DIGITS[ultoa::$11] -- _deref_pbuz1=pbuc1_derefidx_vbuaa 
  tay
  lda DIGITS,y
  ldy #0
  sta (buffer),y
  // [348] ultoa::buffer#3 = ++ ultoa::buffer#10 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [349] *ultoa::buffer#3 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (buffer),y
  rts
  // ultoa::@7
__b7:
  // [350] ultoa::$10 = ultoa::digit#2 << 2 -- vbuaa=vbum1_rol_2 
  lda digit
  asl
  asl
  // [351] ultoa::digit_value#0 = ultoa::digit_values#8[ultoa::$10] -- vdum1=pduz2_derefidx_vbuaa 
  tay
  lda (digit_values),y
  sta digit_value
  iny
  lda (digit_values),y
  sta digit_value+1
  iny
  lda (digit_values),y
  sta digit_value+2
  iny
  lda (digit_values),y
  sta digit_value+3
  // [352] if(0!=ultoa::started#2) goto ultoa::@10 -- 0_neq_vbuxx_then_la1 
  cpx #0
  bne __b10
  // ultoa::@12
  // [353] if(ultoa::value#3>=ultoa::digit_value#0) goto ultoa::@10 -- vdum1_ge_vdum2_then_la1 
  lda value+3
  cmp digit_value+3
  bcc !+
  bne __b10
  lda value+2
  cmp digit_value+2
  bcc !+
  bne __b10
  lda value+1
  cmp digit_value+1
  bcc !+
  bne __b10
  lda value
  cmp digit_value
  bcs __b10
!:
  // [354] phi from ultoa::@12 to ultoa::@9 [phi:ultoa::@12->ultoa::@9]
  // [354] phi ultoa::buffer#15 = ultoa::buffer#10 [phi:ultoa::@12->ultoa::@9#0] -- register_copy 
  // [354] phi ultoa::started#4 = ultoa::started#2 [phi:ultoa::@12->ultoa::@9#1] -- register_copy 
  // [354] phi ultoa::value#7 = ultoa::value#3 [phi:ultoa::@12->ultoa::@9#2] -- register_copy 
  // ultoa::@9
__b9:
  // [355] ultoa::digit#1 = ++ ultoa::digit#2 -- vbum1=_inc_vbum1 
  inc digit
  // [343] phi from ultoa::@9 to ultoa::@6 [phi:ultoa::@9->ultoa::@6]
  // [343] phi ultoa::buffer#10 = ultoa::buffer#15 [phi:ultoa::@9->ultoa::@6#0] -- register_copy 
  // [343] phi ultoa::started#2 = ultoa::started#4 [phi:ultoa::@9->ultoa::@6#1] -- register_copy 
  // [343] phi ultoa::value#3 = ultoa::value#7 [phi:ultoa::@9->ultoa::@6#2] -- register_copy 
  // [343] phi ultoa::digit#2 = ultoa::digit#1 [phi:ultoa::@9->ultoa::@6#3] -- register_copy 
  jmp __b6
  // ultoa::@10
__b10:
  // [356] ultoa_append::buffer#0 = ultoa::buffer#10
  // [357] ultoa_append::value#0 = ultoa::value#3
  // [358] ultoa_append::sub#0 = ultoa::digit_value#0
  // [359] call ultoa_append
  // [418] phi from ultoa::@10 to ultoa_append [phi:ultoa::@10->ultoa_append]
  jsr ultoa_append
  // [360] ultoa_append::return#0 = ultoa_append::value#2
  // ultoa::@11
  // [361] ultoa::value#0 = ultoa_append::return#0
  // [362] ultoa::buffer#4 = ++ ultoa::buffer#10 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [354] phi from ultoa::@11 to ultoa::@9 [phi:ultoa::@11->ultoa::@9]
  // [354] phi ultoa::buffer#15 = ultoa::buffer#4 [phi:ultoa::@11->ultoa::@9#0] -- register_copy 
  // [354] phi ultoa::started#4 = 1 [phi:ultoa::@11->ultoa::@9#1] -- vbuxx=vbuc1 
  ldx #1
  // [354] phi ultoa::value#7 = ultoa::value#0 [phi:ultoa::@11->ultoa::@9#2] -- register_copy 
  jmp __b9
.segment Data
  digit_value: .dword 0
.segment Data
  digit: .byte 0
.segment Data
  value: .dword 0
.segment Data
  max_digits: .byte 0
}

    // code segment
.segment Code
  // uctoa
// Converts unsigned number value to a string representing it in RADIX format.
// If the leading digits are zero they are not included in the string.
// - value : The number to be converted to RADIX
// - buffer : receives the string representing the number and zero-termination.
// - radix : The radix to convert the number to (from the enum RADIX)
// void uctoa(__register(X) char value, __zp(8) char *buffer, __register(A) char radix)
uctoa: {

    // constants

    // variables

  .label buffer = 6
  .label digit_values = $a
    // [231] if(uctoa::radix#2==DECIMAL) goto uctoa::@1 -- vbuaa_eq_vbuc1_then_la1 
  cmp #DECIMAL
  beq __b2
  // uctoa::@2
  // [232] if(uctoa::radix#2==HEXADECIMAL) goto uctoa::@1 -- vbuaa_eq_vbuc1_then_la1 
  cmp #HEXADECIMAL
  beq __b3
  // uctoa::@3
  // [233] if(uctoa::radix#2==OCTAL) goto uctoa::@1 -- vbuaa_eq_vbuc1_then_la1 
  cmp #OCTAL
  beq __b4
  // uctoa::@4
  // [234] if(uctoa::radix#2==BINARY) goto uctoa::@1 -- vbuaa_eq_vbuc1_then_la1 
  cmp #BINARY
  beq __b5
  // uctoa::@5
  // [235] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS) = 'e' -- _deref_pbuc1=vbuc2 
  // Unknown radix
  lda #'e'
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  // [236] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+1) = 'r' -- _deref_pbuc1=vbuc2 
  lda #'r'
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+1
  // [237] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+2) = 'r' -- _deref_pbuc1=vbuc2 
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+2
  // [238] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+3) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+3
  // uctoa::@return
  // [239] return 
  rts
  // [240] phi from uctoa to uctoa::@1 [phi:uctoa->uctoa::@1]
__b2:
  // [240] phi uctoa::digit_values#8 = RADIX_DECIMAL_VALUES_CHAR [phi:uctoa->uctoa::@1#0] -- pbuz1=pbuc1 
  lda #<RADIX_DECIMAL_VALUES_CHAR
  sta.z digit_values
  lda #>RADIX_DECIMAL_VALUES_CHAR
  sta.z digit_values+1
  // [240] phi uctoa::max_digits#7 = 3 [phi:uctoa->uctoa::@1#1] -- vbum1=vbuc1 
  lda #3
  sta max_digits
  jmp __b1
  // [240] phi from uctoa::@2 to uctoa::@1 [phi:uctoa::@2->uctoa::@1]
__b3:
  // [240] phi uctoa::digit_values#8 = RADIX_HEXADECIMAL_VALUES_CHAR [phi:uctoa::@2->uctoa::@1#0] -- pbuz1=pbuc1 
  lda #<RADIX_HEXADECIMAL_VALUES_CHAR
  sta.z digit_values
  lda #>RADIX_HEXADECIMAL_VALUES_CHAR
  sta.z digit_values+1
  // [240] phi uctoa::max_digits#7 = 2 [phi:uctoa::@2->uctoa::@1#1] -- vbum1=vbuc1 
  lda #2
  sta max_digits
  jmp __b1
  // [240] phi from uctoa::@3 to uctoa::@1 [phi:uctoa::@3->uctoa::@1]
__b4:
  // [240] phi uctoa::digit_values#8 = RADIX_OCTAL_VALUES_CHAR [phi:uctoa::@3->uctoa::@1#0] -- pbuz1=pbuc1 
  lda #<RADIX_OCTAL_VALUES_CHAR
  sta.z digit_values
  lda #>RADIX_OCTAL_VALUES_CHAR
  sta.z digit_values+1
  // [240] phi uctoa::max_digits#7 = 3 [phi:uctoa::@3->uctoa::@1#1] -- vbum1=vbuc1 
  lda #3
  sta max_digits
  jmp __b1
  // [240] phi from uctoa::@4 to uctoa::@1 [phi:uctoa::@4->uctoa::@1]
__b5:
  // [240] phi uctoa::digit_values#8 = RADIX_BINARY_VALUES_CHAR [phi:uctoa::@4->uctoa::@1#0] -- pbuz1=pbuc1 
  lda #<RADIX_BINARY_VALUES_CHAR
  sta.z digit_values
  lda #>RADIX_BINARY_VALUES_CHAR
  sta.z digit_values+1
  // [240] phi uctoa::max_digits#7 = 8 [phi:uctoa::@4->uctoa::@1#1] -- vbum1=vbuc1 
  lda #8
  sta max_digits
  // uctoa::@1
__b1:
  // [241] phi from uctoa::@1 to uctoa::@6 [phi:uctoa::@1->uctoa::@6]
  // [241] phi uctoa::buffer#10 = (char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:uctoa::@1->uctoa::@6#0] -- pbuz1=pbuc1 
  lda #<printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer
  lda #>printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer+1
  // [241] phi uctoa::started#2 = 0 [phi:uctoa::@1->uctoa::@6#1] -- vbum1=vbuc1 
  lda #0
  sta started
  // [241] phi uctoa::value#3 = uctoa::value#10 [phi:uctoa::@1->uctoa::@6#2] -- register_copy 
  // [241] phi uctoa::digit#2 = 0 [phi:uctoa::@1->uctoa::@6#3] -- vbum1=vbuc1 
  sta digit
  // uctoa::@6
__b6:
  // [242] uctoa::$4 = uctoa::max_digits#7 - 1 -- vbuaa=vbum1_minus_1 
  lda max_digits
  sec
  sbc #1
  // [243] if(uctoa::digit#2<uctoa::$4) goto uctoa::@7 -- vbum1_lt_vbuaa_then_la1 
  cmp digit
  beq !+
  bcs __b7
!:
  // uctoa::@8
  // [244] *uctoa::buffer#10 = DIGITS[uctoa::value#3] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  ldy #0
  sta (buffer),y
  // [245] uctoa::buffer#3 = ++ uctoa::buffer#10 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [246] *uctoa::buffer#3 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (buffer),y
  rts
  // uctoa::@7
__b7:
  // [247] uctoa::digit_value#0 = uctoa::digit_values#8[uctoa::digit#2] -- vbuyy=pbuz1_derefidx_vbum2 
  ldy digit
  lda (digit_values),y
  tay
  // [248] if(0!=uctoa::started#2) goto uctoa::@10 -- 0_neq_vbum1_then_la1 
  lda started
  bne __b10
  // uctoa::@12
  // [249] if(uctoa::value#3>=uctoa::digit_value#0) goto uctoa::@10 -- vbuxx_ge_vbuyy_then_la1 
  sty.z $ff
  cpx.z $ff
  bcs __b10
  // [250] phi from uctoa::@12 to uctoa::@9 [phi:uctoa::@12->uctoa::@9]
  // [250] phi uctoa::buffer#15 = uctoa::buffer#10 [phi:uctoa::@12->uctoa::@9#0] -- register_copy 
  // [250] phi uctoa::started#4 = uctoa::started#2 [phi:uctoa::@12->uctoa::@9#1] -- register_copy 
  // [250] phi uctoa::value#7 = uctoa::value#3 [phi:uctoa::@12->uctoa::@9#2] -- register_copy 
  // uctoa::@9
__b9:
  // [251] uctoa::digit#1 = ++ uctoa::digit#2 -- vbum1=_inc_vbum1 
  inc digit
  // [241] phi from uctoa::@9 to uctoa::@6 [phi:uctoa::@9->uctoa::@6]
  // [241] phi uctoa::buffer#10 = uctoa::buffer#15 [phi:uctoa::@9->uctoa::@6#0] -- register_copy 
  // [241] phi uctoa::started#2 = uctoa::started#4 [phi:uctoa::@9->uctoa::@6#1] -- register_copy 
  // [241] phi uctoa::value#3 = uctoa::value#7 [phi:uctoa::@9->uctoa::@6#2] -- register_copy 
  // [241] phi uctoa::digit#2 = uctoa::digit#1 [phi:uctoa::@9->uctoa::@6#3] -- register_copy 
  jmp __b6
  // uctoa::@10
__b10:
  // [252] uctoa_append::buffer#0 = uctoa::buffer#10
  // [253] uctoa_append::value#0 = uctoa::value#3
  // [254] uctoa_append::sub#0 = uctoa::digit_value#0 -- vbum1=vbuyy 
  sty uctoa_append.sub
  // [255] call uctoa_append
  // [380] phi from uctoa::@10 to uctoa_append [phi:uctoa::@10->uctoa_append]
  jsr uctoa_append
  // [256] uctoa_append::return#0 = uctoa_append::value#2
  // uctoa::@11
  // [257] uctoa::value#0 = uctoa_append::return#0
  // [258] uctoa::buffer#4 = ++ uctoa::buffer#10 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [250] phi from uctoa::@11 to uctoa::@9 [phi:uctoa::@11->uctoa::@9]
  // [250] phi uctoa::buffer#15 = uctoa::buffer#4 [phi:uctoa::@11->uctoa::@9#0] -- register_copy 
  // [250] phi uctoa::started#4 = 1 [phi:uctoa::@11->uctoa::@9#1] -- vbum1=vbuc1 
  lda #1
  sta started
  // [250] phi uctoa::value#7 = uctoa::value#0 [phi:uctoa::@11->uctoa::@9#2] -- register_copy 
  jmp __b9
.segment Data
  digit: .byte 0
.segment Data
  started: .byte 0
.segment Data
  max_digits: .byte 0
}

    // code segment
.segment Code
  // uctoa_append
// Used to convert a single digit of an unsigned number value to a string representation
// Counts a single digit up from '0' as long as the value is larger than sub.
// Each time the digit is increased sub is subtracted from value.
// - buffer : pointer to the char that receives the digit
// - value : The value where the digit will be derived from
// - sub : the value of a '1' in the digit. Subtracted continually while the digit is increased.
//        (For decimal the subs used are 10000, 1000, 100, 10, 1)
// returns : the value reduced by sub * digit so that it is less than sub.
// __register(X) char uctoa_append(__zp(8) char *buffer, __register(X) char value, __mem() char sub)
uctoa_append: {

    // constants

    // variables

  .label buffer = 6
    // [381] phi from uctoa_append to uctoa_append::@1 [phi:uctoa_append->uctoa_append::@1]
  // [381] phi uctoa_append::digit#2 = 0 [phi:uctoa_append->uctoa_append::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [381] phi uctoa_append::value#2 = uctoa_append::value#0 [phi:uctoa_append->uctoa_append::@1#1] -- register_copy 
  // uctoa_append::@1
__b1:
  // [382] if(uctoa_append::value#2>=uctoa_append::sub#0) goto uctoa_append::@2 -- vbuxx_ge_vbum1_then_la1 
  cpx sub
  bcs __b2
  // uctoa_append::@3
  // [383] *uctoa_append::buffer#0 = DIGITS[uctoa_append::digit#2] -- _deref_pbuz1=pbuc1_derefidx_vbuyy 
  lda DIGITS,y
  ldy #0
  sta (buffer),y
  // uctoa_append::@return
  // [384] return 
  rts
  // uctoa_append::@2
__b2:
  // [385] uctoa_append::digit#1 = ++ uctoa_append::digit#2 -- vbuyy=_inc_vbuyy 
  iny
  // [386] uctoa_append::value#1 = uctoa_append::value#2 - uctoa_append::sub#0 -- vbuxx=vbuxx_minus_vbum1 
  txa
  sec
  sbc sub
  tax
  // [381] phi from uctoa_append::@2 to uctoa_append::@1 [phi:uctoa_append::@2->uctoa_append::@1]
  // [381] phi uctoa_append::digit#2 = uctoa_append::digit#1 [phi:uctoa_append::@2->uctoa_append::@1#0] -- register_copy 
  // [381] phi uctoa_append::value#2 = uctoa_append::value#1 [phi:uctoa_append::@2->uctoa_append::@1#1] -- register_copy 
  jmp __b1
.segment Data
  sub: .byte 0
}

    // code segment
.segment Code
  // utoa_append
// Used to convert a single digit of an unsigned number value to a string representation
// Counts a single digit up from '0' as long as the value is larger than sub.
// Each time the digit is increased sub is subtracted from value.
// - buffer : pointer to the char that receives the digit
// - value : The value where the digit will be derived from
// - sub : the value of a '1' in the digit. Subtracted continually while the digit is increased.
//        (For decimal the subs used are 10000, 1000, 100, 10, 1)
// returns : the value reduced by sub * digit so that it is less than sub.
// __mem() unsigned int utoa_append(__zp(8) char *buffer, __mem() unsigned int value, __mem() unsigned int sub)
utoa_append: {

    // constants

    // variables

  .label buffer = 6
    // [412] phi from utoa_append to utoa_append::@1 [phi:utoa_append->utoa_append::@1]
  // [412] phi utoa_append::digit#2 = 0 [phi:utoa_append->utoa_append::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [412] phi utoa_append::value#2 = utoa_append::value#0 [phi:utoa_append->utoa_append::@1#1] -- register_copy 
  // utoa_append::@1
__b1:
  // [413] if(utoa_append::value#2>=utoa_append::sub#0) goto utoa_append::@2 -- vwum1_ge_vwum2_then_la1 
  lda sub+1
  cmp value+1
  bne !+
  lda sub
  cmp value
  beq __b2
!:
  bcc __b2
  // utoa_append::@3
  // [414] *utoa_append::buffer#0 = DIGITS[utoa_append::digit#2] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  ldy #0
  sta (buffer),y
  // utoa_append::@return
  // [415] return 
  rts
  // utoa_append::@2
__b2:
  // [416] utoa_append::digit#1 = ++ utoa_append::digit#2 -- vbuxx=_inc_vbuxx 
  inx
  // [417] utoa_append::value#1 = utoa_append::value#2 - utoa_append::sub#0 -- vwum1=vwum1_minus_vwum2 
  lda value
  sec
  sbc sub
  sta value
  lda value+1
  sbc sub+1
  sta value+1
  // [412] phi from utoa_append::@2 to utoa_append::@1 [phi:utoa_append::@2->utoa_append::@1]
  // [412] phi utoa_append::digit#2 = utoa_append::digit#1 [phi:utoa_append::@2->utoa_append::@1#0] -- register_copy 
  // [412] phi utoa_append::value#2 = utoa_append::value#1 [phi:utoa_append::@2->utoa_append::@1#1] -- register_copy 
  jmp __b1
.segment Data
  .label value = utoa.value
.segment Data
  .label sub = utoa.digit_value
.segment Data
  .label return = utoa.value
}

    // code segment
.segment Code
  // ultoa_append
// Used to convert a single digit of an unsigned number value to a string representation
// Counts a single digit up from '0' as long as the value is larger than sub.
// Each time the digit is increased sub is subtracted from value.
// - buffer : pointer to the char that receives the digit
// - value : The value where the digit will be derived from
// - sub : the value of a '1' in the digit. Subtracted continually while the digit is increased.
//        (For decimal the subs used are 10000, 1000, 100, 10, 1)
// returns : the value reduced by sub * digit so that it is less than sub.
// __mem() unsigned long ultoa_append(__zp(8) char *buffer, __mem() unsigned long value, __mem() unsigned long sub)
ultoa_append: {

    // constants

    // variables

  .label buffer = 6
    // [419] phi from ultoa_append to ultoa_append::@1 [phi:ultoa_append->ultoa_append::@1]
  // [419] phi ultoa_append::digit#2 = 0 [phi:ultoa_append->ultoa_append::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [419] phi ultoa_append::value#2 = ultoa_append::value#0 [phi:ultoa_append->ultoa_append::@1#1] -- register_copy 
  // ultoa_append::@1
__b1:
  // [420] if(ultoa_append::value#2>=ultoa_append::sub#0) goto ultoa_append::@2 -- vdum1_ge_vdum2_then_la1 
  lda value+3
  cmp sub+3
  bcc !+
  bne __b2
  lda value+2
  cmp sub+2
  bcc !+
  bne __b2
  lda value+1
  cmp sub+1
  bcc !+
  bne __b2
  lda value
  cmp sub
  bcs __b2
!:
  // ultoa_append::@3
  // [421] *ultoa_append::buffer#0 = DIGITS[ultoa_append::digit#2] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  ldy #0
  sta (buffer),y
  // ultoa_append::@return
  // [422] return 
  rts
  // ultoa_append::@2
__b2:
  // [423] ultoa_append::digit#1 = ++ ultoa_append::digit#2 -- vbuxx=_inc_vbuxx 
  inx
  // [424] ultoa_append::value#1 = ultoa_append::value#2 - ultoa_append::sub#0 -- vdum1=vdum1_minus_vdum2 
  lda value
  sec
  sbc sub
  sta value
  lda value+1
  sbc sub+1
  sta value+1
  lda value+2
  sbc sub+2
  sta value+2
  lda value+3
  sbc sub+3
  sta value+3
  // [419] phi from ultoa_append::@2 to ultoa_append::@1 [phi:ultoa_append::@2->ultoa_append::@1]
  // [419] phi ultoa_append::digit#2 = ultoa_append::digit#1 [phi:ultoa_append::@2->ultoa_append::@1#0] -- register_copy 
  // [419] phi ultoa_append::value#2 = ultoa_append::value#1 [phi:ultoa_append::@2->ultoa_append::@1#1] -- register_copy 
  jmp __b1
.segment Data
  .label value = ultoa.value
.segment Data
  .label sub = ultoa.digit_value
.segment Data
  .label return = ultoa.value
}

    // code segment
.segment Code
  // printf_str
/// Print a NUL-terminated string
// void printf_lib.printf_str(__zp(8) void (*putc)(char), __zp($e) const char *s)
printf_str: {

    // constants

    // variables

  .label putc = 6
  .label s = $e
    // printf_str::@1
__b1:
  // [111] printf_str::c#1 = *printf_str::s -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (s),y
  // [112] printf_str::s = ++ printf_str::s -- pbuz1=_inc_pbuz1 
  inc.z s
  bne !+
  inc.z s+1
!:
  // [113] if(0!=printf_str::c#1) goto printf_str::@2 -- 0_neq_vbuaa_then_la1 
  cmp #0
  bne __b2
  // printf_str::@return
  // [114] return 
  rts
  // printf_str::@2
__b2:
  // [115] stackpush(char) = printf_str::c#1 -- _stackpushbyte_=vbuaa 
  pha
  // [116] callexecute *printf_str::putc  -- call__deref_pprz1 
  jsr icall1
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  jmp __b1
icall1:
  jmp (putc)
}

    // code segment
.segment Code
  // printf_padding
// Print a padding char a number of times
// void printf_padding(__zp(4) void (*putc)(char), __mem() char pad, __mem() char length)
printf_padding: {

    // constants

    // variables

  .label putc = $c
    // [394] phi from printf_padding to printf_padding::@1 [phi:printf_padding->printf_padding::@1]
  // [394] phi printf_padding::i#2 = 0 [phi:printf_padding->printf_padding::@1#0] -- vbum1=vbuc1 
  lda #0
  sta i
  // printf_padding::@1
__b1:
  // [395] if(printf_padding::i#2<printf_padding::length#4) goto printf_padding::@2 -- vbum1_lt_vbum2_then_la1 
  lda i
  cmp length
  bcc __b2
  // printf_padding::@return
  // [396] return 
  rts
  // printf_padding::@2
__b2:
  // [397] stackpush(char) = printf_padding::pad#5 -- _stackpushbyte_=vbum1 
  lda pad
  pha
  // [398] callexecute *printf_padding::putc#5  -- call__deref_pprz1 
  jsr icall3
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // printf_padding::@3
  // [400] printf_padding::i#1 = ++ printf_padding::i#2 -- vbum1=_inc_vbum1 
  inc i
  // [394] phi from printf_padding::@3 to printf_padding::@1 [phi:printf_padding::@3->printf_padding::@1]
  // [394] phi printf_padding::i#2 = printf_padding::i#1 [phi:printf_padding::@3->printf_padding::@1#0] -- register_copy 
  jmp __b1
icall3:
  jmp (putc)
.segment Data
  i: .byte 0
.segment Data
  length: .byte 0
.segment Data
  pad: .byte 0
}

    // code segment
.segment Code
  // printf_slong
// Print a signed long using a specific format
// void printf_lib.printf_slong(__zp(4) void (*putc)(char), __mem() long value, __mem() char format_min_length, __mem() char format_justify_left, __mem() char format_sign_always, __mem() char format_zero_padding, __mem() char format_upper_case, __mem() char format_radix)
printf_slong: {

    // constants

    // variables

  .label putc = $c
    // [91] *((char *)&printf_buffer) = 0 -- _deref_pbuc1=vbuc2 
  // Handle any sign
  lda #0
  sta printf_buffer
  // [92] if(printf_slong::value<0) goto printf_slong::@1 -- vdsm1_lt_0_then_la1 
  lda value+3
  bmi __b1
  // printf_slong::@3
  // [93] if(0==printf_slong::format_sign_always) goto printf_slong::@2 -- 0_eq_vbum1_then_la1 
  lda format_sign_always
  beq __b2
  // printf_slong::@4
  // [94] *((char *)&printf_buffer) = '+' -- _deref_pbuc1=vbuc2 
  lda #'+'
  sta printf_buffer
  // printf_slong::@2
__b2:
  // [95] printf_slong::uvalue#0 = (unsigned long)printf_slong::value
// Format number into buffer
  // [96] ultoa::value#1 = printf_slong::uvalue#0 -- vdum1=vdum2 
  lda uvalue
  sta ultoa.value
  lda uvalue+1
  sta ultoa.value+1
  lda uvalue+2
  sta ultoa.value+2
  lda uvalue+3
  sta ultoa.value+3
  // [97] ultoa::radix#0 = printf_slong::format_radix -- vbuaa=vbum1 
  lda format_radix
  // [98] call ultoa
  // [332] phi from printf_slong::@2 to ultoa [phi:printf_slong::@2->ultoa]
  // [332] phi ultoa::value#10 = ultoa::value#1 [phi:printf_slong::@2->ultoa#0] -- register_copy 
  // [332] phi ultoa::radix#2 = ultoa::radix#0 [phi:printf_slong::@2->ultoa#1] -- register_copy 
  jsr ultoa
  // printf_slong::@5
  // [99] printf_number_buffer::putc#0 = printf_slong::putc
  // [100] *(&printf_number_buffer::buffer) = memcpy(*(&printf_buffer), struct printf_buffer_number, SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER
!:
  lda printf_buffer-1,y
  sta printf_number_buffer.buffer-1,y
  dey
  bne !-
  // [101] printf_number_buffer::format_min_length#0 = printf_slong::format_min_length -- vbuxx=vbum1 
  ldx format_min_length
  // [102] printf_number_buffer::format_justify_left#0 = printf_slong::format_justify_left -- vbum1=vbum2 
  lda format_justify_left
  sta printf_number_buffer.format_justify_left
  // [103] printf_number_buffer::format_zero_padding#0 = printf_slong::format_zero_padding -- vbum1=vbum2 
  lda format_zero_padding
  sta printf_number_buffer.format_zero_padding
  // [104] printf_number_buffer::format_upper_case#0 = printf_slong::format_upper_case -- vbum1=vbum2 
  lda format_upper_case
  sta printf_number_buffer.format_upper_case
  // [105] call printf_number_buffer
// Print using format
  // [259] phi from printf_slong::@5 to printf_number_buffer [phi:printf_slong::@5->printf_number_buffer]
  // [259] phi printf_number_buffer::format_upper_case#10 = printf_number_buffer::format_upper_case#0 [phi:printf_slong::@5->printf_number_buffer#0] -- register_copy 
  // [259] phi printf_number_buffer::putc#10 = printf_number_buffer::putc#0 [phi:printf_slong::@5->printf_number_buffer#1] -- register_copy 
  // [259] phi printf_number_buffer::format_zero_padding#10 = printf_number_buffer::format_zero_padding#0 [phi:printf_slong::@5->printf_number_buffer#2] -- register_copy 
  // [259] phi printf_number_buffer::format_justify_left#10 = printf_number_buffer::format_justify_left#0 [phi:printf_slong::@5->printf_number_buffer#3] -- register_copy 
  // [259] phi printf_number_buffer::format_min_length#10 = printf_number_buffer::format_min_length#0 [phi:printf_slong::@5->printf_number_buffer#4] -- register_copy 
  jsr printf_number_buffer
  // printf_slong::@return
  // [106] return 
  rts
  // printf_slong::@1
__b1:
  // [107] printf_slong::$4 = - printf_slong::value -- vdsm1=_neg_vdsm1 
  sec
  lda printf_slong__4
  eor #$ff
  adc #0
  sta printf_slong__4
  lda printf_slong__4+1
  eor #$ff
  adc #0
  sta printf_slong__4+1
  lda printf_slong__4+2
  eor #$ff
  adc #0
  sta printf_slong__4+2
  lda printf_slong__4+3
  eor #$ff
  adc #0
  sta printf_slong__4+3
  // [108] printf_slong::value = printf_slong::$4
// Negative
  // [109] *((char *)&printf_buffer) = '-' -- _deref_pbuc1=vbuc2 
  lda #'-'
  sta printf_buffer
  jmp __b2
.segment Data
  .label value = uvalue
.segment Data
  format_min_length: .byte 0
.segment Data
  format_justify_left: .byte 0
.segment Data
  format_sign_always: .byte 0
.segment Data
  format_zero_padding: .byte 0
.segment Data
  format_upper_case: .byte 0
.segment Data
  format_radix: .byte 0
.segment Data
  .label printf_slong__4 = uvalue
.segment Data
  uvalue: .dword 0
}

    // code segment
.segment Code
  // printf_ulong
// Print an unsigned int using a specific format
// void printf_lib.printf_ulong(__zp(4) void (*putc)(char), __mem() unsigned long uvalue, __mem() char format_min_length, __mem() char format_justify_left, __mem() char format_sign_always, __mem() char format_zero_padding, __mem() char format_upper_case, __mem() char format_radix)
printf_ulong: {

    // constants

    // variables

  .label putc = $c
    // [76] if(0!=printf_ulong::format_sign_always) goto printf_ulong::@1 -- 0_neq_vbum1_then_la1 
  lda format_sign_always
  bne __b1
  // [78] phi from printf_ulong to printf_ulong::@2 [phi:printf_ulong->printf_ulong::@2]
  // [78] phi printf_ulong::$2 = 0 [phi:printf_ulong->printf_ulong::@2#0] -- vbuaa=vbuc1 
  lda #0
  jmp __b2
  // [77] phi from printf_ulong to printf_ulong::@1 [phi:printf_ulong->printf_ulong::@1]
  // printf_ulong::@1
__b1:
  // [78] phi from printf_ulong::@1 to printf_ulong::@2 [phi:printf_ulong::@1->printf_ulong::@2]
  // [78] phi printf_ulong::$2 = '+' [phi:printf_ulong::@1->printf_ulong::@2#0] -- vbuaa=vbuc1 
  lda #'+'
  // printf_ulong::@2
__b2:
  // [79] *((char *)&printf_buffer) = printf_ulong::$2 -- _deref_pbuc1=vbuaa 
  // Handle any sign
  sta printf_buffer
  // [80] ultoa::value#2 = printf_ulong::uvalue -- vdum1=vdum2 
  lda uvalue
  sta ultoa.value
  lda uvalue+1
  sta ultoa.value+1
  lda uvalue+2
  sta ultoa.value+2
  lda uvalue+3
  sta ultoa.value+3
  // [81] ultoa::radix#1 = printf_ulong::format_radix -- vbuaa=vbum1 
  lda format_radix
  // [82] call ultoa
// Format number into buffer
  // [332] phi from printf_ulong::@2 to ultoa [phi:printf_ulong::@2->ultoa]
  // [332] phi ultoa::value#10 = ultoa::value#2 [phi:printf_ulong::@2->ultoa#0] -- register_copy 
  // [332] phi ultoa::radix#2 = ultoa::radix#1 [phi:printf_ulong::@2->ultoa#1] -- register_copy 
  jsr ultoa
  // printf_ulong::@3
  // [83] printf_number_buffer::putc#1 = printf_ulong::putc
  // [84] *(&printf_number_buffer::buffer) = memcpy(*(&printf_buffer), struct printf_buffer_number, SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER
!:
  lda printf_buffer-1,y
  sta printf_number_buffer.buffer-1,y
  dey
  bne !-
  // [85] printf_number_buffer::format_min_length#1 = printf_ulong::format_min_length -- vbuxx=vbum1 
  ldx format_min_length
  // [86] printf_number_buffer::format_justify_left#1 = printf_ulong::format_justify_left -- vbum1=vbum2 
  lda format_justify_left
  sta printf_number_buffer.format_justify_left
  // [87] printf_number_buffer::format_zero_padding#1 = printf_ulong::format_zero_padding -- vbum1=vbum2 
  lda format_zero_padding
  sta printf_number_buffer.format_zero_padding
  // [88] printf_number_buffer::format_upper_case#1 = printf_ulong::format_upper_case -- vbum1=vbum2 
  lda format_upper_case
  sta printf_number_buffer.format_upper_case
  // [89] call printf_number_buffer
// Print using format
  // [259] phi from printf_ulong::@3 to printf_number_buffer [phi:printf_ulong::@3->printf_number_buffer]
  // [259] phi printf_number_buffer::format_upper_case#10 = printf_number_buffer::format_upper_case#1 [phi:printf_ulong::@3->printf_number_buffer#0] -- register_copy 
  // [259] phi printf_number_buffer::putc#10 = printf_number_buffer::putc#1 [phi:printf_ulong::@3->printf_number_buffer#1] -- register_copy 
  // [259] phi printf_number_buffer::format_zero_padding#10 = printf_number_buffer::format_zero_padding#1 [phi:printf_ulong::@3->printf_number_buffer#2] -- register_copy 
  // [259] phi printf_number_buffer::format_justify_left#10 = printf_number_buffer::format_justify_left#1 [phi:printf_ulong::@3->printf_number_buffer#3] -- register_copy 
  // [259] phi printf_number_buffer::format_min_length#10 = printf_number_buffer::format_min_length#1 [phi:printf_ulong::@3->printf_number_buffer#4] -- register_copy 
  jsr printf_number_buffer
  // printf_ulong::@return
  // [90] return 
  rts
.segment Data
  uvalue: .dword 0
.segment Data
  format_min_length: .byte 0
.segment Data
  format_justify_left: .byte 0
.segment Data
  format_sign_always: .byte 0
.segment Data
  format_zero_padding: .byte 0
.segment Data
  format_upper_case: .byte 0
.segment Data
  format_radix: .byte 0
}

    // code segment
.segment Code
  // printf_sint
// // Print a signed integer using a specific format
// void printf_lib.printf_sint(__zp(4) void (*putc)(char), __mem() int value, __mem() char format_min_length, __mem() char format_justify_left, __mem() char format_sign_always, __mem() char format_zero_padding, __mem() char format_upper_case, __mem() char format_radix)
printf_sint: {

    // constants

    // variables

  .label putc = $c
    // [58] *((char *)&printf_buffer) = 0 -- _deref_pbuc1=vbuc2 
  // Handle any sign
  lda #0
  sta printf_buffer
  // [59] if(printf_sint::value<0) goto printf_sint::@1 -- vwsm1_lt_0_then_la1 
  lda value+1
  bmi __b1
  // printf_sint::@3
  // [60] if(0==printf_sint::format_sign_always) goto printf_sint::@2 -- 0_eq_vbum1_then_la1 
  lda format_sign_always
  beq __b2
  // printf_sint::@4
  // [61] *((char *)&printf_buffer) = '+' -- _deref_pbuc1=vbuc2 
  lda #'+'
  sta printf_buffer
  // printf_sint::@2
__b2:
  // [62] utoa::value#1 = (unsigned int)printf_sint::value -- vwum1=vwum2 
  lda value
  sta utoa.value
  lda value+1
  sta utoa.value+1
  // [63] utoa::radix#0 = printf_sint::format_radix -- vbuaa=vbum1 
  lda format_radix
  // [64] call utoa
  // [301] phi from printf_sint::@2 to utoa [phi:printf_sint::@2->utoa]
  // [301] phi utoa::value#10 = utoa::value#1 [phi:printf_sint::@2->utoa#0] -- register_copy 
  // [301] phi utoa::radix#2 = utoa::radix#0 [phi:printf_sint::@2->utoa#1] -- register_copy 
  jsr utoa
  // printf_sint::@5
  // [65] printf_number_buffer::putc#2 = printf_sint::putc
  // [66] *(&printf_number_buffer::buffer) = memcpy(*(&printf_buffer), struct printf_buffer_number, SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER
!:
  lda printf_buffer-1,y
  sta printf_number_buffer.buffer-1,y
  dey
  bne !-
  // [67] printf_number_buffer::format_min_length#2 = printf_sint::format_min_length -- vbuxx=vbum1 
  ldx format_min_length
  // [68] printf_number_buffer::format_justify_left#2 = printf_sint::format_justify_left -- vbum1=vbum2 
  lda format_justify_left
  sta printf_number_buffer.format_justify_left
  // [69] printf_number_buffer::format_zero_padding#2 = printf_sint::format_zero_padding -- vbum1=vbum2 
  lda format_zero_padding
  sta printf_number_buffer.format_zero_padding
  // [70] printf_number_buffer::format_upper_case#2 = printf_sint::format_upper_case -- vbum1=vbum2 
  lda format_upper_case
  sta printf_number_buffer.format_upper_case
  // [71] call printf_number_buffer
// Print using format
  // [259] phi from printf_sint::@5 to printf_number_buffer [phi:printf_sint::@5->printf_number_buffer]
  // [259] phi printf_number_buffer::format_upper_case#10 = printf_number_buffer::format_upper_case#2 [phi:printf_sint::@5->printf_number_buffer#0] -- register_copy 
  // [259] phi printf_number_buffer::putc#10 = printf_number_buffer::putc#2 [phi:printf_sint::@5->printf_number_buffer#1] -- register_copy 
  // [259] phi printf_number_buffer::format_zero_padding#10 = printf_number_buffer::format_zero_padding#2 [phi:printf_sint::@5->printf_number_buffer#2] -- register_copy 
  // [259] phi printf_number_buffer::format_justify_left#10 = printf_number_buffer::format_justify_left#2 [phi:printf_sint::@5->printf_number_buffer#3] -- register_copy 
  // [259] phi printf_number_buffer::format_min_length#10 = printf_number_buffer::format_min_length#2 [phi:printf_sint::@5->printf_number_buffer#4] -- register_copy 
  jsr printf_number_buffer
  // printf_sint::@return
  // [72] return 
  rts
  // printf_sint::@1
__b1:
  // [73] printf_sint::$4 = - printf_sint::value -- vwsm1=_neg_vwsm1 
  lda #0
  sec
  sbc printf_sint__4
  sta printf_sint__4
  lda #0
  sbc printf_sint__4+1
  sta printf_sint__4+1
  // [74] printf_sint::value = printf_sint::$4
// Negative
  // [75] *((char *)&printf_buffer) = '-' -- _deref_pbuc1=vbuc2 
  lda #'-'
  sta printf_buffer
  jmp __b2
.segment Data
  .label value = printf_sint__4
.segment Data
  format_min_length: .byte 0
.segment Data
  format_justify_left: .byte 0
.segment Data
  format_sign_always: .byte 0
.segment Data
  format_zero_padding: .byte 0
.segment Data
  format_upper_case: .byte 0
.segment Data
  format_radix: .byte 0
.segment Data
  printf_sint__4: .word 0
}

    // code segment
.segment Code
  // printf_uint
// Print an unsigned int using a specific format
// void printf_lib.printf_uint(__zp(4) void (*putc)(char), __mem() unsigned int uvalue, __mem() char format_min_length, __mem() char format_justify_left, __mem() char format_sign_always, __mem() char format_zero_padding, __mem() char format_upper_case, __mem() char format_radix)
printf_uint: {

    // constants

    // variables

  .label putc = $c
    // [43] if(0!=printf_uint::format_sign_always) goto printf_uint::@1 -- 0_neq_vbum1_then_la1 
  lda format_sign_always
  bne __b1
  // [45] phi from printf_uint to printf_uint::@2 [phi:printf_uint->printf_uint::@2]
  // [45] phi printf_uint::$2 = 0 [phi:printf_uint->printf_uint::@2#0] -- vbuaa=vbuc1 
  lda #0
  jmp __b2
  // [44] phi from printf_uint to printf_uint::@1 [phi:printf_uint->printf_uint::@1]
  // printf_uint::@1
__b1:
  // [45] phi from printf_uint::@1 to printf_uint::@2 [phi:printf_uint::@1->printf_uint::@2]
  // [45] phi printf_uint::$2 = '+' [phi:printf_uint::@1->printf_uint::@2#0] -- vbuaa=vbuc1 
  lda #'+'
  // printf_uint::@2
__b2:
  // [46] *((char *)&printf_buffer) = printf_uint::$2 -- _deref_pbuc1=vbuaa 
  // void printf_uint(void (*putc)(char), unsigned int uvalue, struct printf_format_number format) {
  // Handle any sign
  sta printf_buffer
  // [47] utoa::value#2 = printf_uint::uvalue -- vwum1=vwum2 
  lda uvalue
  sta utoa.value
  lda uvalue+1
  sta utoa.value+1
  // [48] utoa::radix#1 = printf_uint::format_radix -- vbuaa=vbum1 
  lda format_radix
  // [49] call utoa
// Format number into buffer
  // [301] phi from printf_uint::@2 to utoa [phi:printf_uint::@2->utoa]
  // [301] phi utoa::value#10 = utoa::value#2 [phi:printf_uint::@2->utoa#0] -- register_copy 
  // [301] phi utoa::radix#2 = utoa::radix#1 [phi:printf_uint::@2->utoa#1] -- register_copy 
  jsr utoa
  // printf_uint::@3
  // [50] printf_number_buffer::putc#3 = printf_uint::putc
  // [51] *(&printf_number_buffer::buffer) = memcpy(*(&printf_buffer), struct printf_buffer_number, SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER
!:
  lda printf_buffer-1,y
  sta printf_number_buffer.buffer-1,y
  dey
  bne !-
  // [52] printf_number_buffer::format_min_length#3 = printf_uint::format_min_length -- vbuxx=vbum1 
  ldx format_min_length
  // [53] printf_number_buffer::format_justify_left#3 = printf_uint::format_justify_left -- vbum1=vbum2 
  lda format_justify_left
  sta printf_number_buffer.format_justify_left
  // [54] printf_number_buffer::format_zero_padding#3 = printf_uint::format_zero_padding -- vbum1=vbum2 
  lda format_zero_padding
  sta printf_number_buffer.format_zero_padding
  // [55] printf_number_buffer::format_upper_case#3 = printf_uint::format_upper_case -- vbum1=vbum2 
  lda format_upper_case
  sta printf_number_buffer.format_upper_case
  // [56] call printf_number_buffer
// Print using format
  // [259] phi from printf_uint::@3 to printf_number_buffer [phi:printf_uint::@3->printf_number_buffer]
  // [259] phi printf_number_buffer::format_upper_case#10 = printf_number_buffer::format_upper_case#3 [phi:printf_uint::@3->printf_number_buffer#0] -- register_copy 
  // [259] phi printf_number_buffer::putc#10 = printf_number_buffer::putc#3 [phi:printf_uint::@3->printf_number_buffer#1] -- register_copy 
  // [259] phi printf_number_buffer::format_zero_padding#10 = printf_number_buffer::format_zero_padding#3 [phi:printf_uint::@3->printf_number_buffer#2] -- register_copy 
  // [259] phi printf_number_buffer::format_justify_left#10 = printf_number_buffer::format_justify_left#3 [phi:printf_uint::@3->printf_number_buffer#3] -- register_copy 
  // [259] phi printf_number_buffer::format_min_length#10 = printf_number_buffer::format_min_length#3 [phi:printf_uint::@3->printf_number_buffer#4] -- register_copy 
  jsr printf_number_buffer
  // printf_uint::@return
  // [57] return 
  rts
.segment Data
  uvalue: .word 0
.segment Data
  format_min_length: .byte 0
.segment Data
  format_justify_left: .byte 0
.segment Data
  format_sign_always: .byte 0
.segment Data
  format_zero_padding: .byte 0
.segment Data
  format_upper_case: .byte 0
.segment Data
  format_radix: .byte 0
}

    // code segment
.segment Code
  // printf_schar
// Print a signed char using a specific format
// void printf_lib.printf_schar(__zp(4) void (*putc)(char), __mem() signed char value, __mem() char format_min_length, __mem() char format_justify_left, __mem() char format_sign_always, __mem() char format_zero_padding, __mem() char format_upper_case, __mem() char format_radix)
printf_schar: {

    // constants

    // variables

  .label putc = $c
    // [25] *((char *)&printf_buffer) = 0 -- _deref_pbuc1=vbuc2 
  // Handle any sign
  lda #0
  sta printf_buffer
  // [26] if(printf_schar::value<0) goto printf_schar::@1 -- vbsm1_lt_0_then_la1 
  lda value
  bmi __b1
  // printf_schar::@3
  // [27] if(0==printf_schar::format_sign_always) goto printf_schar::@2 -- 0_eq_vbum1_then_la1 
  lda format_sign_always
  beq __b2
  // printf_schar::@4
  // [28] *((char *)&printf_buffer) = '+' -- _deref_pbuc1=vbuc2 
  lda #'+'
  sta printf_buffer
  // printf_schar::@2
__b2:
  // [29] uctoa::value#1 = (char)printf_schar::value -- vbuxx=vbum1 
  ldx value
  // [30] uctoa::radix#0 = printf_schar::format_radix -- vbuaa=vbum1 
  lda format_radix
  // [31] call uctoa
  // [230] phi from printf_schar::@2 to uctoa [phi:printf_schar::@2->uctoa]
  // [230] phi uctoa::value#10 = uctoa::value#1 [phi:printf_schar::@2->uctoa#0] -- register_copy 
  // [230] phi uctoa::radix#2 = uctoa::radix#0 [phi:printf_schar::@2->uctoa#1] -- register_copy 
  jsr uctoa
  // printf_schar::@5
  // [32] printf_number_buffer::putc#4 = printf_schar::putc
  // [33] *(&printf_number_buffer::buffer) = memcpy(*(&printf_buffer), struct printf_buffer_number, SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER
!:
  lda printf_buffer-1,y
  sta printf_number_buffer.buffer-1,y
  dey
  bne !-
  // [34] printf_number_buffer::format_min_length#4 = printf_schar::format_min_length -- vbuxx=vbum1 
  ldx format_min_length
  // [35] printf_number_buffer::format_justify_left#4 = printf_schar::format_justify_left -- vbum1=vbum2 
  lda format_justify_left
  sta printf_number_buffer.format_justify_left
  // [36] printf_number_buffer::format_zero_padding#4 = printf_schar::format_zero_padding -- vbum1=vbum2 
  lda format_zero_padding
  sta printf_number_buffer.format_zero_padding
  // [37] printf_number_buffer::format_upper_case#4 = printf_schar::format_upper_case -- vbum1=vbum2 
  lda format_upper_case
  sta printf_number_buffer.format_upper_case
  // [38] call printf_number_buffer
// Print using format
  // [259] phi from printf_schar::@5 to printf_number_buffer [phi:printf_schar::@5->printf_number_buffer]
  // [259] phi printf_number_buffer::format_upper_case#10 = printf_number_buffer::format_upper_case#4 [phi:printf_schar::@5->printf_number_buffer#0] -- register_copy 
  // [259] phi printf_number_buffer::putc#10 = printf_number_buffer::putc#4 [phi:printf_schar::@5->printf_number_buffer#1] -- register_copy 
  // [259] phi printf_number_buffer::format_zero_padding#10 = printf_number_buffer::format_zero_padding#4 [phi:printf_schar::@5->printf_number_buffer#2] -- register_copy 
  // [259] phi printf_number_buffer::format_justify_left#10 = printf_number_buffer::format_justify_left#4 [phi:printf_schar::@5->printf_number_buffer#3] -- register_copy 
  // [259] phi printf_number_buffer::format_min_length#10 = printf_number_buffer::format_min_length#4 [phi:printf_schar::@5->printf_number_buffer#4] -- register_copy 
  jsr printf_number_buffer
  // printf_schar::@return
  // [39] return 
  rts
  // printf_schar::@1
__b1:
  // [40] printf_schar::$4 = - printf_schar::value -- vbsaa=_neg_vbsm1 
  lda value
  eor #$ff
  clc
  adc #1
  // [41] printf_schar::value = printf_schar::$4 -- vbsm1=vbsaa 
  // Negative
  sta value
  // [42] *((char *)&printf_buffer) = '-' -- _deref_pbuc1=vbuc2 
  lda #'-'
  sta printf_buffer
  jmp __b2
.segment Data
  value: .byte 0
.segment Data
  format_min_length: .byte 0
.segment Data
  format_justify_left: .byte 0
.segment Data
  format_sign_always: .byte 0
.segment Data
  format_zero_padding: .byte 0
.segment Data
  format_upper_case: .byte 0
.segment Data
  format_radix: .byte 0
}

    // code segment
.segment Code
  // printf_uchar
// Print an unsigned char using a specific format
// void printf_lib.printf_uchar(__zp(4) void (*putc)(char), __mem() char uvalue, __mem() char format_min_length, __mem() char format_justify_left, __mem() char format_sign_always, __mem() char format_zero_padding, __mem() char format_upper_case, __mem() char format_radix)
printf_uchar: {

    // constants

    // variables

  .label putc = $c
    // [10] if(0!=printf_uchar::format_sign_always) goto printf_uchar::@1 -- 0_neq_vbum1_then_la1 
  lda format_sign_always
  bne __b1
  // [12] phi from printf_uchar to printf_uchar::@2 [phi:printf_uchar->printf_uchar::@2]
  // [12] phi printf_uchar::$2 = 0 [phi:printf_uchar->printf_uchar::@2#0] -- vbuaa=vbuc1 
  lda #0
  jmp __b2
  // [11] phi from printf_uchar to printf_uchar::@1 [phi:printf_uchar->printf_uchar::@1]
  // printf_uchar::@1
__b1:
  // [12] phi from printf_uchar::@1 to printf_uchar::@2 [phi:printf_uchar::@1->printf_uchar::@2]
  // [12] phi printf_uchar::$2 = '+' [phi:printf_uchar::@1->printf_uchar::@2#0] -- vbuaa=vbuc1 
  lda #'+'
  // printf_uchar::@2
__b2:
  // [13] *((char *)&printf_buffer) = printf_uchar::$2 -- _deref_pbuc1=vbuaa 
  // Handle any sign
  sta printf_buffer
  // [14] uctoa::value#2 = printf_uchar::uvalue -- vbuxx=vbum1 
  ldx uvalue
  // [15] uctoa::radix#1 = printf_uchar::format_radix -- vbuaa=vbum1 
  lda format_radix
  // [16] call uctoa
// Format number into buffer
  // [230] phi from printf_uchar::@2 to uctoa [phi:printf_uchar::@2->uctoa]
  // [230] phi uctoa::value#10 = uctoa::value#2 [phi:printf_uchar::@2->uctoa#0] -- register_copy 
  // [230] phi uctoa::radix#2 = uctoa::radix#1 [phi:printf_uchar::@2->uctoa#1] -- register_copy 
  jsr uctoa
  // printf_uchar::@3
  // [17] printf_number_buffer::putc#5 = printf_uchar::putc
  // [18] *(&printf_number_buffer::buffer) = memcpy(*(&printf_buffer), struct printf_buffer_number, SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER
!:
  lda printf_buffer-1,y
  sta printf_number_buffer.buffer-1,y
  dey
  bne !-
  // [19] printf_number_buffer::format_min_length#5 = printf_uchar::format_min_length -- vbuxx=vbum1 
  ldx format_min_length
  // [20] printf_number_buffer::format_justify_left#5 = printf_uchar::format_justify_left -- vbum1=vbum2 
  lda format_justify_left
  sta printf_number_buffer.format_justify_left
  // [21] printf_number_buffer::format_zero_padding#5 = printf_uchar::format_zero_padding -- vbum1=vbum2 
  lda format_zero_padding
  sta printf_number_buffer.format_zero_padding
  // [22] printf_number_buffer::format_upper_case#5 = printf_uchar::format_upper_case -- vbum1=vbum2 
  lda format_upper_case
  sta printf_number_buffer.format_upper_case
  // [23] call printf_number_buffer
// Print using format
  // [259] phi from printf_uchar::@3 to printf_number_buffer [phi:printf_uchar::@3->printf_number_buffer]
  // [259] phi printf_number_buffer::format_upper_case#10 = printf_number_buffer::format_upper_case#5 [phi:printf_uchar::@3->printf_number_buffer#0] -- register_copy 
  // [259] phi printf_number_buffer::putc#10 = printf_number_buffer::putc#5 [phi:printf_uchar::@3->printf_number_buffer#1] -- register_copy 
  // [259] phi printf_number_buffer::format_zero_padding#10 = printf_number_buffer::format_zero_padding#5 [phi:printf_uchar::@3->printf_number_buffer#2] -- register_copy 
  // [259] phi printf_number_buffer::format_justify_left#10 = printf_number_buffer::format_justify_left#5 [phi:printf_uchar::@3->printf_number_buffer#3] -- register_copy 
  // [259] phi printf_number_buffer::format_min_length#10 = printf_number_buffer::format_min_length#5 [phi:printf_uchar::@3->printf_number_buffer#4] -- register_copy 
  jsr printf_number_buffer
  // printf_uchar::@return
  // [24] return 
  rts
.segment Data
  uvalue: .byte 0
.segment Data
  format_min_length: .byte 0
.segment Data
  format_justify_left: .byte 0
.segment Data
  format_sign_always: .byte 0
.segment Data
  format_zero_padding: .byte 0
.segment Data
  format_upper_case: .byte 0
.segment Data
  format_radix: .byte 0
}

    // code segment
.segment Code
  // printf_number_buffer
// Print the contents of the number buffer using a specific format.
// This handles minimum length, zero-filling, and left/right justification from the format
// void printf_number_buffer(__zp(4) void (*putc)(char), __mem() struct printf_buffer_number buffer, __register(X) char format_min_length, __mem() char format_justify_left, char format_sign_always, __mem() char format_zero_padding, __mem() char format_upper_case, char format_radix)
printf_number_buffer: {

    // constants

    // variables

  .label putc = $c
    // [260] if(0==printf_number_buffer::format_min_length#10) goto printf_number_buffer::@1 -- 0_eq_vbuxx_then_la1 
  cpx #0
  beq __b6
  // [261] phi from printf_number_buffer to printf_number_buffer::@6 [phi:printf_number_buffer->printf_number_buffer::@6]
  // printf_number_buffer::@6
  // [262] call strlen
  // [387] phi from printf_number_buffer::@6 to strlen [phi:printf_number_buffer::@6->strlen]
  jsr strlen
  // [263] strlen::return#2 = strlen::len#2
  // printf_number_buffer::@14
  // [264] printf_number_buffer::$19 = strlen::return#2
  // [265] printf_number_buffer::len#0 = (signed char)printf_number_buffer::$19 -- vbsyy=_sbyte_vwum1 
  // There is a minimum length - work out the padding
  ldy printf_number_buffer__19
  // [266] if(0==*((char *)&printf_number_buffer::buffer)) goto printf_number_buffer::@13 -- 0_eq__deref_pbuc1_then_la1 
  lda buffer
  beq __b13
  // printf_number_buffer::@7
  // [267] printf_number_buffer::len#1 = ++ printf_number_buffer::len#0 -- vbsyy=_inc_vbsyy 
  iny
  // [268] phi from printf_number_buffer::@14 printf_number_buffer::@7 to printf_number_buffer::@13 [phi:printf_number_buffer::@14/printf_number_buffer::@7->printf_number_buffer::@13]
  // [268] phi printf_number_buffer::len#2 = printf_number_buffer::len#0 [phi:printf_number_buffer::@14/printf_number_buffer::@7->printf_number_buffer::@13#0] -- register_copy 
  // printf_number_buffer::@13
__b13:
  // [269] printf_number_buffer::padding#1 = (signed char)printf_number_buffer::format_min_length#10 - printf_number_buffer::len#2 -- vbsm1=vbsxx_minus_vbsyy 
  txa
  sty.z $ff
  sec
  sbc.z $ff
  sta padding
  // [270] if(printf_number_buffer::padding#1>=0) goto printf_number_buffer::@20 -- vbsm1_ge_0_then_la1 
  cmp #0
  bpl __b1
  // [272] phi from printf_number_buffer printf_number_buffer::@13 to printf_number_buffer::@1 [phi:printf_number_buffer/printf_number_buffer::@13->printf_number_buffer::@1]
__b6:
  // [272] phi printf_number_buffer::padding#10 = 0 [phi:printf_number_buffer/printf_number_buffer::@13->printf_number_buffer::@1#0] -- vbsm1=vbsc1 
  lda #0
  sta padding
  // [271] phi from printf_number_buffer::@13 to printf_number_buffer::@20 [phi:printf_number_buffer::@13->printf_number_buffer::@20]
  // printf_number_buffer::@20
  // [272] phi from printf_number_buffer::@20 to printf_number_buffer::@1 [phi:printf_number_buffer::@20->printf_number_buffer::@1]
  // [272] phi printf_number_buffer::padding#10 = printf_number_buffer::padding#1 [phi:printf_number_buffer::@20->printf_number_buffer::@1#0] -- register_copy 
  // printf_number_buffer::@1
__b1:
  // [273] if(0!=printf_number_buffer::format_justify_left#10) goto printf_number_buffer::@2 -- 0_neq_vbum1_then_la1 
  lda format_justify_left
  bne __b2
  // printf_number_buffer::@16
  // [274] if(0!=printf_number_buffer::format_zero_padding#10) goto printf_number_buffer::@2 -- 0_neq_vbum1_then_la1 
  lda format_zero_padding
  bne __b2
  // printf_number_buffer::@15
  // [275] if(0!=printf_number_buffer::padding#10) goto printf_number_buffer::@8 -- 0_neq_vbsm1_then_la1 
  lda padding
  cmp #0
  bne __b8
  jmp __b2
  // printf_number_buffer::@8
__b8:
  // [276] printf_padding::putc#0 = printf_number_buffer::putc#10
  // [277] printf_padding::length#0 = (char)printf_number_buffer::padding#10 -- vbum1=vbum2 
  lda padding
  sta printf_padding.length
  // [278] call printf_padding
  // [393] phi from printf_number_buffer::@8 to printf_padding [phi:printf_number_buffer::@8->printf_padding]
  // [393] phi printf_padding::putc#5 = printf_padding::putc#0 [phi:printf_number_buffer::@8->printf_padding#0] -- register_copy 
  // [393] phi printf_padding::pad#5 = ' ' [phi:printf_number_buffer::@8->printf_padding#1] -- vbum1=vbuc1 
  lda #' '
  sta printf_padding.pad
  // [393] phi printf_padding::length#4 = printf_padding::length#0 [phi:printf_number_buffer::@8->printf_padding#2] -- register_copy 
  jsr printf_padding
  // printf_number_buffer::@2
__b2:
  // [279] if(0==*((char *)&printf_number_buffer::buffer)) goto printf_number_buffer::@3 -- 0_eq__deref_pbuc1_then_la1 
  lda buffer
  beq __b3
  // printf_number_buffer::@9
  // [280] stackpush(char) = *((char *)&printf_number_buffer::buffer) -- _stackpushbyte_=_deref_pbuc1 
  pha
  // [281] callexecute *printf_number_buffer::putc#10  -- call__deref_pprz1 
  jsr icall2
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // printf_number_buffer::@3
__b3:
  // [283] if(0==printf_number_buffer::format_zero_padding#10) goto printf_number_buffer::@4 -- 0_eq_vbum1_then_la1 
  lda format_zero_padding
  beq __b4
  // printf_number_buffer::@17
  // [284] if(0!=printf_number_buffer::padding#10) goto printf_number_buffer::@10 -- 0_neq_vbsm1_then_la1 
  lda padding
  cmp #0
  bne __b10
  jmp __b4
  // printf_number_buffer::@10
__b10:
  // [285] printf_padding::putc#1 = printf_number_buffer::putc#10
  // [286] printf_padding::length#1 = (char)printf_number_buffer::padding#10 -- vbum1=vbum2 
  lda padding
  sta printf_padding.length
  // [287] call printf_padding
  // [393] phi from printf_number_buffer::@10 to printf_padding [phi:printf_number_buffer::@10->printf_padding]
  // [393] phi printf_padding::putc#5 = printf_padding::putc#1 [phi:printf_number_buffer::@10->printf_padding#0] -- register_copy 
  // [393] phi printf_padding::pad#5 = '0' [phi:printf_number_buffer::@10->printf_padding#1] -- vbum1=vbuc1 
  lda #'0'
  sta printf_padding.pad
  // [393] phi printf_padding::length#4 = printf_padding::length#1 [phi:printf_number_buffer::@10->printf_padding#2] -- register_copy 
  jsr printf_padding
  // printf_number_buffer::@4
__b4:
  // [288] if(0==printf_number_buffer::format_upper_case#10) goto printf_number_buffer::@5 -- 0_eq_vbum1_then_la1 
  lda format_upper_case
  beq __b5
  // [289] phi from printf_number_buffer::@4 to printf_number_buffer::@11 [phi:printf_number_buffer::@4->printf_number_buffer::@11]
  // printf_number_buffer::@11
  // [290] call strupr
  // [401] phi from printf_number_buffer::@11 to strupr [phi:printf_number_buffer::@11->strupr]
  jsr strupr
  // printf_number_buffer::@5
__b5:
  // [291] printf_str::putc = printf_number_buffer::putc#10 -- pprz1=pprz2 
  lda.z putc
  sta.z printf_lib.printf_str.putc
  lda.z putc+1
  sta.z printf_lib.printf_str.putc+1
  // [292] printf_str::s = (char *)&printf_number_buffer::buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS -- pbuz1=pbuc1 
  lda #<buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z printf_lib.printf_str.s
  lda #>buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z printf_lib.printf_str.s+1
  // [293] callexecute printf_str  -- call_var_near 
  jsr printf_lib.printf_str
  // [294] if(0==printf_number_buffer::format_justify_left#10) goto printf_number_buffer::@return -- 0_eq_vbum1_then_la1 
  lda format_justify_left
  beq __breturn
  // printf_number_buffer::@19
  // [295] if(0!=printf_number_buffer::format_zero_padding#10) goto printf_number_buffer::@return -- 0_neq_vbum1_then_la1 
  lda format_zero_padding
  bne __breturn
  // printf_number_buffer::@18
  // [296] if(0!=printf_number_buffer::padding#10) goto printf_number_buffer::@12 -- 0_neq_vbsm1_then_la1 
  lda padding
  cmp #0
  bne __b12
  rts
  // printf_number_buffer::@12
__b12:
  // [297] printf_padding::putc#2 = printf_number_buffer::putc#10
  // [298] printf_padding::length#2 = (char)printf_number_buffer::padding#10 -- vbum1=vbum2 
  lda padding
  sta printf_padding.length
  // [299] call printf_padding
  // [393] phi from printf_number_buffer::@12 to printf_padding [phi:printf_number_buffer::@12->printf_padding]
  // [393] phi printf_padding::putc#5 = printf_padding::putc#2 [phi:printf_number_buffer::@12->printf_padding#0] -- register_copy 
  // [393] phi printf_padding::pad#5 = ' ' [phi:printf_number_buffer::@12->printf_padding#1] -- vbum1=vbuc1 
  lda #' '
  sta printf_padding.pad
  // [393] phi printf_padding::length#4 = printf_padding::length#2 [phi:printf_number_buffer::@12->printf_padding#2] -- register_copy 
  jsr printf_padding
  // printf_number_buffer::@return
__breturn:
  // [300] return 
  rts
icall2:
  jmp (putc)
.segment Data
  buffer: .fill SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER, 0
.segment Data
  .label printf_number_buffer__19 = strlen.len
.segment Data
  format_justify_left: .byte 0
.segment Data
  format_zero_padding: .byte 0
.segment Data
  format_upper_case: .byte 0
.segment Data
  padding: .byte 0
}

    // code segment
.segment Code
  // __printf_lib_start
// void printf_lib.__printf_lib_start()
__printf_lib_start: {

    // constants

    // variables

    // __printf_lib_start::__init1
  // [1] conio_cursor_x = 0 -- vbum1=vbuc1 
  lda #0
  sta conio_cursor_x
  // [2] conio_cursor_y = 0 -- vbum1=vbuc1 
  sta conio_cursor_y
  // [3] conio_line_text = DEFAULT_SCREEN -- pbuz1=pbuc1 
  lda #<DEFAULT_SCREEN
  sta.z conio_line_text
  lda #>DEFAULT_SCREEN
  sta.z conio_line_text+1
  // [4] conio_line_color = COLORRAM -- pbuz1=pbuc1 
  lda #<COLORRAM
  sta.z conio_line_color
  lda #>COLORRAM
  sta.z conio_line_color+1
  // [5] conio_textcolor = LIGHT_BLUE -- vbum1=vbuc1 
  lda #LIGHT_BLUE
  sta conio_textcolor
  // [6] conio_display_cursor = 0 -- vbum1=vbuc1 
  lda #0
  sta conio_display_cursor
  // [7] conio_scroll_enable = 1 -- vbum1=vbuc1 
  lda #1
  sta conio_scroll_enable
  // [8] call conio_c64_init
  jsr printf_lib.conio_c64_init
  // __printf_lib_start::@return
  // [9] return 
  rts
}

    // Exported Global Data
.segment Data
  // The digits used for numbers
  DIGITS: .text "0123456789abcdef"
.segment Data
  // Values of binary digits
  RADIX_BINARY_VALUES_CHAR: .byte $80, $40, $20, $10, 8, 4, 2
.segment Data
  // Values of octal digits
  RADIX_OCTAL_VALUES_CHAR: .byte $40, 8
.segment Data
  // Values of decimal digits
  RADIX_DECIMAL_VALUES_CHAR: .byte $64, $a
.segment Data
  // Values of hexadecimal digits
  RADIX_HEXADECIMAL_VALUES_CHAR: .byte $10
.segment Data
  // Values of binary digits
  RADIX_BINARY_VALUES: .word $8000, $4000, $2000, $1000, $800, $400, $200, $100, $80, $40, $20, $10, 8, 4, 2
.segment Data
  // Values of octal digits
  RADIX_OCTAL_VALUES: .word $8000, $1000, $200, $40, 8
.segment Data
  // Values of decimal digits
  RADIX_DECIMAL_VALUES: .word $2710, $3e8, $64, $a
.segment Data
  // Values of hexadecimal digits
  RADIX_HEXADECIMAL_VALUES: .word $1000, $100, $10
.segment Data
  // Values of binary digits
  RADIX_BINARY_VALUES_LONG: .dword $80000000, $40000000, $20000000, $10000000, $8000000, $4000000, $2000000, $1000000, $800000, $400000, $200000, $100000, $80000, $40000, $20000, $10000, $8000, $4000, $2000, $1000, $800, $400, $200, $100, $80, $40, $20, $10, 8, 4, 2
.segment Data
  // Values of octal digits
  RADIX_OCTAL_VALUES_LONG: .dword $40000000, $8000000, $1000000, $200000, $40000, $8000, $1000, $200, $40, 8
.segment Data
  // Values of decimal digits
  RADIX_DECIMAL_VALUES_LONG: .dword $3b9aca00, $5f5e100, $989680, $f4240, $186a0, $2710, $3e8, $64, $a
.segment Data
  // Values of hexadecimal digits
  RADIX_HEXADECIMAL_VALUES_LONG: .dword $10000000, $1000000, $100000, $10000, $1000, $100, $10
.segment Data
  // The number of bytes on the screen
  // The current cursor x-position
  conio_cursor_x: .byte 0
.segment Data
  // The current cursor y-position
  conio_cursor_y: .byte 0
.segment Data
  // The current text color
  conio_textcolor: .byte 0
.segment Data
  // Is a cursor whown when waiting for input (0: no, other: yes)
  conio_display_cursor: .byte 0
.segment Data
  // Is scrolling enabled when outputting beyond the end of the screen (1: yes, 0: no).
  // If disabled the cursor just moves back to (0,0) instead
  conio_scroll_enable: .byte 0
.segment Data
  // Buffer used for stringified number being printed
  printf_buffer: .fill SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER, 0

} // namespace
