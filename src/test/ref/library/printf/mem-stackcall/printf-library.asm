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

    // [28] callexecute clrscr  -- call_stack_near 
  jsr printf_lib.clrscr
  // [29] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [30] stackpush(const char *) = main::s -- _stackpushptr_=pbuc1 
  lda #>s
  pha
  lda #<s
  pha
  // [31] callexecute printf_str  -- call_stack_near 
  jsr printf_lib.printf_str
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [33] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [34] stackpush(const char *) = main::s1 -- _stackpushptr_=pbuc1 
  lda #>s1
  pha
  lda #<s1
  pha
  // [35] callexecute printf_str  -- call_stack_near 
  jsr printf_lib.printf_str
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [37] stackpush(char) = 'a' -- _stackpushbyte_=vbuc1 
  lda #'a'
  pha
  // [38] callexecute cputc  -- call_stack_near 
  jsr printf_lib.cputc
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [40] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [41] stackpush(const char *) = main::s2 -- _stackpushptr_=pbuc1 
  lda #>s2
  pha
  lda #<s2
  pha
  // [42] callexecute printf_str  -- call_stack_near 
  jsr printf_lib.printf_str
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [44] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [45] stackpush(const char *) = main::s3 -- _stackpushptr_=pbuc1 
  lda #>s3
  pha
  lda #<s3
  pha
  // [46] callexecute printf_str  -- call_stack_near 
  jsr printf_lib.printf_str
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [48] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [49] stackpush(unsigned int) = 0 -- _stackpushword_=vwuc1 
  lda #>0
  pha
  pha
  // [50] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [51] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [52] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [53] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [54] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [55] stackpush(char) = DECIMAL -- _stackpushbyte_=vbuc1 
  lda #DECIMAL
  pha
  // [56] callexecute printf_uint  -- call_stack_near 
  jsr printf_lib.printf_uint
  // sideeffect stackpullpadding($a) -- _stackpullpadding_$a 
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  // [58] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [59] stackpush(const char *) = main::s4 -- _stackpushptr_=pbuc1 
  lda #>s4
  pha
  lda #<s4
  pha
  // [60] callexecute printf_str  -- call_stack_near 
  jsr printf_lib.printf_str
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [62] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [63] stackpush(unsigned int) = (unsigned int)1<<$10-1 -- _stackpushword_=vwuc1 
  lda #>(1<<$10)-1
  pha
  lda #<(1<<$10)-1
  pha
  // [64] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [65] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [66] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [67] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [68] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [69] stackpush(char) = DECIMAL -- _stackpushbyte_=vbuc1 
  lda #DECIMAL
  pha
  // [70] callexecute printf_uint  -- call_stack_near 
  jsr printf_lib.printf_uint
  // sideeffect stackpullpadding($a) -- _stackpullpadding_$a 
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  // [72] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [73] stackpush(const char *) = main::s2 -- _stackpushptr_=pbuc1 
  lda #>s2
  pha
  lda #<s2
  pha
  // [74] callexecute printf_str  -- call_stack_near 
  jsr printf_lib.printf_str
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [76] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [77] stackpush(const char *) = main::s6 -- _stackpushptr_=pbuc1 
  lda #>s6
  pha
  lda #<s6
  pha
  // [78] callexecute printf_str  -- call_stack_near 
  jsr printf_lib.printf_str
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [80] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [81] stackpush(int) = (int)-1<<$f -- _stackpushsword_=vwsc1 
  lda #>-(1<<$f)
  pha
  lda #<-(1<<$f)
  pha
  // [82] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [83] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [84] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [85] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [86] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [87] stackpush(char) = DECIMAL -- _stackpushbyte_=vbuc1 
  lda #DECIMAL
  pha
  // [88] callexecute printf_sint  -- call_stack_near 
  jsr printf_lib.printf_sint
  // sideeffect stackpullpadding($a) -- _stackpullpadding_$a 
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  // [90] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [91] stackpush(const char *) = main::s4 -- _stackpushptr_=pbuc1 
  lda #>s4
  pha
  lda #<s4
  pha
  // [92] callexecute printf_str  -- call_stack_near 
  jsr printf_lib.printf_str
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [94] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [95] stackpush(int) = (int)1<<$f-1 -- _stackpushsword_=vwsc1 
  lda #>(1<<$f)-1
  pha
  lda #<(1<<$f)-1
  pha
  // [96] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [97] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [98] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [99] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [100] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [101] stackpush(char) = DECIMAL -- _stackpushbyte_=vbuc1 
  lda #DECIMAL
  pha
  // [102] callexecute printf_sint  -- call_stack_near 
  jsr printf_lib.printf_sint
  // sideeffect stackpullpadding($a) -- _stackpullpadding_$a 
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  // [104] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [105] stackpush(const char *) = main::s2 -- _stackpushptr_=pbuc1 
  lda #>s2
  pha
  lda #<s2
  pha
  // [106] callexecute printf_str  -- call_stack_near 
  jsr printf_lib.printf_str
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [108] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [109] stackpush(const char *) = main::s9 -- _stackpushptr_=pbuc1 
  lda #>s9
  pha
  lda #<s9
  pha
  // [110] callexecute printf_str  -- call_stack_near 
  jsr printf_lib.printf_str
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [112] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [113] stackpush(unsigned long) = 0 -- _stackpushdword_=vduc1 
  lda #>0>>$10
  pha
  lda #<0>>$10
  pha
  lda #>0
  pha
  pha
  // [114] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [115] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [116] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [117] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [118] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [119] stackpush(char) = DECIMAL -- _stackpushbyte_=vbuc1 
  lda #DECIMAL
  pha
  // [120] callexecute printf_ulong  -- call_stack_near 
  jsr printf_lib.printf_ulong
  // sideeffect stackpullpadding($c) -- _stackpullpadding_$c 
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  // [122] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [123] stackpush(const char *) = main::s4 -- _stackpushptr_=pbuc1 
  lda #>s4
  pha
  lda #<s4
  pha
  // [124] callexecute printf_str  -- call_stack_near 
  jsr printf_lib.printf_str
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [126] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [127] stackpush(unsigned long) = 1<<$20-1 -- _stackpushdword_=vduc1 
  lda #>(1<<$20)-1>>$10
  pha
  lda #<(1<<$20)-1>>$10
  pha
  lda #>(1<<$20)-1
  pha
  lda #<(1<<$20)-1
  pha
  // [128] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [129] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [130] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [131] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [132] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [133] stackpush(char) = DECIMAL -- _stackpushbyte_=vbuc1 
  lda #DECIMAL
  pha
  // [134] callexecute printf_ulong  -- call_stack_near 
  jsr printf_lib.printf_ulong
  // sideeffect stackpullpadding($c) -- _stackpullpadding_$c 
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  // [136] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [137] stackpush(const char *) = main::s2 -- _stackpushptr_=pbuc1 
  lda #>s2
  pha
  lda #<s2
  pha
  // [138] callexecute printf_str  -- call_stack_near 
  jsr printf_lib.printf_str
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [140] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [141] stackpush(const char *) = main::s12 -- _stackpushptr_=pbuc1 
  lda #>s12
  pha
  lda #<s12
  pha
  // [142] callexecute printf_str  -- call_stack_near 
  jsr printf_lib.printf_str
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [144] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [145] stackpush(long) = (long)-1<<$1f -- _stackpushsdword_=vdsc1 
  lda #>-(1<<$1f)>>$10
  pha
  lda #<-(1<<$1f)>>$10
  pha
  lda #>-(1<<$1f)
  pha
  lda #<-(1<<$1f)
  pha
  // [146] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [147] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [148] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [149] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [150] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [151] stackpush(char) = DECIMAL -- _stackpushbyte_=vbuc1 
  lda #DECIMAL
  pha
  // [152] callexecute printf_slong  -- call_stack_near 
  jsr printf_lib.printf_slong
  // sideeffect stackpullpadding($c) -- _stackpullpadding_$c 
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  // [154] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [155] stackpush(const char *) = main::s4 -- _stackpushptr_=pbuc1 
  lda #>s4
  pha
  lda #<s4
  pha
  // [156] callexecute printf_str  -- call_stack_near 
  jsr printf_lib.printf_str
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [158] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [159] stackpush(long) = (long)1<<$1f-1 -- _stackpushsdword_=vdsc1 
  lda #>(1<<$1f)-1>>$10
  pha
  lda #<(1<<$1f)-1>>$10
  pha
  lda #>(1<<$1f)-1
  pha
  lda #<(1<<$1f)-1
  pha
  // [160] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [161] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [162] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [163] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [164] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [165] stackpush(char) = DECIMAL -- _stackpushbyte_=vbuc1 
  lda #DECIMAL
  pha
  // [166] callexecute printf_slong  -- call_stack_near 
  jsr printf_lib.printf_slong
  // sideeffect stackpullpadding($c) -- _stackpullpadding_$c 
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  // [168] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [169] stackpush(const char *) = main::s2 -- _stackpushptr_=pbuc1 
  lda #>s2
  pha
  lda #<s2
  pha
  // [170] callexecute printf_str  -- call_stack_near 
  jsr printf_lib.printf_str
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [172] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [173] stackpush(const char *) = main::s15 -- _stackpushptr_=pbuc1 
  lda #>s15
  pha
  lda #<s15
  pha
  // [174] callexecute printf_str  -- call_stack_near 
  jsr printf_lib.printf_str
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [176] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [177] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [178] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [179] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [180] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [181] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [182] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [183] stackpush(char) = DECIMAL -- _stackpushbyte_=vbuc1 
  lda #DECIMAL
  pha
  // [184] callexecute printf_uchar  -- call_stack_near 
  jsr printf_lib.printf_uchar
  // sideeffect stackpullpadding(9) -- _stackpullpadding_9 
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  // [186] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [187] stackpush(const char *) = main::s4 -- _stackpushptr_=pbuc1 
  lda #>s4
  pha
  lda #<s4
  pha
  // [188] callexecute printf_str  -- call_stack_near 
  jsr printf_lib.printf_str
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [190] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [191] stackpush(char) = 1<<8-1 -- _stackpushbyte_=vbuc1 
  lda #(1<<8)-1
  pha
  // [192] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [193] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [194] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [195] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [196] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [197] stackpush(char) = DECIMAL -- _stackpushbyte_=vbuc1 
  lda #DECIMAL
  pha
  // [198] callexecute printf_uchar  -- call_stack_near 
  jsr printf_lib.printf_uchar
  // sideeffect stackpullpadding(9) -- _stackpullpadding_9 
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  // [200] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [201] stackpush(const char *) = main::s2 -- _stackpushptr_=pbuc1 
  lda #>s2
  pha
  lda #<s2
  pha
  // [202] callexecute printf_str  -- call_stack_near 
  jsr printf_lib.printf_str
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [204] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [205] stackpush(const char *) = main::s18 -- _stackpushptr_=pbuc1 
  lda #>s18
  pha
  lda #<s18
  pha
  // [206] callexecute printf_str  -- call_stack_near 
  jsr printf_lib.printf_str
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [208] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [209] stackpush(signed char) = (signed char)-1<<7 -- _stackpushsbyte_=vbsc1 
  lda #-(1<<7)
  pha
  // [210] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [211] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [212] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [213] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [214] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [215] stackpush(char) = DECIMAL -- _stackpushbyte_=vbuc1 
  lda #DECIMAL
  pha
  // [216] callexecute printf_schar  -- call_stack_near 
  jsr printf_lib.printf_schar
  // sideeffect stackpullpadding(9) -- _stackpullpadding_9 
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  // [218] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [219] stackpush(const char *) = main::s4 -- _stackpushptr_=pbuc1 
  lda #>s4
  pha
  lda #<s4
  pha
  // [220] callexecute printf_str  -- call_stack_near 
  jsr printf_lib.printf_str
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [222] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [223] stackpush(signed char) = (signed char)1<<7-1 -- _stackpushsbyte_=vbsc1 
  lda #(1<<7)-1
  pha
  // [224] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [225] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [226] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [227] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [228] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [229] stackpush(char) = DECIMAL -- _stackpushbyte_=vbuc1 
  lda #DECIMAL
  pha
  // [230] callexecute printf_schar  -- call_stack_near 
  jsr printf_lib.printf_schar
  // sideeffect stackpullpadding(9) -- _stackpullpadding_9 
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  // [232] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [233] stackpush(const char *) = main::s2 -- _stackpushptr_=pbuc1 
  lda #>s2
  pha
  lda #<s2
  pha
  // [234] callexecute printf_str  -- call_stack_near 
  jsr printf_lib.printf_str
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [236] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [237] stackpush(const char *) = main::s21 -- _stackpushptr_=pbuc1 
  lda #>s21
  pha
  lda #<s21
  pha
  // [238] callexecute printf_str  -- call_stack_near 
  jsr printf_lib.printf_str
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [240] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [241] stackpush(unsigned int) = 0 -- _stackpushword_=vwuc1 
  lda #>0
  pha
  pha
  // [242] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [243] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [244] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [245] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [246] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [247] stackpush(char) = HEXADECIMAL -- _stackpushbyte_=vbuc1 
  lda #HEXADECIMAL
  pha
  // [248] callexecute printf_uint  -- call_stack_near 
  jsr printf_lib.printf_uint
  // sideeffect stackpullpadding($a) -- _stackpullpadding_$a 
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  // [250] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [251] stackpush(const char *) = main::s4 -- _stackpushptr_=pbuc1 
  lda #>s4
  pha
  lda #<s4
  pha
  // [252] callexecute printf_str  -- call_stack_near 
  jsr printf_lib.printf_str
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [254] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [255] stackpush(unsigned int) = (unsigned int)(char *) 65535 -- _stackpushword_=vwuc1 
  lda #>$ffff
  pha
  lda #<$ffff
  pha
  // [256] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [257] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [258] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [259] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [260] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [261] stackpush(char) = HEXADECIMAL -- _stackpushbyte_=vbuc1 
  lda #HEXADECIMAL
  pha
  // [262] callexecute printf_uint  -- call_stack_near 
  jsr printf_lib.printf_uint
  // sideeffect stackpullpadding($a) -- _stackpullpadding_$a 
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  // [264] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [265] stackpush(const char *) = main::s2 -- _stackpushptr_=pbuc1 
  lda #>s2
  pha
  lda #<s2
  pha
  // [266] callexecute printf_str  -- call_stack_near 
  jsr printf_lib.printf_str
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [268] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [269] stackpush(const char *) = main::s24 -- _stackpushptr_=pbuc1 
  lda #>s24
  pha
  lda #<s24
  pha
  // [270] callexecute printf_str  -- call_stack_near 
  jsr printf_lib.printf_str
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [272] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [273] stackpush(char) = char_test -- _stackpushbyte_=vbuc1 
  lda #char_test
  pha
  // [274] stackpush(char) = 3 -- _stackpushbyte_=vbuc1 
  lda #3
  pha
  // [275] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [276] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [277] stackpush(char) = 1 -- _stackpushbyte_=vbuc1 
  lda #1
  pha
  // [278] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [279] stackpush(char) = HEXADECIMAL -- _stackpushbyte_=vbuc1 
  lda #HEXADECIMAL
  pha
  // [280] callexecute printf_uchar  -- call_stack_near 
  jsr printf_lib.printf_uchar
  // sideeffect stackpullpadding(9) -- _stackpullpadding_9 
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  pla
  // [282] stackpush(void (*)(char)) = &cputc -- _stackpushptr_=pprc1 
  lda #>printf_lib.cputc
  pha
  lda #<printf_lib.cputc
  pha
  // [283] stackpush(const char *) = main::s2 -- _stackpushptr_=pbuc1 
  lda #>s2
  pha
  lda #<s2
  pha
  // [284] callexecute printf_str  -- call_stack_near 
  jsr printf_lib.printf_str
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // main::@return
  // [286] return 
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
  // [25] phi from __start::@1 to __printf_lib_start [phi:__start::@1->__printf_lib_start]
  jsr printf_lib.__printf_lib_start
  // [4] phi from __start::@1 to __start::@2 [phi:__start::@1->__start::@2]
  // __start::@2
  // [5] call main
  // [27] phi from __start::@2 to main [phi:__start::@2->main]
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

  .label line_cols = $a
  .label line_text = $c
    // [291] phi from clrscr to clrscr::@1 [phi:clrscr->clrscr::@1]
  // [291] phi clrscr::line_cols#5 = COLORRAM [phi:clrscr->clrscr::@1#0] -- pbuz1=pbuc1 
  lda #<COLORRAM
  sta.z line_cols
  lda #>COLORRAM
  sta.z line_cols+1
  // [291] phi clrscr::line_text#5 = DEFAULT_SCREEN [phi:clrscr->clrscr::@1#1] -- pbuz1=pbuc1 
  lda #<DEFAULT_SCREEN
  sta.z line_text
  lda #>DEFAULT_SCREEN
  sta.z line_text+1
  // [291] phi clrscr::l#2 = 0 [phi:clrscr->clrscr::@1#2] -- vbuxx=vbuc1 
  ldx #0
  // clrscr::@1
__b1:
  // [292] if(clrscr::l#2<$19) goto clrscr::@3 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19
  bcc __b2
  // clrscr::@2
  // [293] conio_cursor_x = 0 -- vbum1=vbuc1 
  lda #0
  sta conio_cursor_x
  // [294] conio_cursor_y = 0 -- vbum1=vbuc1 
  sta conio_cursor_y
  // [295] conio_line_text = DEFAULT_SCREEN -- pbuz1=pbuc1 
  lda #<DEFAULT_SCREEN
  sta.z conio_line_text
  lda #>DEFAULT_SCREEN
  sta.z conio_line_text+1
  // [296] conio_line_color = COLORRAM -- pbuz1=pbuc1 
  lda #<COLORRAM
  sta.z conio_line_color
  lda #>COLORRAM
  sta.z conio_line_color+1
  // clrscr::@return
  // [297] return 
  rts
  // [298] phi from clrscr::@1 to clrscr::@3 [phi:clrscr::@1->clrscr::@3]
__b2:
  // [298] phi clrscr::c#2 = 0 [phi:clrscr::@1->clrscr::@3#0] -- vbuyy=vbuc1 
  ldy #0
  // clrscr::@3
__b3:
  // [299] if(clrscr::c#2<$28) goto clrscr::@4 -- vbuyy_lt_vbuc1_then_la1 
  cpy #$28
  bcc __b4
  // clrscr::@5
  // [300] clrscr::line_text#1 = clrscr::line_text#5 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z line_text
  sta.z line_text
  bcc !+
  inc.z line_text+1
!:
  // [301] clrscr::line_cols#1 = clrscr::line_cols#5 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z line_cols
  sta.z line_cols
  bcc !+
  inc.z line_cols+1
!:
  // [302] clrscr::l#1 = ++ clrscr::l#2 -- vbuxx=_inc_vbuxx 
  inx
  // [291] phi from clrscr::@5 to clrscr::@1 [phi:clrscr::@5->clrscr::@1]
  // [291] phi clrscr::line_cols#5 = clrscr::line_cols#1 [phi:clrscr::@5->clrscr::@1#0] -- register_copy 
  // [291] phi clrscr::line_text#5 = clrscr::line_text#1 [phi:clrscr::@5->clrscr::@1#1] -- register_copy 
  // [291] phi clrscr::l#2 = clrscr::l#1 [phi:clrscr::@5->clrscr::@1#2] -- register_copy 
  jmp __b1
  // clrscr::@4
__b4:
  // [303] clrscr::line_text#5[clrscr::c#2] = ' ' -- pbuz1_derefidx_vbuyy=vbuc1 
  lda #' '
  sta (line_text),y
  // [304] clrscr::line_cols#5[clrscr::c#2] = conio_textcolor -- pbuz1_derefidx_vbuyy=vbum2 
  lda conio_textcolor
  sta (line_cols),y
  // [305] clrscr::c#1 = ++ clrscr::c#2 -- vbuyy=_inc_vbuyy 
  iny
  // [298] phi from clrscr::@4 to clrscr::@3 [phi:clrscr::@4->clrscr::@3]
  // [298] phi clrscr::c#2 = clrscr::c#1 [phi:clrscr::@4->clrscr::@3#0] -- register_copy 
  jmp __b3
}

    // code segment
.segment Code
  // gotoxy
// Set the cursor to the specified position
// void printf_lib.gotoxy(__register(Y) char x, __register(A) char y)
gotoxy: {

    // constants
  .const OFFSET_STACK_X = 1
  .const OFFSET_STACK_Y = 0

    // variables

  .label gotoxy__5 = 6
  .label gotoxy__6 = 8
    // [271] gotoxy::x#0 = stackidx(char,gotoxy::OFFSET_STACK_X) -- vbuyy=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_X,x
  tay
  // [272] gotoxy::y#0 = stackidx(char,gotoxy::OFFSET_STACK_Y) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_Y,x
  // [273] if(gotoxy::y#0<$19+1) goto gotoxy::@3 -- vbuaa_lt_vbuc1_then_la1 
  cmp #$19+1
  bcc __b1
  // [275] phi from gotoxy to gotoxy::@1 [phi:gotoxy->gotoxy::@1]
  // [275] phi gotoxy::y#2 = 0 [phi:gotoxy->gotoxy::@1#0] -- vbuaa=vbuc1 
  lda #0
  // [274] phi from gotoxy to gotoxy::@3 [phi:gotoxy->gotoxy::@3]
  // gotoxy::@3
  // [275] phi from gotoxy::@3 to gotoxy::@1 [phi:gotoxy::@3->gotoxy::@1]
  // [275] phi gotoxy::y#2 = gotoxy::y#0 [phi:gotoxy::@3->gotoxy::@1#0] -- register_copy 
  // gotoxy::@1
__b1:
  // [276] if(gotoxy::x#0<$28) goto gotoxy::@4 -- vbuyy_lt_vbuc1_then_la1 
  cpy #$28
  bcc __b2
  // [278] phi from gotoxy::@1 to gotoxy::@2 [phi:gotoxy::@1->gotoxy::@2]
  // [278] phi gotoxy::x#3 = 0 [phi:gotoxy::@1->gotoxy::@2#0] -- vbuyy=vbuc1 
  ldy #0
  // [277] phi from gotoxy::@1 to gotoxy::@4 [phi:gotoxy::@1->gotoxy::@4]
  // gotoxy::@4
  // [278] phi from gotoxy::@4 to gotoxy::@2 [phi:gotoxy::@4->gotoxy::@2]
  // [278] phi gotoxy::x#3 = gotoxy::x#0 [phi:gotoxy::@4->gotoxy::@2#0] -- register_copy 
  // gotoxy::@2
__b2:
  // [279] conio_cursor_x = gotoxy::x#3 -- vbum1=vbuyy 
  sty conio_cursor_x
  // [280] conio_cursor_y = gotoxy::y#2 -- vbum1=vbuaa 
  sta conio_cursor_y
  // [281] gotoxy::$7 = (unsigned int)gotoxy::y#2 -- vwum1=_word_vbuaa 
  sta gotoxy__7
  lda #0
  sta gotoxy__7+1
  // [282] gotoxy::$8 = gotoxy::$7 << 2 -- vwum1=vwum2_rol_2 
  lda gotoxy__7
  asl
  sta gotoxy__8
  lda gotoxy__7+1
  rol
  sta gotoxy__8+1
  asl gotoxy__8
  rol gotoxy__8+1
  // [283] gotoxy::$9 = gotoxy::$8 + gotoxy::$7 -- vwum1=vwum2_plus_vwum1 
  clc
  lda gotoxy__9
  adc gotoxy__8
  sta gotoxy__9
  lda gotoxy__9+1
  adc gotoxy__8+1
  sta gotoxy__9+1
  // [284] gotoxy::line_offset#0 = gotoxy::$9 << 3 -- vwum1=vwum1_rol_3 
  asl line_offset
  rol line_offset+1
  asl line_offset
  rol line_offset+1
  asl line_offset
  rol line_offset+1
  // [285] gotoxy::$5 = DEFAULT_SCREEN + gotoxy::line_offset#0 -- pbuz1=pbuc1_plus_vwum2 
  lda line_offset
  clc
  adc #<DEFAULT_SCREEN
  sta.z gotoxy__5
  lda line_offset+1
  adc #>DEFAULT_SCREEN
  sta.z gotoxy__5+1
  // [286] conio_line_text = gotoxy::$5 -- pbuz1=pbuz2 
  lda.z gotoxy__5
  sta.z conio_line_text
  lda.z gotoxy__5+1
  sta.z conio_line_text+1
  // [287] gotoxy::$6 = COLORRAM + gotoxy::line_offset#0 -- pbuz1=pbuc1_plus_vwum2 
  lda line_offset
  clc
  adc #<COLORRAM
  sta.z gotoxy__6
  lda line_offset+1
  adc #>COLORRAM
  sta.z gotoxy__6+1
  // [288] conio_line_color = gotoxy::$6 -- pbuz1=pbuz2 
  lda.z gotoxy__6
  sta.z conio_line_color
  lda.z gotoxy__6+1
  sta.z conio_line_color+1
  // gotoxy::@return
  // [289] return 
  rts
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

    // [243] cputc::c#0 = stackidx(char,cputc::OFFSET_STACK_C) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_C,x
  // [244] if(cputc::c#0==' ') goto cputc::@1 -- vbuaa_eq_vbuc1_then_la1 
  cmp #'\n'
  beq __b1
  // cputc::@2
  // [245] conio_line_text[conio_cursor_x] = cputc::c#0 -- pbuz1_derefidx_vbum2=vbuaa 
  ldy conio_cursor_x
  sta (conio_line_text),y
  // [246] conio_line_color[conio_cursor_x] = conio_textcolor -- pbuz1_derefidx_vbum2=vbum3 
  lda conio_textcolor
  sta (conio_line_color),y
  // [247] conio_cursor_x = ++ conio_cursor_x -- vbum1=_inc_vbum1 
  inc conio_cursor_x
  // [248] if(conio_cursor_x!=$28) goto cputc::@return -- vbum1_neq_vbuc1_then_la1 
  lda #$28
  cmp conio_cursor_x
  bne __breturn
  // [249] phi from cputc::@2 to cputc::@3 [phi:cputc::@2->cputc::@3]
  // cputc::@3
  // [250] callexecute cputln  -- call_stack_near 
  jsr printf_lib.cputln
  // cputc::@return
__breturn:
  // [251] return 
  rts
  // [252] phi from cputc to cputc::@1 [phi:cputc->cputc::@1]
  // cputc::@1
__b1:
  // [253] callexecute cputln  -- call_stack_near 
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

    // [237] conio_line_text = conio_line_text + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z conio_line_text
  sta.z conio_line_text
  bcc !+
  inc.z conio_line_text+1
!:
  // [238] conio_line_color = conio_line_color + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z conio_line_color
  sta.z conio_line_color
  bcc !+
  inc.z conio_line_color+1
!:
  // [239] conio_cursor_x = 0 -- vbum1=vbuc1 
  lda #0
  sta conio_cursor_x
  // [240] conio_cursor_y = ++ conio_cursor_y -- vbum1=_inc_vbum1 
  inc conio_cursor_y
  // [241] call cscroll
  jsr cscroll
  // cputln::@return
  // [242] return 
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
  .label source = 6
  .label src = 6
  .label src_end = 8
    // [504] memcpy::src_end#0 = (char *)memcpy::source#2 + (unsigned int)$19*$28-$28 -- pbuz1=pbuz2_plus_vwuc1 
  lda.z source
  clc
  adc #<$19*$28-$28
  sta.z src_end
  lda.z source+1
  adc #>$19*$28-$28
  sta.z src_end+1
  // [505] memcpy::src#4 = (char *)memcpy::source#2
  // [506] memcpy::dst#4 = (char *)memcpy::destination#2
  // [507] phi from memcpy memcpy::@2 to memcpy::@1 [phi:memcpy/memcpy::@2->memcpy::@1]
  // [507] phi memcpy::dst#2 = memcpy::dst#4 [phi:memcpy/memcpy::@2->memcpy::@1#0] -- register_copy 
  // [507] phi memcpy::src#2 = memcpy::src#4 [phi:memcpy/memcpy::@2->memcpy::@1#1] -- register_copy 
  // memcpy::@1
__b1:
  // [508] if(memcpy::src#2!=memcpy::src_end#0) goto memcpy::@2 -- pbuz1_neq_pbuz2_then_la1 
  lda.z src+1
  cmp.z src_end+1
  bne __b2
  lda.z src
  cmp.z src_end
  bne __b2
  // memcpy::@return
  // [509] return 
  rts
  // memcpy::@2
__b2:
  // [510] *memcpy::dst#2 = *memcpy::src#2 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (src),y
  sta (dst),y
  // [511] memcpy::dst#1 = ++ memcpy::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [512] memcpy::src#1 = ++ memcpy::src#2 -- pbuz1=_inc_pbuz1 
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
  .label end = 8
  .label str = $a
    // memset::@1
  // [514] memset::end#0 = (char *)memset::str#3 + $28 -- pbuz1=pbuz2_plus_vbuc1 
  lda #$28
  clc
  adc.z str
  sta.z end
  lda #0
  adc.z str+1
  sta.z end+1
  // [515] memset::dst#4 = (char *)memset::str#3
  // [516] phi from memset::@1 memset::@3 to memset::@2 [phi:memset::@1/memset::@3->memset::@2]
  // [516] phi memset::dst#2 = memset::dst#4 [phi:memset::@1/memset::@3->memset::@2#0] -- register_copy 
  // memset::@2
__b2:
  // [517] if(memset::dst#2!=memset::end#0) goto memset::@3 -- pbuz1_neq_pbuz2_then_la1 
  lda.z dst+1
  cmp.z end+1
  bne __b3
  lda.z dst
  cmp.z end
  bne __b3
  // memset::@return
  // [518] return 
  rts
  // memset::@3
__b3:
  // [519] *memset::dst#2 = memset::c#4 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (dst),y
  // [520] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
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
// __mem() unsigned int strlen(__zp($c) char *str)
strlen: {

    // constants

    // variables

  .label str = $c
    // [466] phi from strlen to strlen::@1 [phi:strlen->strlen::@1]
  // [466] phi strlen::len#2 = 0 [phi:strlen->strlen::@1#0] -- vwum1=vwuc1 
  lda #<0
  sta len
  sta len+1
  // [466] phi strlen::str#2 = (char *)&printf_number_buffer::buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:strlen->strlen::@1#1] -- pbuz1=pbuc1 
  lda #<printf_number_buffer.buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z str
  lda #>printf_number_buffer.buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z str+1
  // strlen::@1
__b1:
  // [467] if(0!=*strlen::str#2) goto strlen::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (str),y
  cmp #0
  bne __b2
  // strlen::@return
  // [468] return 
  rts
  // strlen::@2
__b2:
  // [469] strlen::len#1 = ++ strlen::len#2 -- vwum1=_inc_vwum1 
  inc len
  bne !+
  inc len+1
!:
  // [470] strlen::str#0 = ++ strlen::str#2 -- pbuz1=_inc_pbuz1 
  inc.z str
  bne !+
  inc.z str+1
!:
  // [466] phi from strlen::@2 to strlen::@1 [phi:strlen::@2->strlen::@1]
  // [466] phi strlen::len#2 = strlen::len#1 [phi:strlen::@2->strlen::@1#0] -- register_copy 
  // [466] phi strlen::str#2 = strlen::str#0 [phi:strlen::@2->strlen::@1#1] -- register_copy 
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

    // [521] if(toupper::ch#0<'a') goto toupper::@return -- vbuaa_lt_vbuc1_then_la1 
  cmp #'a'
  bcc __breturn
  // toupper::@2
  // [522] if(toupper::ch#0<='z') goto toupper::@1 -- vbuaa_le_vbuc1_then_la1 
  cmp #'z'
  bcc __b1
  beq __b1
  // [524] phi from toupper toupper::@1 toupper::@2 to toupper::@return [phi:toupper/toupper::@1/toupper::@2->toupper::@return]
  // [524] phi toupper::return#2 = toupper::ch#0 [phi:toupper/toupper::@1/toupper::@2->toupper::@return#0] -- register_copy 
  rts
  // toupper::@1
__b1:
  // [523] toupper::return#0 = toupper::ch#0 + 'A'-'a' -- vbuaa=vbuaa_plus_vbuc1 
  clc
  adc #'A'-'a'
  // toupper::@return
__breturn:
  // [525] return 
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

  .label src = $c
    // [480] phi from strupr to strupr::@1 [phi:strupr->strupr::@1]
  // [480] phi strupr::src#2 = strupr::str#0 [phi:strupr->strupr::@1#0] -- pbuz1=pbuc1 
  lda #<str
  sta.z src
  lda #>str
  sta.z src+1
  // strupr::@1
__b1:
  // [481] if(0!=*strupr::src#2) goto strupr::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (src),y
  cmp #0
  bne __b2
  // strupr::@return
  // [482] return 
  rts
  // strupr::@2
__b2:
  // [483] toupper::ch#0 = *strupr::src#2 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (src),y
  // [484] call toupper
  jsr toupper
  // [485] toupper::return#3 = toupper::return#2
  // strupr::@3
  // [486] strupr::$0 = toupper::return#3
  // [487] *strupr::src#2 = strupr::$0 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (src),y
  // [488] strupr::src#1 = ++ strupr::src#2 -- pbuz1=_inc_pbuz1 
  inc.z src
  bne !+
  inc.z src+1
!:
  // [480] phi from strupr::@3 to strupr::@1 [phi:strupr::@3->strupr::@1]
  // [480] phi strupr::src#2 = strupr::src#1 [phi:strupr::@3->strupr::@1#0] -- register_copy 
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

    // [440] if(conio_cursor_y!=$19) goto cscroll::@return -- vbum1_neq_vbuc1_then_la1 
  lda #$19
  cmp conio_cursor_y
  bne __breturn
  // cscroll::@1
  // [441] if(0!=conio_scroll_enable) goto cscroll::@3 -- 0_neq_vbum1_then_la1 
  lda conio_scroll_enable
  bne __b3
  // cscroll::@2
  // [442] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [443] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  pha
  // [444] callexecute gotoxy  -- call_stack_near 
  jsr printf_lib.gotoxy
  // sideeffect stackpullpadding(2) -- _stackpullpadding_2 
  pla
  pla
  // cscroll::@return
__breturn:
  // [446] return 
  rts
  // [447] phi from cscroll::@1 to cscroll::@3 [phi:cscroll::@1->cscroll::@3]
  // cscroll::@3
__b3:
  // [448] call memcpy
  // [503] phi from cscroll::@3 to memcpy [phi:cscroll::@3->memcpy]
  // [503] phi memcpy::destination#2 = (void *)DEFAULT_SCREEN [phi:cscroll::@3->memcpy#0] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN
  sta.z memcpy.destination
  lda #>DEFAULT_SCREEN
  sta.z memcpy.destination+1
  // [503] phi memcpy::source#2 = (void *)DEFAULT_SCREEN+$28 [phi:cscroll::@3->memcpy#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN+$28
  sta.z memcpy.source
  lda #>DEFAULT_SCREEN+$28
  sta.z memcpy.source+1
  jsr memcpy
  // [449] phi from cscroll::@3 to cscroll::@4 [phi:cscroll::@3->cscroll::@4]
  // cscroll::@4
  // [450] call memcpy
  // [503] phi from cscroll::@4 to memcpy [phi:cscroll::@4->memcpy]
  // [503] phi memcpy::destination#2 = (void *)COLORRAM [phi:cscroll::@4->memcpy#0] -- pvoz1=pvoc1 
  lda #<COLORRAM
  sta.z memcpy.destination
  lda #>COLORRAM
  sta.z memcpy.destination+1
  // [503] phi memcpy::source#2 = (void *)COLORRAM+$28 [phi:cscroll::@4->memcpy#1] -- pvoz1=pvoc1 
  lda #<COLORRAM+$28
  sta.z memcpy.source
  lda #>COLORRAM+$28
  sta.z memcpy.source+1
  jsr memcpy
  // [451] phi from cscroll::@4 to cscroll::@5 [phi:cscroll::@4->cscroll::@5]
  // cscroll::@5
  // [452] call memset
  // [513] phi from cscroll::@5 to memset [phi:cscroll::@5->memset]
  // [513] phi memset::c#4 = ' ' [phi:cscroll::@5->memset#0] -- vbuxx=vbuc1 
  ldx #' '
  // [513] phi memset::str#3 = (void *)DEFAULT_SCREEN+(unsigned int)$19*$28-$28 [phi:cscroll::@5->memset#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN+$19*$28-$28
  sta.z memset.str
  lda #>DEFAULT_SCREEN+$19*$28-$28
  sta.z memset.str+1
  jsr memset
  // cscroll::@6
  // [453] memset::c#1 = conio_textcolor -- vbuxx=vbum1 
  ldx conio_textcolor
  // [454] call memset
  // [513] phi from cscroll::@6 to memset [phi:cscroll::@6->memset]
  // [513] phi memset::c#4 = memset::c#1 [phi:cscroll::@6->memset#0] -- register_copy 
  // [513] phi memset::str#3 = (void *)COLORRAM+(unsigned int)$19*$28-$28 [phi:cscroll::@6->memset#1] -- pvoz1=pvoc1 
  lda #<COLORRAM+$19*$28-$28
  sta.z memset.str
  lda #>COLORRAM+$19*$28-$28
  sta.z memset.str+1
  jsr memset
  // cscroll::@7
  // [455] conio_line_text = conio_line_text - $28 -- pbuz1=pbuz1_minus_vbuc1 
  sec
  lda.z conio_line_text
  sbc #$28
  sta.z conio_line_text
  lda.z conio_line_text+1
  sbc #0
  sta.z conio_line_text+1
  // [456] conio_line_color = conio_line_color - $28 -- pbuz1=pbuz1_minus_vbuc1 
  sec
  lda.z conio_line_color
  sbc #$28
  sta.z conio_line_color
  lda.z conio_line_color+1
  sbc #0
  sta.z conio_line_color+1
  // [457] conio_cursor_y = -- conio_cursor_y -- vbum1=_dec_vbum1 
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

    // [168] conio_c64_init::line#0 = *conio_c64_init::BASIC_CURSOR_LINE -- vbuxx=_deref_pbuc1 
  ldx.z BASIC_CURSOR_LINE
  // [169] if(conio_c64_init::line#0<$19) goto conio_c64_init::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19
  bcc __b1
  // [171] phi from conio_c64_init to conio_c64_init::@1 [phi:conio_c64_init->conio_c64_init::@1]
  // [171] phi conio_c64_init::line#2 = $19-1 [phi:conio_c64_init->conio_c64_init::@1#0] -- vbuxx=vbuc1 
  ldx #$19-1
  // [170] phi from conio_c64_init to conio_c64_init::@2 [phi:conio_c64_init->conio_c64_init::@2]
  // conio_c64_init::@2
  // [171] phi from conio_c64_init::@2 to conio_c64_init::@1 [phi:conio_c64_init::@2->conio_c64_init::@1]
  // [171] phi conio_c64_init::line#2 = conio_c64_init::line#0 [phi:conio_c64_init::@2->conio_c64_init::@1#0] -- register_copy 
  // conio_c64_init::@1
__b1:
  // [172] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [173] stackpush(char) = conio_c64_init::line#2 -- _stackpushbyte_=vbuxx 
  txa
  pha
  // [174] callexecute gotoxy  -- call_stack_near 
  jsr printf_lib.gotoxy
  // sideeffect stackpullpadding(2) -- _stackpullpadding_2 
  pla
  pla
  // conio_c64_init::@return
  // [176] return 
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
// void utoa(__mem() unsigned int value, __zp($c) char *buffer, __register(X) char radix)
utoa: {

    // constants

    // variables

  .label buffer = $c
  .label digit_values = $a
    // [379] if(utoa::radix#2==DECIMAL) goto utoa::@1 -- vbuxx_eq_vbuc1_then_la1 
  cpx #DECIMAL
  beq __b2
  // utoa::@2
  // [380] if(utoa::radix#2==HEXADECIMAL) goto utoa::@1 -- vbuxx_eq_vbuc1_then_la1 
  cpx #HEXADECIMAL
  beq __b3
  // utoa::@3
  // [381] if(utoa::radix#2==OCTAL) goto utoa::@1 -- vbuxx_eq_vbuc1_then_la1 
  cpx #OCTAL
  beq __b4
  // utoa::@4
  // [382] if(utoa::radix#2==BINARY) goto utoa::@1 -- vbuxx_eq_vbuc1_then_la1 
  cpx #BINARY
  beq __b5
  // utoa::@5
  // [383] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS) = 'e' -- _deref_pbuc1=vbuc2 
  // Unknown radix
  lda #'e'
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  // [384] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+1) = 'r' -- _deref_pbuc1=vbuc2 
  lda #'r'
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+1
  // [385] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+2) = 'r' -- _deref_pbuc1=vbuc2 
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+2
  // [386] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+3) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+3
  // utoa::@return
  // [387] return 
  rts
  // [388] phi from utoa to utoa::@1 [phi:utoa->utoa::@1]
__b2:
  // [388] phi utoa::digit_values#8 = RADIX_DECIMAL_VALUES [phi:utoa->utoa::@1#0] -- pwuz1=pwuc1 
  lda #<RADIX_DECIMAL_VALUES
  sta.z digit_values
  lda #>RADIX_DECIMAL_VALUES
  sta.z digit_values+1
  // [388] phi utoa::max_digits#7 = 5 [phi:utoa->utoa::@1#1] -- vbum1=vbuc1 
  lda #5
  sta max_digits
  jmp __b1
  // [388] phi from utoa::@2 to utoa::@1 [phi:utoa::@2->utoa::@1]
__b3:
  // [388] phi utoa::digit_values#8 = RADIX_HEXADECIMAL_VALUES [phi:utoa::@2->utoa::@1#0] -- pwuz1=pwuc1 
  lda #<RADIX_HEXADECIMAL_VALUES
  sta.z digit_values
  lda #>RADIX_HEXADECIMAL_VALUES
  sta.z digit_values+1
  // [388] phi utoa::max_digits#7 = 4 [phi:utoa::@2->utoa::@1#1] -- vbum1=vbuc1 
  lda #4
  sta max_digits
  jmp __b1
  // [388] phi from utoa::@3 to utoa::@1 [phi:utoa::@3->utoa::@1]
__b4:
  // [388] phi utoa::digit_values#8 = RADIX_OCTAL_VALUES [phi:utoa::@3->utoa::@1#0] -- pwuz1=pwuc1 
  lda #<RADIX_OCTAL_VALUES
  sta.z digit_values
  lda #>RADIX_OCTAL_VALUES
  sta.z digit_values+1
  // [388] phi utoa::max_digits#7 = 6 [phi:utoa::@3->utoa::@1#1] -- vbum1=vbuc1 
  lda #6
  sta max_digits
  jmp __b1
  // [388] phi from utoa::@4 to utoa::@1 [phi:utoa::@4->utoa::@1]
__b5:
  // [388] phi utoa::digit_values#8 = RADIX_BINARY_VALUES [phi:utoa::@4->utoa::@1#0] -- pwuz1=pwuc1 
  lda #<RADIX_BINARY_VALUES
  sta.z digit_values
  lda #>RADIX_BINARY_VALUES
  sta.z digit_values+1
  // [388] phi utoa::max_digits#7 = $10 [phi:utoa::@4->utoa::@1#1] -- vbum1=vbuc1 
  lda #$10
  sta max_digits
  // utoa::@1
__b1:
  // [389] phi from utoa::@1 to utoa::@6 [phi:utoa::@1->utoa::@6]
  // [389] phi utoa::buffer#10 = (char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:utoa::@1->utoa::@6#0] -- pbuz1=pbuc1 
  lda #<printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer
  lda #>printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer+1
  // [389] phi utoa::started#2 = 0 [phi:utoa::@1->utoa::@6#1] -- vbuxx=vbuc1 
  ldx #0
  // [389] phi utoa::value#3 = utoa::value#10 [phi:utoa::@1->utoa::@6#2] -- register_copy 
  // [389] phi utoa::digit#2 = 0 [phi:utoa::@1->utoa::@6#3] -- vbum1=vbuc1 
  txa
  sta digit
  // utoa::@6
__b6:
  // [390] utoa::$4 = utoa::max_digits#7 - 1 -- vbuaa=vbum1_minus_1 
  lda max_digits
  sec
  sbc #1
  // [391] if(utoa::digit#2<utoa::$4) goto utoa::@7 -- vbum1_lt_vbuaa_then_la1 
  cmp digit
  beq !+
  bcs __b7
!:
  // utoa::@8
  // [392] utoa::$11 = (char)utoa::value#3 -- vbuxx=_byte_vwum1 
  ldx value
  // [393] *utoa::buffer#10 = DIGITS[utoa::$11] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  ldy #0
  sta (buffer),y
  // [394] utoa::buffer#3 = ++ utoa::buffer#10 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [395] *utoa::buffer#3 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (buffer),y
  rts
  // utoa::@7
__b7:
  // [396] utoa::$10 = utoa::digit#2 << 1 -- vbuaa=vbum1_rol_1 
  lda digit
  asl
  // [397] utoa::digit_value#0 = utoa::digit_values#8[utoa::$10] -- vwum1=pwuz2_derefidx_vbuaa 
  tay
  lda (digit_values),y
  sta digit_value
  iny
  lda (digit_values),y
  sta digit_value+1
  // [398] if(0!=utoa::started#2) goto utoa::@10 -- 0_neq_vbuxx_then_la1 
  cpx #0
  bne __b10
  // utoa::@12
  // [399] if(utoa::value#3>=utoa::digit_value#0) goto utoa::@10 -- vwum1_ge_vwum2_then_la1 
  cmp value+1
  bne !+
  lda digit_value
  cmp value
  beq __b10
!:
  bcc __b10
  // [400] phi from utoa::@12 to utoa::@9 [phi:utoa::@12->utoa::@9]
  // [400] phi utoa::buffer#15 = utoa::buffer#10 [phi:utoa::@12->utoa::@9#0] -- register_copy 
  // [400] phi utoa::started#4 = utoa::started#2 [phi:utoa::@12->utoa::@9#1] -- register_copy 
  // [400] phi utoa::value#7 = utoa::value#3 [phi:utoa::@12->utoa::@9#2] -- register_copy 
  // utoa::@9
__b9:
  // [401] utoa::digit#1 = ++ utoa::digit#2 -- vbum1=_inc_vbum1 
  inc digit
  // [389] phi from utoa::@9 to utoa::@6 [phi:utoa::@9->utoa::@6]
  // [389] phi utoa::buffer#10 = utoa::buffer#15 [phi:utoa::@9->utoa::@6#0] -- register_copy 
  // [389] phi utoa::started#2 = utoa::started#4 [phi:utoa::@9->utoa::@6#1] -- register_copy 
  // [389] phi utoa::value#3 = utoa::value#7 [phi:utoa::@9->utoa::@6#2] -- register_copy 
  // [389] phi utoa::digit#2 = utoa::digit#1 [phi:utoa::@9->utoa::@6#3] -- register_copy 
  jmp __b6
  // utoa::@10
__b10:
  // [402] utoa_append::buffer#0 = utoa::buffer#10
  // [403] utoa_append::value#0 = utoa::value#3
  // [404] utoa_append::sub#0 = utoa::digit_value#0
  // [405] call utoa_append
  // [489] phi from utoa::@10 to utoa_append [phi:utoa::@10->utoa_append]
  jsr utoa_append
  // [406] utoa_append::return#0 = utoa_append::value#2
  // utoa::@11
  // [407] utoa::value#0 = utoa_append::return#0
  // [408] utoa::buffer#4 = ++ utoa::buffer#10 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [400] phi from utoa::@11 to utoa::@9 [phi:utoa::@11->utoa::@9]
  // [400] phi utoa::buffer#15 = utoa::buffer#4 [phi:utoa::@11->utoa::@9#0] -- register_copy 
  // [400] phi utoa::started#4 = 1 [phi:utoa::@11->utoa::@9#1] -- vbuxx=vbuc1 
  ldx #1
  // [400] phi utoa::value#7 = utoa::value#0 [phi:utoa::@11->utoa::@9#2] -- register_copy 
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
// void ultoa(__mem() unsigned long value, __zp($c) char *buffer, __register(X) char radix)
ultoa: {

    // constants

    // variables

  .label buffer = $c
  .label digit_values = $a
    // [410] if(ultoa::radix#2==DECIMAL) goto ultoa::@1 -- vbuxx_eq_vbuc1_then_la1 
  cpx #DECIMAL
  beq __b2
  // ultoa::@2
  // [411] if(ultoa::radix#2==HEXADECIMAL) goto ultoa::@1 -- vbuxx_eq_vbuc1_then_la1 
  cpx #HEXADECIMAL
  beq __b3
  // ultoa::@3
  // [412] if(ultoa::radix#2==OCTAL) goto ultoa::@1 -- vbuxx_eq_vbuc1_then_la1 
  cpx #OCTAL
  beq __b4
  // ultoa::@4
  // [413] if(ultoa::radix#2==BINARY) goto ultoa::@1 -- vbuxx_eq_vbuc1_then_la1 
  cpx #BINARY
  beq __b5
  // ultoa::@5
  // [414] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS) = 'e' -- _deref_pbuc1=vbuc2 
  // Unknown radix
  lda #'e'
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  // [415] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+1) = 'r' -- _deref_pbuc1=vbuc2 
  lda #'r'
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+1
  // [416] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+2) = 'r' -- _deref_pbuc1=vbuc2 
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+2
  // [417] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+3) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+3
  // ultoa::@return
  // [418] return 
  rts
  // [419] phi from ultoa to ultoa::@1 [phi:ultoa->ultoa::@1]
__b2:
  // [419] phi ultoa::digit_values#8 = RADIX_DECIMAL_VALUES_LONG [phi:ultoa->ultoa::@1#0] -- pduz1=pduc1 
  lda #<RADIX_DECIMAL_VALUES_LONG
  sta.z digit_values
  lda #>RADIX_DECIMAL_VALUES_LONG
  sta.z digit_values+1
  // [419] phi ultoa::max_digits#7 = $a [phi:ultoa->ultoa::@1#1] -- vbum1=vbuc1 
  lda #$a
  sta max_digits
  jmp __b1
  // [419] phi from ultoa::@2 to ultoa::@1 [phi:ultoa::@2->ultoa::@1]
__b3:
  // [419] phi ultoa::digit_values#8 = RADIX_HEXADECIMAL_VALUES_LONG [phi:ultoa::@2->ultoa::@1#0] -- pduz1=pduc1 
  lda #<RADIX_HEXADECIMAL_VALUES_LONG
  sta.z digit_values
  lda #>RADIX_HEXADECIMAL_VALUES_LONG
  sta.z digit_values+1
  // [419] phi ultoa::max_digits#7 = 8 [phi:ultoa::@2->ultoa::@1#1] -- vbum1=vbuc1 
  lda #8
  sta max_digits
  jmp __b1
  // [419] phi from ultoa::@3 to ultoa::@1 [phi:ultoa::@3->ultoa::@1]
__b4:
  // [419] phi ultoa::digit_values#8 = RADIX_OCTAL_VALUES_LONG [phi:ultoa::@3->ultoa::@1#0] -- pduz1=pduc1 
  lda #<RADIX_OCTAL_VALUES_LONG
  sta.z digit_values
  lda #>RADIX_OCTAL_VALUES_LONG
  sta.z digit_values+1
  // [419] phi ultoa::max_digits#7 = $b [phi:ultoa::@3->ultoa::@1#1] -- vbum1=vbuc1 
  lda #$b
  sta max_digits
  jmp __b1
  // [419] phi from ultoa::@4 to ultoa::@1 [phi:ultoa::@4->ultoa::@1]
__b5:
  // [419] phi ultoa::digit_values#8 = RADIX_BINARY_VALUES_LONG [phi:ultoa::@4->ultoa::@1#0] -- pduz1=pduc1 
  lda #<RADIX_BINARY_VALUES_LONG
  sta.z digit_values
  lda #>RADIX_BINARY_VALUES_LONG
  sta.z digit_values+1
  // [419] phi ultoa::max_digits#7 = $20 [phi:ultoa::@4->ultoa::@1#1] -- vbum1=vbuc1 
  lda #$20
  sta max_digits
  // ultoa::@1
__b1:
  // [420] phi from ultoa::@1 to ultoa::@6 [phi:ultoa::@1->ultoa::@6]
  // [420] phi ultoa::buffer#10 = (char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:ultoa::@1->ultoa::@6#0] -- pbuz1=pbuc1 
  lda #<printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer
  lda #>printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer+1
  // [420] phi ultoa::started#2 = 0 [phi:ultoa::@1->ultoa::@6#1] -- vbuxx=vbuc1 
  ldx #0
  // [420] phi ultoa::value#3 = ultoa::value#10 [phi:ultoa::@1->ultoa::@6#2] -- register_copy 
  // [420] phi ultoa::digit#2 = 0 [phi:ultoa::@1->ultoa::@6#3] -- vbum1=vbuc1 
  txa
  sta digit
  // ultoa::@6
__b6:
  // [421] ultoa::$4 = ultoa::max_digits#7 - 1 -- vbuaa=vbum1_minus_1 
  lda max_digits
  sec
  sbc #1
  // [422] if(ultoa::digit#2<ultoa::$4) goto ultoa::@7 -- vbum1_lt_vbuaa_then_la1 
  cmp digit
  beq !+
  bcs __b7
!:
  // ultoa::@8
  // [423] ultoa::$11 = (char)ultoa::value#3 -- vbuaa=_byte_vdum1 
  lda value
  // [424] *ultoa::buffer#10 = DIGITS[ultoa::$11] -- _deref_pbuz1=pbuc1_derefidx_vbuaa 
  tay
  lda DIGITS,y
  ldy #0
  sta (buffer),y
  // [425] ultoa::buffer#3 = ++ ultoa::buffer#10 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [426] *ultoa::buffer#3 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (buffer),y
  rts
  // ultoa::@7
__b7:
  // [427] ultoa::$10 = ultoa::digit#2 << 2 -- vbuaa=vbum1_rol_2 
  lda digit
  asl
  asl
  // [428] ultoa::digit_value#0 = ultoa::digit_values#8[ultoa::$10] -- vdum1=pduz2_derefidx_vbuaa 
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
  // [429] if(0!=ultoa::started#2) goto ultoa::@10 -- 0_neq_vbuxx_then_la1 
  cpx #0
  bne __b10
  // ultoa::@12
  // [430] if(ultoa::value#3>=ultoa::digit_value#0) goto ultoa::@10 -- vdum1_ge_vdum2_then_la1 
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
  // [431] phi from ultoa::@12 to ultoa::@9 [phi:ultoa::@12->ultoa::@9]
  // [431] phi ultoa::buffer#15 = ultoa::buffer#10 [phi:ultoa::@12->ultoa::@9#0] -- register_copy 
  // [431] phi ultoa::started#4 = ultoa::started#2 [phi:ultoa::@12->ultoa::@9#1] -- register_copy 
  // [431] phi ultoa::value#7 = ultoa::value#3 [phi:ultoa::@12->ultoa::@9#2] -- register_copy 
  // ultoa::@9
__b9:
  // [432] ultoa::digit#1 = ++ ultoa::digit#2 -- vbum1=_inc_vbum1 
  inc digit
  // [420] phi from ultoa::@9 to ultoa::@6 [phi:ultoa::@9->ultoa::@6]
  // [420] phi ultoa::buffer#10 = ultoa::buffer#15 [phi:ultoa::@9->ultoa::@6#0] -- register_copy 
  // [420] phi ultoa::started#2 = ultoa::started#4 [phi:ultoa::@9->ultoa::@6#1] -- register_copy 
  // [420] phi ultoa::value#3 = ultoa::value#7 [phi:ultoa::@9->ultoa::@6#2] -- register_copy 
  // [420] phi ultoa::digit#2 = ultoa::digit#1 [phi:ultoa::@9->ultoa::@6#3] -- register_copy 
  jmp __b6
  // ultoa::@10
__b10:
  // [433] ultoa_append::buffer#0 = ultoa::buffer#10
  // [434] ultoa_append::value#0 = ultoa::value#3
  // [435] ultoa_append::sub#0 = ultoa::digit_value#0
  // [436] call ultoa_append
  // [496] phi from ultoa::@10 to ultoa_append [phi:ultoa::@10->ultoa_append]
  jsr ultoa_append
  // [437] ultoa_append::return#0 = ultoa_append::value#2
  // ultoa::@11
  // [438] ultoa::value#0 = ultoa_append::return#0
  // [439] ultoa::buffer#4 = ++ ultoa::buffer#10 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [431] phi from ultoa::@11 to ultoa::@9 [phi:ultoa::@11->ultoa::@9]
  // [431] phi ultoa::buffer#15 = ultoa::buffer#4 [phi:ultoa::@11->ultoa::@9#0] -- register_copy 
  // [431] phi ultoa::started#4 = 1 [phi:ultoa::@11->ultoa::@9#1] -- vbuxx=vbuc1 
  ldx #1
  // [431] phi ultoa::value#7 = ultoa::value#0 [phi:ultoa::@11->ultoa::@9#2] -- register_copy 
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
// void uctoa(__register(X) char value, __zp(2) char *buffer, __register(A) char radix)
uctoa: {

    // constants

    // variables

  .label buffer = $a
  .label digit_values = $c
    // [307] if(uctoa::radix#2==DECIMAL) goto uctoa::@1 -- vbuaa_eq_vbuc1_then_la1 
  cmp #DECIMAL
  beq __b2
  // uctoa::@2
  // [308] if(uctoa::radix#2==HEXADECIMAL) goto uctoa::@1 -- vbuaa_eq_vbuc1_then_la1 
  cmp #HEXADECIMAL
  beq __b3
  // uctoa::@3
  // [309] if(uctoa::radix#2==OCTAL) goto uctoa::@1 -- vbuaa_eq_vbuc1_then_la1 
  cmp #OCTAL
  beq __b4
  // uctoa::@4
  // [310] if(uctoa::radix#2==BINARY) goto uctoa::@1 -- vbuaa_eq_vbuc1_then_la1 
  cmp #BINARY
  beq __b5
  // uctoa::@5
  // [311] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS) = 'e' -- _deref_pbuc1=vbuc2 
  // Unknown radix
  lda #'e'
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  // [312] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+1) = 'r' -- _deref_pbuc1=vbuc2 
  lda #'r'
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+1
  // [313] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+2) = 'r' -- _deref_pbuc1=vbuc2 
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+2
  // [314] *((char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+3) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS+3
  // uctoa::@return
  // [315] return 
  rts
  // [316] phi from uctoa to uctoa::@1 [phi:uctoa->uctoa::@1]
__b2:
  // [316] phi uctoa::digit_values#8 = RADIX_DECIMAL_VALUES_CHAR [phi:uctoa->uctoa::@1#0] -- pbuz1=pbuc1 
  lda #<RADIX_DECIMAL_VALUES_CHAR
  sta.z digit_values
  lda #>RADIX_DECIMAL_VALUES_CHAR
  sta.z digit_values+1
  // [316] phi uctoa::max_digits#7 = 3 [phi:uctoa->uctoa::@1#1] -- vbum1=vbuc1 
  lda #3
  sta max_digits
  jmp __b1
  // [316] phi from uctoa::@2 to uctoa::@1 [phi:uctoa::@2->uctoa::@1]
__b3:
  // [316] phi uctoa::digit_values#8 = RADIX_HEXADECIMAL_VALUES_CHAR [phi:uctoa::@2->uctoa::@1#0] -- pbuz1=pbuc1 
  lda #<RADIX_HEXADECIMAL_VALUES_CHAR
  sta.z digit_values
  lda #>RADIX_HEXADECIMAL_VALUES_CHAR
  sta.z digit_values+1
  // [316] phi uctoa::max_digits#7 = 2 [phi:uctoa::@2->uctoa::@1#1] -- vbum1=vbuc1 
  lda #2
  sta max_digits
  jmp __b1
  // [316] phi from uctoa::@3 to uctoa::@1 [phi:uctoa::@3->uctoa::@1]
__b4:
  // [316] phi uctoa::digit_values#8 = RADIX_OCTAL_VALUES_CHAR [phi:uctoa::@3->uctoa::@1#0] -- pbuz1=pbuc1 
  lda #<RADIX_OCTAL_VALUES_CHAR
  sta.z digit_values
  lda #>RADIX_OCTAL_VALUES_CHAR
  sta.z digit_values+1
  // [316] phi uctoa::max_digits#7 = 3 [phi:uctoa::@3->uctoa::@1#1] -- vbum1=vbuc1 
  lda #3
  sta max_digits
  jmp __b1
  // [316] phi from uctoa::@4 to uctoa::@1 [phi:uctoa::@4->uctoa::@1]
__b5:
  // [316] phi uctoa::digit_values#8 = RADIX_BINARY_VALUES_CHAR [phi:uctoa::@4->uctoa::@1#0] -- pbuz1=pbuc1 
  lda #<RADIX_BINARY_VALUES_CHAR
  sta.z digit_values
  lda #>RADIX_BINARY_VALUES_CHAR
  sta.z digit_values+1
  // [316] phi uctoa::max_digits#7 = 8 [phi:uctoa::@4->uctoa::@1#1] -- vbum1=vbuc1 
  lda #8
  sta max_digits
  // uctoa::@1
__b1:
  // [317] phi from uctoa::@1 to uctoa::@6 [phi:uctoa::@1->uctoa::@6]
  // [317] phi uctoa::buffer#10 = (char *)&printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS [phi:uctoa::@1->uctoa::@6#0] -- pbuz1=pbuc1 
  lda #<printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer
  lda #>printf_buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  sta.z buffer+1
  // [317] phi uctoa::started#2 = 0 [phi:uctoa::@1->uctoa::@6#1] -- vbum1=vbuc1 
  lda #0
  sta started
  // [317] phi uctoa::value#3 = uctoa::value#10 [phi:uctoa::@1->uctoa::@6#2] -- register_copy 
  // [317] phi uctoa::digit#2 = 0 [phi:uctoa::@1->uctoa::@6#3] -- vbum1=vbuc1 
  sta digit
  // uctoa::@6
__b6:
  // [318] uctoa::$4 = uctoa::max_digits#7 - 1 -- vbuaa=vbum1_minus_1 
  lda max_digits
  sec
  sbc #1
  // [319] if(uctoa::digit#2<uctoa::$4) goto uctoa::@7 -- vbum1_lt_vbuaa_then_la1 
  cmp digit
  beq !+
  bcs __b7
!:
  // uctoa::@8
  // [320] *uctoa::buffer#10 = DIGITS[uctoa::value#3] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  ldy #0
  sta (buffer),y
  // [321] uctoa::buffer#3 = ++ uctoa::buffer#10 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [322] *uctoa::buffer#3 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (buffer),y
  rts
  // uctoa::@7
__b7:
  // [323] uctoa::digit_value#0 = uctoa::digit_values#8[uctoa::digit#2] -- vbuyy=pbuz1_derefidx_vbum2 
  ldy digit
  lda (digit_values),y
  tay
  // [324] if(0!=uctoa::started#2) goto uctoa::@10 -- 0_neq_vbum1_then_la1 
  lda started
  bne __b10
  // uctoa::@12
  // [325] if(uctoa::value#3>=uctoa::digit_value#0) goto uctoa::@10 -- vbuxx_ge_vbuyy_then_la1 
  sty.z $ff
  cpx.z $ff
  bcs __b10
  // [326] phi from uctoa::@12 to uctoa::@9 [phi:uctoa::@12->uctoa::@9]
  // [326] phi uctoa::buffer#15 = uctoa::buffer#10 [phi:uctoa::@12->uctoa::@9#0] -- register_copy 
  // [326] phi uctoa::started#4 = uctoa::started#2 [phi:uctoa::@12->uctoa::@9#1] -- register_copy 
  // [326] phi uctoa::value#7 = uctoa::value#3 [phi:uctoa::@12->uctoa::@9#2] -- register_copy 
  // uctoa::@9
__b9:
  // [327] uctoa::digit#1 = ++ uctoa::digit#2 -- vbum1=_inc_vbum1 
  inc digit
  // [317] phi from uctoa::@9 to uctoa::@6 [phi:uctoa::@9->uctoa::@6]
  // [317] phi uctoa::buffer#10 = uctoa::buffer#15 [phi:uctoa::@9->uctoa::@6#0] -- register_copy 
  // [317] phi uctoa::started#2 = uctoa::started#4 [phi:uctoa::@9->uctoa::@6#1] -- register_copy 
  // [317] phi uctoa::value#3 = uctoa::value#7 [phi:uctoa::@9->uctoa::@6#2] -- register_copy 
  // [317] phi uctoa::digit#2 = uctoa::digit#1 [phi:uctoa::@9->uctoa::@6#3] -- register_copy 
  jmp __b6
  // uctoa::@10
__b10:
  // [328] uctoa_append::buffer#0 = uctoa::buffer#10
  // [329] uctoa_append::value#0 = uctoa::value#3
  // [330] uctoa_append::sub#0 = uctoa::digit_value#0 -- vbum1=vbuyy 
  sty uctoa_append.sub
  // [331] call uctoa_append
  // [458] phi from uctoa::@10 to uctoa_append [phi:uctoa::@10->uctoa_append]
  jsr uctoa_append
  // [332] uctoa_append::return#0 = uctoa_append::value#2
  // uctoa::@11
  // [333] uctoa::value#0 = uctoa_append::return#0
  // [334] uctoa::buffer#4 = ++ uctoa::buffer#10 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [326] phi from uctoa::@11 to uctoa::@9 [phi:uctoa::@11->uctoa::@9]
  // [326] phi uctoa::buffer#15 = uctoa::buffer#4 [phi:uctoa::@11->uctoa::@9#0] -- register_copy 
  // [326] phi uctoa::started#4 = 1 [phi:uctoa::@11->uctoa::@9#1] -- vbum1=vbuc1 
  lda #1
  sta started
  // [326] phi uctoa::value#7 = uctoa::value#0 [phi:uctoa::@11->uctoa::@9#2] -- register_copy 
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
// __register(X) char uctoa_append(__zp(2) char *buffer, __register(X) char value, __mem() char sub)
uctoa_append: {

    // constants

    // variables

  .label buffer = $a
    // [459] phi from uctoa_append to uctoa_append::@1 [phi:uctoa_append->uctoa_append::@1]
  // [459] phi uctoa_append::digit#2 = 0 [phi:uctoa_append->uctoa_append::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [459] phi uctoa_append::value#2 = uctoa_append::value#0 [phi:uctoa_append->uctoa_append::@1#1] -- register_copy 
  // uctoa_append::@1
__b1:
  // [460] if(uctoa_append::value#2>=uctoa_append::sub#0) goto uctoa_append::@2 -- vbuxx_ge_vbum1_then_la1 
  cpx sub
  bcs __b2
  // uctoa_append::@3
  // [461] *uctoa_append::buffer#0 = DIGITS[uctoa_append::digit#2] -- _deref_pbuz1=pbuc1_derefidx_vbuyy 
  lda DIGITS,y
  ldy #0
  sta (buffer),y
  // uctoa_append::@return
  // [462] return 
  rts
  // uctoa_append::@2
__b2:
  // [463] uctoa_append::digit#1 = ++ uctoa_append::digit#2 -- vbuyy=_inc_vbuyy 
  iny
  // [464] uctoa_append::value#1 = uctoa_append::value#2 - uctoa_append::sub#0 -- vbuxx=vbuxx_minus_vbum1 
  txa
  sec
  sbc sub
  tax
  // [459] phi from uctoa_append::@2 to uctoa_append::@1 [phi:uctoa_append::@2->uctoa_append::@1]
  // [459] phi uctoa_append::digit#2 = uctoa_append::digit#1 [phi:uctoa_append::@2->uctoa_append::@1#0] -- register_copy 
  // [459] phi uctoa_append::value#2 = uctoa_append::value#1 [phi:uctoa_append::@2->uctoa_append::@1#1] -- register_copy 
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
// __mem() unsigned int utoa_append(__zp($c) char *buffer, __mem() unsigned int value, __mem() unsigned int sub)
utoa_append: {

    // constants

    // variables

  .label buffer = $c
    // [490] phi from utoa_append to utoa_append::@1 [phi:utoa_append->utoa_append::@1]
  // [490] phi utoa_append::digit#2 = 0 [phi:utoa_append->utoa_append::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [490] phi utoa_append::value#2 = utoa_append::value#0 [phi:utoa_append->utoa_append::@1#1] -- register_copy 
  // utoa_append::@1
__b1:
  // [491] if(utoa_append::value#2>=utoa_append::sub#0) goto utoa_append::@2 -- vwum1_ge_vwum2_then_la1 
  lda sub+1
  cmp value+1
  bne !+
  lda sub
  cmp value
  beq __b2
!:
  bcc __b2
  // utoa_append::@3
  // [492] *utoa_append::buffer#0 = DIGITS[utoa_append::digit#2] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  ldy #0
  sta (buffer),y
  // utoa_append::@return
  // [493] return 
  rts
  // utoa_append::@2
__b2:
  // [494] utoa_append::digit#1 = ++ utoa_append::digit#2 -- vbuxx=_inc_vbuxx 
  inx
  // [495] utoa_append::value#1 = utoa_append::value#2 - utoa_append::sub#0 -- vwum1=vwum1_minus_vwum2 
  lda value
  sec
  sbc sub
  sta value
  lda value+1
  sbc sub+1
  sta value+1
  // [490] phi from utoa_append::@2 to utoa_append::@1 [phi:utoa_append::@2->utoa_append::@1]
  // [490] phi utoa_append::digit#2 = utoa_append::digit#1 [phi:utoa_append::@2->utoa_append::@1#0] -- register_copy 
  // [490] phi utoa_append::value#2 = utoa_append::value#1 [phi:utoa_append::@2->utoa_append::@1#1] -- register_copy 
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
// __mem() unsigned long ultoa_append(__zp($c) char *buffer, __mem() unsigned long value, __mem() unsigned long sub)
ultoa_append: {

    // constants

    // variables

  .label buffer = $c
    // [497] phi from ultoa_append to ultoa_append::@1 [phi:ultoa_append->ultoa_append::@1]
  // [497] phi ultoa_append::digit#2 = 0 [phi:ultoa_append->ultoa_append::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [497] phi ultoa_append::value#2 = ultoa_append::value#0 [phi:ultoa_append->ultoa_append::@1#1] -- register_copy 
  // ultoa_append::@1
__b1:
  // [498] if(ultoa_append::value#2>=ultoa_append::sub#0) goto ultoa_append::@2 -- vdum1_ge_vdum2_then_la1 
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
  // [499] *ultoa_append::buffer#0 = DIGITS[ultoa_append::digit#2] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda DIGITS,x
  ldy #0
  sta (buffer),y
  // ultoa_append::@return
  // [500] return 
  rts
  // ultoa_append::@2
__b2:
  // [501] ultoa_append::digit#1 = ++ ultoa_append::digit#2 -- vbuxx=_inc_vbuxx 
  inx
  // [502] ultoa_append::value#1 = ultoa_append::value#2 - ultoa_append::sub#0 -- vdum1=vdum1_minus_vdum2 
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
  // [497] phi from ultoa_append::@2 to ultoa_append::@1 [phi:ultoa_append::@2->ultoa_append::@1]
  // [497] phi ultoa_append::digit#2 = ultoa_append::digit#1 [phi:ultoa_append::@2->ultoa_append::@1#0] -- register_copy 
  // [497] phi ultoa_append::value#2 = ultoa_append::value#1 [phi:ultoa_append::@2->ultoa_append::@1#1] -- register_copy 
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
// void printf_lib.printf_str(__zp(2) void (*putc)(char), __zp($c) const char *s)
printf_str: {

    // constants
  .const OFFSET_STACK_PUTC = 2
  .const OFFSET_STACK_S = 0

    // variables

  .label putc = $e
  .label putc_1 = $a
  .label s = $10
  .label s_1 = $c
    // [158] printf_str::putc#0 = stackidx(void (*)(char),printf_str::OFFSET_STACK_PUTC) -- pprz1=_stackidxptr_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_PUTC,x
  sta.z putc_1
  lda STACK_BASE+OFFSET_STACK_PUTC+1,x
  sta.z putc_1+1
  // [159] printf_str::s#0 = stackidx(const char *,printf_str::OFFSET_STACK_S) -- pbuz1=_stackidxptr_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_S,x
  sta.z s_1
  lda STACK_BASE+OFFSET_STACK_S+1,x
  sta.z s_1+1
  // [160] phi from printf_str printf_str::@2 to printf_str::@1 [phi:printf_str/printf_str::@2->printf_str::@1]
  // [160] phi printf_str::s#2 = printf_str::s#0 [phi:printf_str/printf_str::@2->printf_str::@1#0] -- register_copy 
  // printf_str::@1
__b1:
  // [161] printf_str::c#1 = *printf_str::s#2 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (s_1),y
  // [162] printf_str::s#1 = ++ printf_str::s#2 -- pbuz1=_inc_pbuz1 
  inc.z s_1
  bne !+
  inc.z s_1+1
!:
  // [163] if(0!=printf_str::c#1) goto printf_str::@2 -- 0_neq_vbuaa_then_la1 
  cmp #0
  bne __b2
  // printf_str::@return
  // [164] return 
  rts
  // printf_str::@2
__b2:
  // [165] stackpush(char) = printf_str::c#1 -- _stackpushbyte_=vbuaa 
  pha
  // [166] callexecute *printf_str::putc#0  -- call__deref_pprz1 
  jsr icall1
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  jmp __b1
icall1:
  jmp (putc_1)
}

    // code segment
.segment Code
  // printf_padding
// Print a padding char a number of times
// void printf_padding(__zp(4) void (*putc)(char), __mem() char pad, __mem() char length)
printf_padding: {

    // constants

    // variables

  .label putc = 6
    // [472] phi from printf_padding to printf_padding::@1 [phi:printf_padding->printf_padding::@1]
  // [472] phi printf_padding::i#2 = 0 [phi:printf_padding->printf_padding::@1#0] -- vbum1=vbuc1 
  lda #0
  sta i
  // printf_padding::@1
__b1:
  // [473] if(printf_padding::i#2<printf_padding::length#4) goto printf_padding::@2 -- vbum1_lt_vbum2_then_la1 
  lda i
  cmp length
  bcc __b2
  // printf_padding::@return
  // [474] return 
  rts
  // printf_padding::@2
__b2:
  // [475] stackpush(char) = printf_padding::pad#5 -- _stackpushbyte_=vbum1 
  lda pad
  pha
  // [476] callexecute *printf_padding::putc#5  -- call__deref_pprz1 
  jsr icall3
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // printf_padding::@3
  // [478] printf_padding::i#1 = ++ printf_padding::i#2 -- vbum1=_inc_vbum1 
  inc i
  // [472] phi from printf_padding::@3 to printf_padding::@1 [phi:printf_padding::@3->printf_padding::@1]
  // [472] phi printf_padding::i#2 = printf_padding::i#1 [phi:printf_padding::@3->printf_padding::@1#0] -- register_copy 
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
// void printf_lib.printf_slong(__zp(4) void (*putc)(char), __mem() long value, __mem() char format_min_length, __mem() char format_justify_left, __register(Y) char format_sign_always, __mem() char format_zero_padding, __mem() char format_upper_case, __register(X) char format_radix)
printf_slong: {

    // constants
  .const OFFSET_STACK_PUTC = $a
  .const OFFSET_STACK_VALUE = 6
  .const OFFSET_STACK_FORMAT_MIN_LENGTH = 5
  .const OFFSET_STACK_FORMAT_JUSTIFY_LEFT = 4
  .const OFFSET_STACK_FORMAT_SIGN_ALWAYS = 3
  .const OFFSET_STACK_FORMAT_ZERO_PADDING = 2
  .const OFFSET_STACK_FORMAT_UPPER_CASE = 1
  .const OFFSET_STACK_FORMAT_RADIX = 0

    // variables

  .label putc = $e
  .label putc_1 = 6
    // [131] printf_slong::putc#0 = stackidx(void (*)(char),printf_slong::OFFSET_STACK_PUTC) -- pprz1=_stackidxptr_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_PUTC,x
  sta.z putc_1
  lda STACK_BASE+OFFSET_STACK_PUTC+1,x
  sta.z putc_1+1
  // [132] printf_slong::value#0 = stackidx(long,printf_slong::OFFSET_STACK_VALUE) -- vdsm1=_stackidxsdword_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_VALUE,x
  sta value_1
  lda STACK_BASE+OFFSET_STACK_VALUE+1,x
  sta value_1+1
  lda STACK_BASE+OFFSET_STACK_VALUE+2,x
  sta value_1+2
  lda STACK_BASE+OFFSET_STACK_VALUE+3,x
  sta value_1+3
  // [133] printf_slong::format_min_length#0 = stackidx(char,printf_slong::OFFSET_STACK_FORMAT_MIN_LENGTH) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_MIN_LENGTH,x
  sta format_min_length_1
  // [134] printf_slong::format_justify_left#0 = stackidx(char,printf_slong::OFFSET_STACK_FORMAT_JUSTIFY_LEFT) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_JUSTIFY_LEFT,x
  sta format_justify_left_1
  // [135] printf_slong::format_sign_always#0 = stackidx(char,printf_slong::OFFSET_STACK_FORMAT_SIGN_ALWAYS) -- vbuyy=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_SIGN_ALWAYS,x
  tay
  // [136] printf_slong::format_zero_padding#0 = stackidx(char,printf_slong::OFFSET_STACK_FORMAT_ZERO_PADDING) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_ZERO_PADDING,x
  sta format_zero_padding_1
  // [137] printf_slong::format_upper_case#0 = stackidx(char,printf_slong::OFFSET_STACK_FORMAT_UPPER_CASE) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_UPPER_CASE,x
  sta format_upper_case_1
  // [138] printf_slong::format_radix#0 = stackidx(char,printf_slong::OFFSET_STACK_FORMAT_RADIX) -- vbuxx=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_RADIX,x
  tax
  // [139] *((char *)&printf_buffer) = 0 -- _deref_pbuc1=vbuc2 
  // Handle any sign
  lda #0
  sta printf_buffer
  // [140] if(printf_slong::value#0<0) goto printf_slong::@1 -- vdsm1_lt_0_then_la1 
  lda value_1+3
  bmi __b1
  // printf_slong::@3
  // [141] if(0==printf_slong::format_sign_always#0) goto printf_slong::@2 -- 0_eq_vbuyy_then_la1 
  cpy #0
  beq __b2
  // printf_slong::@4
  // [142] *((char *)&printf_buffer) = '+' -- _deref_pbuc1=vbuc2 
  lda #'+'
  sta printf_buffer
  // [143] phi from printf_slong::@1 printf_slong::@3 printf_slong::@4 to printf_slong::@2 [phi:printf_slong::@1/printf_slong::@3/printf_slong::@4->printf_slong::@2]
  // [143] phi printf_slong::value#3 = printf_slong::value#1 [phi:printf_slong::@1/printf_slong::@3/printf_slong::@4->printf_slong::@2#0] -- register_copy 
  // printf_slong::@2
__b2:
  // [144] printf_slong::uvalue#0 = (unsigned long)printf_slong::value#3
// Format number into buffer
  // [145] ultoa::value#1 = printf_slong::uvalue#0 -- vdum1=vdum2 
  lda uvalue
  sta ultoa.value
  lda uvalue+1
  sta ultoa.value+1
  lda uvalue+2
  sta ultoa.value+2
  lda uvalue+3
  sta ultoa.value+3
  // [146] ultoa::radix#0 = printf_slong::format_radix#0
  // [147] call ultoa
  // [409] phi from printf_slong::@2 to ultoa [phi:printf_slong::@2->ultoa]
  // [409] phi ultoa::value#10 = ultoa::value#1 [phi:printf_slong::@2->ultoa#0] -- register_copy 
  // [409] phi ultoa::radix#2 = ultoa::radix#0 [phi:printf_slong::@2->ultoa#1] -- register_copy 
  jsr ultoa
  // printf_slong::@5
  // [148] printf_number_buffer::putc#0 = printf_slong::putc#0
  // [149] *(&printf_number_buffer::buffer) = memcpy(*(&printf_buffer), struct printf_buffer_number, SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER
!:
  lda printf_buffer-1,y
  sta printf_number_buffer.buffer-1,y
  dey
  bne !-
  // [150] printf_number_buffer::format_min_length#0 = printf_slong::format_min_length#0 -- vbuxx=vbum1 
  ldx format_min_length_1
  // [151] printf_number_buffer::format_justify_left#0 = printf_slong::format_justify_left#0 -- vbum1=vbum2 
  lda format_justify_left_1
  sta printf_number_buffer.format_justify_left
  // [152] printf_number_buffer::format_zero_padding#0 = printf_slong::format_zero_padding#0 -- vbum1=vbum2 
  lda format_zero_padding_1
  sta printf_number_buffer.format_zero_padding
  // [153] printf_number_buffer::format_upper_case#0 = printf_slong::format_upper_case#0 -- vbum1=vbum2 
  lda format_upper_case_1
  sta printf_number_buffer.format_upper_case
  // [154] call printf_number_buffer
// Print using format
  // [335] phi from printf_slong::@5 to printf_number_buffer [phi:printf_slong::@5->printf_number_buffer]
  // [335] phi printf_number_buffer::format_upper_case#10 = printf_number_buffer::format_upper_case#0 [phi:printf_slong::@5->printf_number_buffer#0] -- register_copy 
  // [335] phi printf_number_buffer::putc#10 = printf_number_buffer::putc#0 [phi:printf_slong::@5->printf_number_buffer#1] -- register_copy 
  // [335] phi printf_number_buffer::format_zero_padding#10 = printf_number_buffer::format_zero_padding#0 [phi:printf_slong::@5->printf_number_buffer#2] -- register_copy 
  // [335] phi printf_number_buffer::format_justify_left#10 = printf_number_buffer::format_justify_left#0 [phi:printf_slong::@5->printf_number_buffer#3] -- register_copy 
  // [335] phi printf_number_buffer::format_min_length#10 = printf_number_buffer::format_min_length#0 [phi:printf_slong::@5->printf_number_buffer#4] -- register_copy 
  jsr printf_number_buffer
  // printf_slong::@return
  // [155] return 
  rts
  // printf_slong::@1
__b1:
  // [156] printf_slong::value#1 = - printf_slong::value#0 -- vdsm1=_neg_vdsm1 
  sec
  lda value_1
  eor #$ff
  adc #0
  sta value_1
  lda value_1+1
  eor #$ff
  adc #0
  sta value_1+1
  lda value_1+2
  eor #$ff
  adc #0
  sta value_1+2
  lda value_1+3
  eor #$ff
  adc #0
  sta value_1+3
  // [157] *((char *)&printf_buffer) = '-' -- _deref_pbuc1=vbuc2 
  lda #'-'
  sta printf_buffer
  jmp __b2
.segment Data
  value_1: .dword 0
.segment Data
  format_min_length_1: .byte 0
.segment Data
  format_justify_left_1: .byte 0
.segment Data
  format_zero_padding_1: .byte 0
.segment Data
  format_upper_case_1: .byte 0
.segment Data
  .label uvalue = value_1
}

    // code segment
.segment Code
  // printf_ulong
// Print an unsigned int using a specific format
// void printf_lib.printf_ulong(__zp(4) void (*putc)(char), __mem() unsigned long uvalue, __mem() char format_min_length, __mem() char format_justify_left, __register(Y) char format_sign_always, __mem() char format_zero_padding, __mem() char format_upper_case, __register(X) char format_radix)
printf_ulong: {

    // constants
  .const OFFSET_STACK_PUTC = $a
  .const OFFSET_STACK_UVALUE = 6
  .const OFFSET_STACK_FORMAT_MIN_LENGTH = 5
  .const OFFSET_STACK_FORMAT_JUSTIFY_LEFT = 4
  .const OFFSET_STACK_FORMAT_SIGN_ALWAYS = 3
  .const OFFSET_STACK_FORMAT_ZERO_PADDING = 2
  .const OFFSET_STACK_FORMAT_UPPER_CASE = 1
  .const OFFSET_STACK_FORMAT_RADIX = 0

    // variables

  .label putc = $10
  .label putc_1 = 6
    // [108] printf_ulong::putc#0 = stackidx(void (*)(char),printf_ulong::OFFSET_STACK_PUTC) -- pprz1=_stackidxptr_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_PUTC,x
  sta.z putc_1
  lda STACK_BASE+OFFSET_STACK_PUTC+1,x
  sta.z putc_1+1
  // [109] printf_ulong::uvalue#0 = stackidx(unsigned long,printf_ulong::OFFSET_STACK_UVALUE) -- vdum1=_stackidxdword_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_UVALUE,x
  sta uvalue_1
  lda STACK_BASE+OFFSET_STACK_UVALUE+1,x
  sta uvalue_1+1
  lda STACK_BASE+OFFSET_STACK_UVALUE+2,x
  sta uvalue_1+2
  lda STACK_BASE+OFFSET_STACK_UVALUE+3,x
  sta uvalue_1+3
  // [110] printf_ulong::format_min_length#0 = stackidx(char,printf_ulong::OFFSET_STACK_FORMAT_MIN_LENGTH) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_MIN_LENGTH,x
  sta format_min_length_1
  // [111] printf_ulong::format_justify_left#0 = stackidx(char,printf_ulong::OFFSET_STACK_FORMAT_JUSTIFY_LEFT) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_JUSTIFY_LEFT,x
  sta format_justify_left_1
  // [112] printf_ulong::format_sign_always#0 = stackidx(char,printf_ulong::OFFSET_STACK_FORMAT_SIGN_ALWAYS) -- vbuyy=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_SIGN_ALWAYS,x
  tay
  // [113] printf_ulong::format_zero_padding#0 = stackidx(char,printf_ulong::OFFSET_STACK_FORMAT_ZERO_PADDING) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_ZERO_PADDING,x
  sta format_zero_padding_1
  // [114] printf_ulong::format_upper_case#0 = stackidx(char,printf_ulong::OFFSET_STACK_FORMAT_UPPER_CASE) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_UPPER_CASE,x
  sta format_upper_case_1
  // [115] printf_ulong::format_radix#0 = stackidx(char,printf_ulong::OFFSET_STACK_FORMAT_RADIX) -- vbuxx=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_RADIX,x
  tax
  // [116] if(0!=printf_ulong::format_sign_always#0) goto printf_ulong::@1 -- 0_neq_vbuyy_then_la1 
  cpy #0
  bne __b1
  // [118] phi from printf_ulong to printf_ulong::@2 [phi:printf_ulong->printf_ulong::@2]
  // [118] phi printf_ulong::$2 = 0 [phi:printf_ulong->printf_ulong::@2#0] -- vbuaa=vbuc1 
  lda #0
  jmp __b2
  // [117] phi from printf_ulong to printf_ulong::@1 [phi:printf_ulong->printf_ulong::@1]
  // printf_ulong::@1
__b1:
  // [118] phi from printf_ulong::@1 to printf_ulong::@2 [phi:printf_ulong::@1->printf_ulong::@2]
  // [118] phi printf_ulong::$2 = '+' [phi:printf_ulong::@1->printf_ulong::@2#0] -- vbuaa=vbuc1 
  lda #'+'
  // printf_ulong::@2
__b2:
  // [119] *((char *)&printf_buffer) = printf_ulong::$2 -- _deref_pbuc1=vbuaa 
  // Handle any sign
  sta printf_buffer
  // [120] ultoa::value#2 = printf_ulong::uvalue#0 -- vdum1=vdum2 
  lda uvalue_1
  sta ultoa.value
  lda uvalue_1+1
  sta ultoa.value+1
  lda uvalue_1+2
  sta ultoa.value+2
  lda uvalue_1+3
  sta ultoa.value+3
  // [121] ultoa::radix#1 = printf_ulong::format_radix#0
  // [122] call ultoa
// Format number into buffer
  // [409] phi from printf_ulong::@2 to ultoa [phi:printf_ulong::@2->ultoa]
  // [409] phi ultoa::value#10 = ultoa::value#2 [phi:printf_ulong::@2->ultoa#0] -- register_copy 
  // [409] phi ultoa::radix#2 = ultoa::radix#1 [phi:printf_ulong::@2->ultoa#1] -- register_copy 
  jsr ultoa
  // printf_ulong::@3
  // [123] printf_number_buffer::putc#1 = printf_ulong::putc#0
  // [124] *(&printf_number_buffer::buffer) = memcpy(*(&printf_buffer), struct printf_buffer_number, SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER
!:
  lda printf_buffer-1,y
  sta printf_number_buffer.buffer-1,y
  dey
  bne !-
  // [125] printf_number_buffer::format_min_length#1 = printf_ulong::format_min_length#0 -- vbuxx=vbum1 
  ldx format_min_length_1
  // [126] printf_number_buffer::format_justify_left#1 = printf_ulong::format_justify_left#0 -- vbum1=vbum2 
  lda format_justify_left_1
  sta printf_number_buffer.format_justify_left
  // [127] printf_number_buffer::format_zero_padding#1 = printf_ulong::format_zero_padding#0 -- vbum1=vbum2 
  lda format_zero_padding_1
  sta printf_number_buffer.format_zero_padding
  // [128] printf_number_buffer::format_upper_case#1 = printf_ulong::format_upper_case#0 -- vbum1=vbum2 
  lda format_upper_case_1
  sta printf_number_buffer.format_upper_case
  // [129] call printf_number_buffer
// Print using format
  // [335] phi from printf_ulong::@3 to printf_number_buffer [phi:printf_ulong::@3->printf_number_buffer]
  // [335] phi printf_number_buffer::format_upper_case#10 = printf_number_buffer::format_upper_case#1 [phi:printf_ulong::@3->printf_number_buffer#0] -- register_copy 
  // [335] phi printf_number_buffer::putc#10 = printf_number_buffer::putc#1 [phi:printf_ulong::@3->printf_number_buffer#1] -- register_copy 
  // [335] phi printf_number_buffer::format_zero_padding#10 = printf_number_buffer::format_zero_padding#1 [phi:printf_ulong::@3->printf_number_buffer#2] -- register_copy 
  // [335] phi printf_number_buffer::format_justify_left#10 = printf_number_buffer::format_justify_left#1 [phi:printf_ulong::@3->printf_number_buffer#3] -- register_copy 
  // [335] phi printf_number_buffer::format_min_length#10 = printf_number_buffer::format_min_length#1 [phi:printf_ulong::@3->printf_number_buffer#4] -- register_copy 
  jsr printf_number_buffer
  // printf_ulong::@return
  // [130] return 
  rts
.segment Data
  uvalue_1: .dword 0
.segment Data
  format_min_length_1: .byte 0
.segment Data
  format_justify_left_1: .byte 0
.segment Data
  format_zero_padding_1: .byte 0
.segment Data
  format_upper_case_1: .byte 0
}

    // code segment
.segment Code
  // printf_sint
// // Print a signed integer using a specific format
// void printf_lib.printf_sint(__zp(4) void (*putc)(char), __mem() int value, __mem() char format_min_length, __mem() char format_justify_left, __register(Y) char format_sign_always, __mem() char format_zero_padding, __mem() char format_upper_case, __register(X) char format_radix)
printf_sint: {

    // constants
  .const OFFSET_STACK_PUTC = 8
  .const OFFSET_STACK_VALUE = 6
  .const OFFSET_STACK_FORMAT_MIN_LENGTH = 5
  .const OFFSET_STACK_FORMAT_JUSTIFY_LEFT = 4
  .const OFFSET_STACK_FORMAT_SIGN_ALWAYS = 3
  .const OFFSET_STACK_FORMAT_ZERO_PADDING = 2
  .const OFFSET_STACK_FORMAT_UPPER_CASE = 1
  .const OFFSET_STACK_FORMAT_RADIX = 0

    // variables

  .label putc = 8
  .label putc_1 = 6
    // [82] printf_sint::putc#0 = stackidx(void (*)(char),printf_sint::OFFSET_STACK_PUTC) -- pprz1=_stackidxptr_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_PUTC,x
  sta.z putc_1
  lda STACK_BASE+OFFSET_STACK_PUTC+1,x
  sta.z putc_1+1
  // [83] printf_sint::value#0 = stackidx(int,printf_sint::OFFSET_STACK_VALUE) -- vwsm1=_stackidxsword_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_VALUE,x
  sta value_1
  lda STACK_BASE+OFFSET_STACK_VALUE+1,x
  sta value_1+1
  // [84] printf_sint::format_min_length#0 = stackidx(char,printf_sint::OFFSET_STACK_FORMAT_MIN_LENGTH) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_MIN_LENGTH,x
  sta format_min_length_1
  // [85] printf_sint::format_justify_left#0 = stackidx(char,printf_sint::OFFSET_STACK_FORMAT_JUSTIFY_LEFT) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_JUSTIFY_LEFT,x
  sta format_justify_left_1
  // [86] printf_sint::format_sign_always#0 = stackidx(char,printf_sint::OFFSET_STACK_FORMAT_SIGN_ALWAYS) -- vbuyy=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_SIGN_ALWAYS,x
  tay
  // [87] printf_sint::format_zero_padding#0 = stackidx(char,printf_sint::OFFSET_STACK_FORMAT_ZERO_PADDING) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_ZERO_PADDING,x
  sta format_zero_padding_1
  // [88] printf_sint::format_upper_case#0 = stackidx(char,printf_sint::OFFSET_STACK_FORMAT_UPPER_CASE) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_UPPER_CASE,x
  sta format_upper_case_1
  // [89] printf_sint::format_radix#0 = stackidx(char,printf_sint::OFFSET_STACK_FORMAT_RADIX) -- vbuxx=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_RADIX,x
  tax
  // [90] *((char *)&printf_buffer) = 0 -- _deref_pbuc1=vbuc2 
  // Handle any sign
  lda #0
  sta printf_buffer
  // [91] if(printf_sint::value#0<0) goto printf_sint::@1 -- vwsm1_lt_0_then_la1 
  lda value_1+1
  bmi __b1
  // printf_sint::@3
  // [92] if(0==printf_sint::format_sign_always#0) goto printf_sint::@2 -- 0_eq_vbuyy_then_la1 
  cpy #0
  beq __b2
  // printf_sint::@4
  // [93] *((char *)&printf_buffer) = '+' -- _deref_pbuc1=vbuc2 
  lda #'+'
  sta printf_buffer
  // [94] phi from printf_sint::@1 printf_sint::@3 printf_sint::@4 to printf_sint::@2 [phi:printf_sint::@1/printf_sint::@3/printf_sint::@4->printf_sint::@2]
  // [94] phi printf_sint::value#3 = printf_sint::value#1 [phi:printf_sint::@1/printf_sint::@3/printf_sint::@4->printf_sint::@2#0] -- register_copy 
  // printf_sint::@2
__b2:
  // [95] utoa::value#1 = (unsigned int)printf_sint::value#3 -- vwum1=vwum2 
  lda value_1
  sta utoa.value
  lda value_1+1
  sta utoa.value+1
  // [96] utoa::radix#0 = printf_sint::format_radix#0
  // [97] call utoa
  // [378] phi from printf_sint::@2 to utoa [phi:printf_sint::@2->utoa]
  // [378] phi utoa::value#10 = utoa::value#1 [phi:printf_sint::@2->utoa#0] -- register_copy 
  // [378] phi utoa::radix#2 = utoa::radix#0 [phi:printf_sint::@2->utoa#1] -- register_copy 
  jsr utoa
  // printf_sint::@5
  // [98] printf_number_buffer::putc#2 = printf_sint::putc#0
  // [99] *(&printf_number_buffer::buffer) = memcpy(*(&printf_buffer), struct printf_buffer_number, SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER
!:
  lda printf_buffer-1,y
  sta printf_number_buffer.buffer-1,y
  dey
  bne !-
  // [100] printf_number_buffer::format_min_length#2 = printf_sint::format_min_length#0 -- vbuxx=vbum1 
  ldx format_min_length_1
  // [101] printf_number_buffer::format_justify_left#2 = printf_sint::format_justify_left#0 -- vbum1=vbum2 
  lda format_justify_left_1
  sta printf_number_buffer.format_justify_left
  // [102] printf_number_buffer::format_zero_padding#2 = printf_sint::format_zero_padding#0 -- vbum1=vbum2 
  lda format_zero_padding_1
  sta printf_number_buffer.format_zero_padding
  // [103] printf_number_buffer::format_upper_case#2 = printf_sint::format_upper_case#0 -- vbum1=vbum2 
  lda format_upper_case_1
  sta printf_number_buffer.format_upper_case
  // [104] call printf_number_buffer
// Print using format
  // [335] phi from printf_sint::@5 to printf_number_buffer [phi:printf_sint::@5->printf_number_buffer]
  // [335] phi printf_number_buffer::format_upper_case#10 = printf_number_buffer::format_upper_case#2 [phi:printf_sint::@5->printf_number_buffer#0] -- register_copy 
  // [335] phi printf_number_buffer::putc#10 = printf_number_buffer::putc#2 [phi:printf_sint::@5->printf_number_buffer#1] -- register_copy 
  // [335] phi printf_number_buffer::format_zero_padding#10 = printf_number_buffer::format_zero_padding#2 [phi:printf_sint::@5->printf_number_buffer#2] -- register_copy 
  // [335] phi printf_number_buffer::format_justify_left#10 = printf_number_buffer::format_justify_left#2 [phi:printf_sint::@5->printf_number_buffer#3] -- register_copy 
  // [335] phi printf_number_buffer::format_min_length#10 = printf_number_buffer::format_min_length#2 [phi:printf_sint::@5->printf_number_buffer#4] -- register_copy 
  jsr printf_number_buffer
  // printf_sint::@return
  // [105] return 
  rts
  // printf_sint::@1
__b1:
  // [106] printf_sint::value#1 = - printf_sint::value#0 -- vwsm1=_neg_vwsm1 
  lda #0
  sec
  sbc value_1
  sta value_1
  lda #0
  sbc value_1+1
  sta value_1+1
  // [107] *((char *)&printf_buffer) = '-' -- _deref_pbuc1=vbuc2 
  lda #'-'
  sta printf_buffer
  jmp __b2
.segment Data
  value_1: .word 0
.segment Data
  format_min_length_1: .byte 0
.segment Data
  format_justify_left_1: .byte 0
.segment Data
  format_zero_padding_1: .byte 0
.segment Data
  format_upper_case_1: .byte 0
}

    // code segment
.segment Code
  // printf_uint
// Print an unsigned int using a specific format
// void printf_lib.printf_uint(__zp(4) void (*putc)(char), __mem() unsigned int uvalue, __mem() char format_min_length, __mem() char format_justify_left, __register(Y) char format_sign_always, __mem() char format_zero_padding, __mem() char format_upper_case, __register(X) char format_radix)
printf_uint: {

    // constants
  .const OFFSET_STACK_PUTC = 8
  .const OFFSET_STACK_UVALUE = 6
  .const OFFSET_STACK_FORMAT_MIN_LENGTH = 5
  .const OFFSET_STACK_FORMAT_JUSTIFY_LEFT = 4
  .const OFFSET_STACK_FORMAT_SIGN_ALWAYS = 3
  .const OFFSET_STACK_FORMAT_ZERO_PADDING = 2
  .const OFFSET_STACK_FORMAT_UPPER_CASE = 1
  .const OFFSET_STACK_FORMAT_RADIX = 0

    // variables

  .label putc = 8
  .label putc_1 = 6
    // [59] printf_uint::putc#0 = stackidx(void (*)(char),printf_uint::OFFSET_STACK_PUTC) -- pprz1=_stackidxptr_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_PUTC,x
  sta.z putc_1
  lda STACK_BASE+OFFSET_STACK_PUTC+1,x
  sta.z putc_1+1
  // [60] printf_uint::uvalue#0 = stackidx(unsigned int,printf_uint::OFFSET_STACK_UVALUE) -- vwum1=_stackidxword_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_UVALUE,x
  sta uvalue_1
  lda STACK_BASE+OFFSET_STACK_UVALUE+1,x
  sta uvalue_1+1
  // [61] printf_uint::format_min_length#0 = stackidx(char,printf_uint::OFFSET_STACK_FORMAT_MIN_LENGTH) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_MIN_LENGTH,x
  sta format_min_length_1
  // [62] printf_uint::format_justify_left#0 = stackidx(char,printf_uint::OFFSET_STACK_FORMAT_JUSTIFY_LEFT) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_JUSTIFY_LEFT,x
  sta format_justify_left_1
  // [63] printf_uint::format_sign_always#0 = stackidx(char,printf_uint::OFFSET_STACK_FORMAT_SIGN_ALWAYS) -- vbuyy=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_SIGN_ALWAYS,x
  tay
  // [64] printf_uint::format_zero_padding#0 = stackidx(char,printf_uint::OFFSET_STACK_FORMAT_ZERO_PADDING) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_ZERO_PADDING,x
  sta format_zero_padding_1
  // [65] printf_uint::format_upper_case#0 = stackidx(char,printf_uint::OFFSET_STACK_FORMAT_UPPER_CASE) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_UPPER_CASE,x
  sta format_upper_case_1
  // [66] printf_uint::format_radix#0 = stackidx(char,printf_uint::OFFSET_STACK_FORMAT_RADIX) -- vbuxx=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_RADIX,x
  tax
  // [67] if(0!=printf_uint::format_sign_always#0) goto printf_uint::@1 -- 0_neq_vbuyy_then_la1 
  cpy #0
  bne __b1
  // [69] phi from printf_uint to printf_uint::@2 [phi:printf_uint->printf_uint::@2]
  // [69] phi printf_uint::$2 = 0 [phi:printf_uint->printf_uint::@2#0] -- vbuaa=vbuc1 
  lda #0
  jmp __b2
  // [68] phi from printf_uint to printf_uint::@1 [phi:printf_uint->printf_uint::@1]
  // printf_uint::@1
__b1:
  // [69] phi from printf_uint::@1 to printf_uint::@2 [phi:printf_uint::@1->printf_uint::@2]
  // [69] phi printf_uint::$2 = '+' [phi:printf_uint::@1->printf_uint::@2#0] -- vbuaa=vbuc1 
  lda #'+'
  // printf_uint::@2
__b2:
  // [70] *((char *)&printf_buffer) = printf_uint::$2 -- _deref_pbuc1=vbuaa 
  // void printf_uint(void (*putc)(char), unsigned int uvalue, struct printf_format_number format) {
  // Handle any sign
  sta printf_buffer
  // [71] utoa::value#2 = printf_uint::uvalue#0 -- vwum1=vwum2 
  lda uvalue_1
  sta utoa.value
  lda uvalue_1+1
  sta utoa.value+1
  // [72] utoa::radix#1 = printf_uint::format_radix#0
  // [73] call utoa
// Format number into buffer
  // [378] phi from printf_uint::@2 to utoa [phi:printf_uint::@2->utoa]
  // [378] phi utoa::value#10 = utoa::value#2 [phi:printf_uint::@2->utoa#0] -- register_copy 
  // [378] phi utoa::radix#2 = utoa::radix#1 [phi:printf_uint::@2->utoa#1] -- register_copy 
  jsr utoa
  // printf_uint::@3
  // [74] printf_number_buffer::putc#3 = printf_uint::putc#0
  // [75] *(&printf_number_buffer::buffer) = memcpy(*(&printf_buffer), struct printf_buffer_number, SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER
!:
  lda printf_buffer-1,y
  sta printf_number_buffer.buffer-1,y
  dey
  bne !-
  // [76] printf_number_buffer::format_min_length#3 = printf_uint::format_min_length#0 -- vbuxx=vbum1 
  ldx format_min_length_1
  // [77] printf_number_buffer::format_justify_left#3 = printf_uint::format_justify_left#0 -- vbum1=vbum2 
  lda format_justify_left_1
  sta printf_number_buffer.format_justify_left
  // [78] printf_number_buffer::format_zero_padding#3 = printf_uint::format_zero_padding#0 -- vbum1=vbum2 
  lda format_zero_padding_1
  sta printf_number_buffer.format_zero_padding
  // [79] printf_number_buffer::format_upper_case#3 = printf_uint::format_upper_case#0 -- vbum1=vbum2 
  lda format_upper_case_1
  sta printf_number_buffer.format_upper_case
  // [80] call printf_number_buffer
// Print using format
  // [335] phi from printf_uint::@3 to printf_number_buffer [phi:printf_uint::@3->printf_number_buffer]
  // [335] phi printf_number_buffer::format_upper_case#10 = printf_number_buffer::format_upper_case#3 [phi:printf_uint::@3->printf_number_buffer#0] -- register_copy 
  // [335] phi printf_number_buffer::putc#10 = printf_number_buffer::putc#3 [phi:printf_uint::@3->printf_number_buffer#1] -- register_copy 
  // [335] phi printf_number_buffer::format_zero_padding#10 = printf_number_buffer::format_zero_padding#3 [phi:printf_uint::@3->printf_number_buffer#2] -- register_copy 
  // [335] phi printf_number_buffer::format_justify_left#10 = printf_number_buffer::format_justify_left#3 [phi:printf_uint::@3->printf_number_buffer#3] -- register_copy 
  // [335] phi printf_number_buffer::format_min_length#10 = printf_number_buffer::format_min_length#3 [phi:printf_uint::@3->printf_number_buffer#4] -- register_copy 
  jsr printf_number_buffer
  // printf_uint::@return
  // [81] return 
  rts
.segment Data
  uvalue_1: .word 0
.segment Data
  format_min_length_1: .byte 0
.segment Data
  format_justify_left_1: .byte 0
.segment Data
  format_zero_padding_1: .byte 0
.segment Data
  format_upper_case_1: .byte 0
}

    // code segment
.segment Code
  // printf_schar
// Print a signed char using a specific format
// void printf_lib.printf_schar(__zp(4) void (*putc)(char), __register(Y) signed char value, __mem() char format_min_length, __mem() char format_justify_left, __mem() char format_sign_always, __mem() char format_zero_padding, __mem() char format_upper_case, __mem() char format_radix)
printf_schar: {

    // constants
  .const OFFSET_STACK_PUTC = 7
  .const OFFSET_STACK_VALUE = 6
  .const OFFSET_STACK_FORMAT_MIN_LENGTH = 5
  .const OFFSET_STACK_FORMAT_JUSTIFY_LEFT = 4
  .const OFFSET_STACK_FORMAT_SIGN_ALWAYS = 3
  .const OFFSET_STACK_FORMAT_ZERO_PADDING = 2
  .const OFFSET_STACK_FORMAT_UPPER_CASE = 1
  .const OFFSET_STACK_FORMAT_RADIX = 0

    // variables

  .label putc = 8
  .label putc_1 = 6
    // [33] printf_schar::putc#0 = stackidx(void (*)(char),printf_schar::OFFSET_STACK_PUTC) -- pprz1=_stackidxptr_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_PUTC,x
  sta.z putc_1
  lda STACK_BASE+OFFSET_STACK_PUTC+1,x
  sta.z putc_1+1
  // [34] printf_schar::value#0 = stackidx(signed char,printf_schar::OFFSET_STACK_VALUE) -- vbsyy=_stackidxsbyte_vbuc1 
  tsx
  ldy STACK_BASE+OFFSET_STACK_VALUE,x
  // [35] printf_schar::format_min_length#0 = stackidx(char,printf_schar::OFFSET_STACK_FORMAT_MIN_LENGTH) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_MIN_LENGTH,x
  sta format_min_length_1
  // [36] printf_schar::format_justify_left#0 = stackidx(char,printf_schar::OFFSET_STACK_FORMAT_JUSTIFY_LEFT) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_JUSTIFY_LEFT,x
  sta format_justify_left_1
  // [37] printf_schar::format_sign_always#0 = stackidx(char,printf_schar::OFFSET_STACK_FORMAT_SIGN_ALWAYS) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_SIGN_ALWAYS,x
  sta format_sign_always_1
  // [38] printf_schar::format_zero_padding#0 = stackidx(char,printf_schar::OFFSET_STACK_FORMAT_ZERO_PADDING) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_ZERO_PADDING,x
  sta format_zero_padding_1
  // [39] printf_schar::format_upper_case#0 = stackidx(char,printf_schar::OFFSET_STACK_FORMAT_UPPER_CASE) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_UPPER_CASE,x
  sta format_upper_case_1
  // [40] printf_schar::format_radix#0 = stackidx(char,printf_schar::OFFSET_STACK_FORMAT_RADIX) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_RADIX,x
  sta format_radix_1
  // [41] *((char *)&printf_buffer) = 0 -- _deref_pbuc1=vbuc2 
  // Handle any sign
  lda #0
  sta printf_buffer
  // [42] if(printf_schar::value#0<0) goto printf_schar::@1 -- vbsyy_lt_0_then_la1 
  cpy #0
  bmi __b1
  // printf_schar::@3
  // [43] if(0==printf_schar::format_sign_always#0) goto printf_schar::@2 -- 0_eq_vbum1_then_la1 
  lda format_sign_always_1
  beq __b2
  // printf_schar::@4
  // [44] *((char *)&printf_buffer) = '+' -- _deref_pbuc1=vbuc2 
  lda #'+'
  sta printf_buffer
  // [45] phi from printf_schar::@1 printf_schar::@3 printf_schar::@4 to printf_schar::@2 [phi:printf_schar::@1/printf_schar::@3/printf_schar::@4->printf_schar::@2]
  // [45] phi printf_schar::value#3 = printf_schar::value#1 [phi:printf_schar::@1/printf_schar::@3/printf_schar::@4->printf_schar::@2#0] -- register_copy 
  // printf_schar::@2
__b2:
  // [46] uctoa::value#1 = (char)printf_schar::value#3 -- vbuxx=vbuyy 
  tya
  tax
  // [47] uctoa::radix#0 = printf_schar::format_radix#0 -- vbuaa=vbum1 
  lda format_radix_1
  // [48] call uctoa
  // [306] phi from printf_schar::@2 to uctoa [phi:printf_schar::@2->uctoa]
  // [306] phi uctoa::value#10 = uctoa::value#1 [phi:printf_schar::@2->uctoa#0] -- register_copy 
  // [306] phi uctoa::radix#2 = uctoa::radix#0 [phi:printf_schar::@2->uctoa#1] -- register_copy 
  jsr uctoa
  // printf_schar::@5
  // [49] printf_number_buffer::putc#4 = printf_schar::putc#0
  // [50] *(&printf_number_buffer::buffer) = memcpy(*(&printf_buffer), struct printf_buffer_number, SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER
!:
  lda printf_buffer-1,y
  sta printf_number_buffer.buffer-1,y
  dey
  bne !-
  // [51] printf_number_buffer::format_min_length#4 = printf_schar::format_min_length#0 -- vbuxx=vbum1 
  ldx format_min_length_1
  // [52] printf_number_buffer::format_justify_left#4 = printf_schar::format_justify_left#0 -- vbum1=vbum2 
  lda format_justify_left_1
  sta printf_number_buffer.format_justify_left
  // [53] printf_number_buffer::format_zero_padding#4 = printf_schar::format_zero_padding#0 -- vbum1=vbum2 
  lda format_zero_padding_1
  sta printf_number_buffer.format_zero_padding
  // [54] printf_number_buffer::format_upper_case#4 = printf_schar::format_upper_case#0 -- vbum1=vbum2 
  lda format_upper_case_1
  sta printf_number_buffer.format_upper_case
  // [55] call printf_number_buffer
// Print using format
  // [335] phi from printf_schar::@5 to printf_number_buffer [phi:printf_schar::@5->printf_number_buffer]
  // [335] phi printf_number_buffer::format_upper_case#10 = printf_number_buffer::format_upper_case#4 [phi:printf_schar::@5->printf_number_buffer#0] -- register_copy 
  // [335] phi printf_number_buffer::putc#10 = printf_number_buffer::putc#4 [phi:printf_schar::@5->printf_number_buffer#1] -- register_copy 
  // [335] phi printf_number_buffer::format_zero_padding#10 = printf_number_buffer::format_zero_padding#4 [phi:printf_schar::@5->printf_number_buffer#2] -- register_copy 
  // [335] phi printf_number_buffer::format_justify_left#10 = printf_number_buffer::format_justify_left#4 [phi:printf_schar::@5->printf_number_buffer#3] -- register_copy 
  // [335] phi printf_number_buffer::format_min_length#10 = printf_number_buffer::format_min_length#4 [phi:printf_schar::@5->printf_number_buffer#4] -- register_copy 
  jsr printf_number_buffer
  // printf_schar::@return
  // [56] return 
  rts
  // printf_schar::@1
__b1:
  // [57] printf_schar::value#1 = - printf_schar::value#0 -- vbsyy=_neg_vbsyy 
  tya
  eor #$ff
  clc
  adc #1
  tay
  // [58] *((char *)&printf_buffer) = '-' -- _deref_pbuc1=vbuc2 
  lda #'-'
  sta printf_buffer
  jmp __b2
.segment Data
  format_min_length_1: .byte 0
.segment Data
  format_justify_left_1: .byte 0
.segment Data
  format_sign_always_1: .byte 0
.segment Data
  format_zero_padding_1: .byte 0
.segment Data
  format_upper_case_1: .byte 0
.segment Data
  format_radix_1: .byte 0
}

    // code segment
.segment Code
  // printf_uchar
// Print an unsigned char using a specific format
// void printf_lib.printf_uchar(__zp(4) void (*putc)(char), __mem() char uvalue, __mem() char format_min_length, __mem() char format_justify_left, __register(Y) char format_sign_always, __mem() char format_zero_padding, __mem() char format_upper_case, __register(A) char format_radix)
printf_uchar: {

    // constants
  .const OFFSET_STACK_PUTC = 7
  .const OFFSET_STACK_UVALUE = 6
  .const OFFSET_STACK_FORMAT_MIN_LENGTH = 5
  .const OFFSET_STACK_FORMAT_JUSTIFY_LEFT = 4
  .const OFFSET_STACK_FORMAT_SIGN_ALWAYS = 3
  .const OFFSET_STACK_FORMAT_ZERO_PADDING = 2
  .const OFFSET_STACK_FORMAT_UPPER_CASE = 1
  .const OFFSET_STACK_FORMAT_RADIX = 0

    // variables

  .label putc = 8
  .label putc_1 = 6
    // [10] printf_uchar::putc#0 = stackidx(void (*)(char),printf_uchar::OFFSET_STACK_PUTC) -- pprz1=_stackidxptr_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_PUTC,x
  sta.z putc_1
  lda STACK_BASE+OFFSET_STACK_PUTC+1,x
  sta.z putc_1+1
  // [11] printf_uchar::uvalue#0 = stackidx(char,printf_uchar::OFFSET_STACK_UVALUE) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_UVALUE,x
  sta uvalue_1
  // [12] printf_uchar::format_min_length#0 = stackidx(char,printf_uchar::OFFSET_STACK_FORMAT_MIN_LENGTH) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_MIN_LENGTH,x
  sta format_min_length_1
  // [13] printf_uchar::format_justify_left#0 = stackidx(char,printf_uchar::OFFSET_STACK_FORMAT_JUSTIFY_LEFT) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_JUSTIFY_LEFT,x
  sta format_justify_left_1
  // [14] printf_uchar::format_sign_always#0 = stackidx(char,printf_uchar::OFFSET_STACK_FORMAT_SIGN_ALWAYS) -- vbuyy=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_SIGN_ALWAYS,x
  tay
  // [15] printf_uchar::format_zero_padding#0 = stackidx(char,printf_uchar::OFFSET_STACK_FORMAT_ZERO_PADDING) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_ZERO_PADDING,x
  sta format_zero_padding_1
  // [16] printf_uchar::format_upper_case#0 = stackidx(char,printf_uchar::OFFSET_STACK_FORMAT_UPPER_CASE) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_UPPER_CASE,x
  sta format_upper_case_1
  // [17] printf_uchar::format_radix#0 = stackidx(char,printf_uchar::OFFSET_STACK_FORMAT_RADIX) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_FORMAT_RADIX,x
  // [18] if(0!=printf_uchar::format_sign_always#0) goto printf_uchar::@1 -- 0_neq_vbuyy_then_la1 
  cpy #0
  bne __b1
  // [20] phi from printf_uchar to printf_uchar::@2 [phi:printf_uchar->printf_uchar::@2]
  // [20] phi printf_uchar::$2 = 0 [phi:printf_uchar->printf_uchar::@2#0] -- vbuxx=vbuc1 
  ldx #0
  jmp __b2
  // [19] phi from printf_uchar to printf_uchar::@1 [phi:printf_uchar->printf_uchar::@1]
  // printf_uchar::@1
__b1:
  // [20] phi from printf_uchar::@1 to printf_uchar::@2 [phi:printf_uchar::@1->printf_uchar::@2]
  // [20] phi printf_uchar::$2 = '+' [phi:printf_uchar::@1->printf_uchar::@2#0] -- vbuxx=vbuc1 
  ldx #'+'
  // printf_uchar::@2
__b2:
  // [21] *((char *)&printf_buffer) = printf_uchar::$2 -- _deref_pbuc1=vbuxx 
  // Handle any sign
  stx printf_buffer
  // [22] uctoa::value#2 = printf_uchar::uvalue#0 -- vbuxx=vbum1 
  ldx uvalue_1
  // [23] uctoa::radix#1 = printf_uchar::format_radix#0
  // [24] call uctoa
// Format number into buffer
  // [306] phi from printf_uchar::@2 to uctoa [phi:printf_uchar::@2->uctoa]
  // [306] phi uctoa::value#10 = uctoa::value#2 [phi:printf_uchar::@2->uctoa#0] -- register_copy 
  // [306] phi uctoa::radix#2 = uctoa::radix#1 [phi:printf_uchar::@2->uctoa#1] -- register_copy 
  jsr uctoa
  // printf_uchar::@3
  // [25] printf_number_buffer::putc#5 = printf_uchar::putc#0
  // [26] *(&printf_number_buffer::buffer) = memcpy(*(&printf_buffer), struct printf_buffer_number, SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_PRINTF_BUFFER_NUMBER
!:
  lda printf_buffer-1,y
  sta printf_number_buffer.buffer-1,y
  dey
  bne !-
  // [27] printf_number_buffer::format_min_length#5 = printf_uchar::format_min_length#0 -- vbuxx=vbum1 
  ldx format_min_length_1
  // [28] printf_number_buffer::format_justify_left#5 = printf_uchar::format_justify_left#0 -- vbum1=vbum2 
  lda format_justify_left_1
  sta printf_number_buffer.format_justify_left
  // [29] printf_number_buffer::format_zero_padding#5 = printf_uchar::format_zero_padding#0 -- vbum1=vbum2 
  lda format_zero_padding_1
  sta printf_number_buffer.format_zero_padding
  // [30] printf_number_buffer::format_upper_case#5 = printf_uchar::format_upper_case#0 -- vbum1=vbum2 
  lda format_upper_case_1
  sta printf_number_buffer.format_upper_case
  // [31] call printf_number_buffer
// Print using format
  // [335] phi from printf_uchar::@3 to printf_number_buffer [phi:printf_uchar::@3->printf_number_buffer]
  // [335] phi printf_number_buffer::format_upper_case#10 = printf_number_buffer::format_upper_case#5 [phi:printf_uchar::@3->printf_number_buffer#0] -- register_copy 
  // [335] phi printf_number_buffer::putc#10 = printf_number_buffer::putc#5 [phi:printf_uchar::@3->printf_number_buffer#1] -- register_copy 
  // [335] phi printf_number_buffer::format_zero_padding#10 = printf_number_buffer::format_zero_padding#5 [phi:printf_uchar::@3->printf_number_buffer#2] -- register_copy 
  // [335] phi printf_number_buffer::format_justify_left#10 = printf_number_buffer::format_justify_left#5 [phi:printf_uchar::@3->printf_number_buffer#3] -- register_copy 
  // [335] phi printf_number_buffer::format_min_length#10 = printf_number_buffer::format_min_length#5 [phi:printf_uchar::@3->printf_number_buffer#4] -- register_copy 
  jsr printf_number_buffer
  // printf_uchar::@return
  // [32] return 
  rts
.segment Data
  uvalue_1: .byte 0
.segment Data
  format_min_length_1: .byte 0
.segment Data
  format_justify_left_1: .byte 0
.segment Data
  format_zero_padding_1: .byte 0
.segment Data
  format_upper_case_1: .byte 0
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

  .label putc = 6
    // [336] if(0==printf_number_buffer::format_min_length#10) goto printf_number_buffer::@1 -- 0_eq_vbuxx_then_la1 
  cpx #0
  beq __b6
  // [337] phi from printf_number_buffer to printf_number_buffer::@6 [phi:printf_number_buffer->printf_number_buffer::@6]
  // printf_number_buffer::@6
  // [338] call strlen
  // [465] phi from printf_number_buffer::@6 to strlen [phi:printf_number_buffer::@6->strlen]
  jsr strlen
  // [339] strlen::return#2 = strlen::len#2
  // printf_number_buffer::@14
  // [340] printf_number_buffer::$19 = strlen::return#2
  // [341] printf_number_buffer::len#0 = (signed char)printf_number_buffer::$19 -- vbsyy=_sbyte_vwum1 
  // There is a minimum length - work out the padding
  ldy printf_number_buffer__19
  // [342] if(0==*((char *)&printf_number_buffer::buffer)) goto printf_number_buffer::@13 -- 0_eq__deref_pbuc1_then_la1 
  lda buffer
  beq __b13
  // printf_number_buffer::@7
  // [343] printf_number_buffer::len#1 = ++ printf_number_buffer::len#0 -- vbsyy=_inc_vbsyy 
  iny
  // [344] phi from printf_number_buffer::@14 printf_number_buffer::@7 to printf_number_buffer::@13 [phi:printf_number_buffer::@14/printf_number_buffer::@7->printf_number_buffer::@13]
  // [344] phi printf_number_buffer::len#2 = printf_number_buffer::len#0 [phi:printf_number_buffer::@14/printf_number_buffer::@7->printf_number_buffer::@13#0] -- register_copy 
  // printf_number_buffer::@13
__b13:
  // [345] printf_number_buffer::padding#1 = (signed char)printf_number_buffer::format_min_length#10 - printf_number_buffer::len#2 -- vbsm1=vbsxx_minus_vbsyy 
  txa
  sty.z $ff
  sec
  sbc.z $ff
  sta padding
  // [346] if(printf_number_buffer::padding#1>=0) goto printf_number_buffer::@20 -- vbsm1_ge_0_then_la1 
  cmp #0
  bpl __b1
  // [348] phi from printf_number_buffer printf_number_buffer::@13 to printf_number_buffer::@1 [phi:printf_number_buffer/printf_number_buffer::@13->printf_number_buffer::@1]
__b6:
  // [348] phi printf_number_buffer::padding#10 = 0 [phi:printf_number_buffer/printf_number_buffer::@13->printf_number_buffer::@1#0] -- vbsm1=vbsc1 
  lda #0
  sta padding
  // [347] phi from printf_number_buffer::@13 to printf_number_buffer::@20 [phi:printf_number_buffer::@13->printf_number_buffer::@20]
  // printf_number_buffer::@20
  // [348] phi from printf_number_buffer::@20 to printf_number_buffer::@1 [phi:printf_number_buffer::@20->printf_number_buffer::@1]
  // [348] phi printf_number_buffer::padding#10 = printf_number_buffer::padding#1 [phi:printf_number_buffer::@20->printf_number_buffer::@1#0] -- register_copy 
  // printf_number_buffer::@1
__b1:
  // [349] if(0!=printf_number_buffer::format_justify_left#10) goto printf_number_buffer::@2 -- 0_neq_vbum1_then_la1 
  lda format_justify_left
  bne __b2
  // printf_number_buffer::@16
  // [350] if(0!=printf_number_buffer::format_zero_padding#10) goto printf_number_buffer::@2 -- 0_neq_vbum1_then_la1 
  lda format_zero_padding
  bne __b2
  // printf_number_buffer::@15
  // [351] if(0!=printf_number_buffer::padding#10) goto printf_number_buffer::@8 -- 0_neq_vbsm1_then_la1 
  lda padding
  cmp #0
  bne __b8
  jmp __b2
  // printf_number_buffer::@8
__b8:
  // [352] printf_padding::putc#0 = printf_number_buffer::putc#10
  // [353] printf_padding::length#0 = (char)printf_number_buffer::padding#10 -- vbum1=vbum2 
  lda padding
  sta printf_padding.length
  // [354] call printf_padding
  // [471] phi from printf_number_buffer::@8 to printf_padding [phi:printf_number_buffer::@8->printf_padding]
  // [471] phi printf_padding::putc#5 = printf_padding::putc#0 [phi:printf_number_buffer::@8->printf_padding#0] -- register_copy 
  // [471] phi printf_padding::pad#5 = ' ' [phi:printf_number_buffer::@8->printf_padding#1] -- vbum1=vbuc1 
  lda #' '
  sta printf_padding.pad
  // [471] phi printf_padding::length#4 = printf_padding::length#0 [phi:printf_number_buffer::@8->printf_padding#2] -- register_copy 
  jsr printf_padding
  // printf_number_buffer::@2
__b2:
  // [355] if(0==*((char *)&printf_number_buffer::buffer)) goto printf_number_buffer::@3 -- 0_eq__deref_pbuc1_then_la1 
  lda buffer
  beq __b3
  // printf_number_buffer::@9
  // [356] stackpush(char) = *((char *)&printf_number_buffer::buffer) -- _stackpushbyte_=_deref_pbuc1 
  pha
  // [357] callexecute *printf_number_buffer::putc#10  -- call__deref_pprz1 
  jsr icall2
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // printf_number_buffer::@3
__b3:
  // [359] if(0==printf_number_buffer::format_zero_padding#10) goto printf_number_buffer::@4 -- 0_eq_vbum1_then_la1 
  lda format_zero_padding
  beq __b4
  // printf_number_buffer::@17
  // [360] if(0!=printf_number_buffer::padding#10) goto printf_number_buffer::@10 -- 0_neq_vbsm1_then_la1 
  lda padding
  cmp #0
  bne __b10
  jmp __b4
  // printf_number_buffer::@10
__b10:
  // [361] printf_padding::putc#1 = printf_number_buffer::putc#10
  // [362] printf_padding::length#1 = (char)printf_number_buffer::padding#10 -- vbum1=vbum2 
  lda padding
  sta printf_padding.length
  // [363] call printf_padding
  // [471] phi from printf_number_buffer::@10 to printf_padding [phi:printf_number_buffer::@10->printf_padding]
  // [471] phi printf_padding::putc#5 = printf_padding::putc#1 [phi:printf_number_buffer::@10->printf_padding#0] -- register_copy 
  // [471] phi printf_padding::pad#5 = '0' [phi:printf_number_buffer::@10->printf_padding#1] -- vbum1=vbuc1 
  lda #'0'
  sta printf_padding.pad
  // [471] phi printf_padding::length#4 = printf_padding::length#1 [phi:printf_number_buffer::@10->printf_padding#2] -- register_copy 
  jsr printf_padding
  // printf_number_buffer::@4
__b4:
  // [364] if(0==printf_number_buffer::format_upper_case#10) goto printf_number_buffer::@5 -- 0_eq_vbum1_then_la1 
  lda format_upper_case
  beq __b5
  // [365] phi from printf_number_buffer::@4 to printf_number_buffer::@11 [phi:printf_number_buffer::@4->printf_number_buffer::@11]
  // printf_number_buffer::@11
  // [366] call strupr
  // [479] phi from printf_number_buffer::@11 to strupr [phi:printf_number_buffer::@11->strupr]
  jsr strupr
  // printf_number_buffer::@5
__b5:
  // [367] stackpush(void (*)(char)) = printf_number_buffer::putc#10 -- _stackpushptr_=pprz1 
  lda.z putc+1
  pha
  lda.z putc
  pha
  // [368] stackpush(const char *) = (char *)&printf_number_buffer::buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS -- _stackpushptr_=pbuc1 
  lda #>buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  pha
  lda #<buffer+OFFSET_STRUCT_PRINTF_BUFFER_NUMBER_DIGITS
  pha
  // [369] callexecute printf_str  -- call_stack_near 
  jsr printf_lib.printf_str
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [371] if(0==printf_number_buffer::format_justify_left#10) goto printf_number_buffer::@return -- 0_eq_vbum1_then_la1 
  lda format_justify_left
  beq __breturn
  // printf_number_buffer::@19
  // [372] if(0!=printf_number_buffer::format_zero_padding#10) goto printf_number_buffer::@return -- 0_neq_vbum1_then_la1 
  lda format_zero_padding
  bne __breturn
  // printf_number_buffer::@18
  // [373] if(0!=printf_number_buffer::padding#10) goto printf_number_buffer::@12 -- 0_neq_vbsm1_then_la1 
  lda padding
  cmp #0
  bne __b12
  rts
  // printf_number_buffer::@12
__b12:
  // [374] printf_padding::putc#2 = printf_number_buffer::putc#10
  // [375] printf_padding::length#2 = (char)printf_number_buffer::padding#10 -- vbum1=vbum2 
  lda padding
  sta printf_padding.length
  // [376] call printf_padding
  // [471] phi from printf_number_buffer::@12 to printf_padding [phi:printf_number_buffer::@12->printf_padding]
  // [471] phi printf_padding::putc#5 = printf_padding::putc#2 [phi:printf_number_buffer::@12->printf_padding#0] -- register_copy 
  // [471] phi printf_padding::pad#5 = ' ' [phi:printf_number_buffer::@12->printf_padding#1] -- vbum1=vbuc1 
  lda #' '
  sta printf_padding.pad
  // [471] phi printf_padding::length#4 = printf_padding::length#2 [phi:printf_number_buffer::@12->printf_padding#2] -- register_copy 
  jsr printf_padding
  // printf_number_buffer::@return
__breturn:
  // [377] return 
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
