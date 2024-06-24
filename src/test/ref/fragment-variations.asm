  // Commodore 64 PRG executable file
.file [name="fragment-variations.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests that ASM fragment variations works
// ASM fragment variations "cast" constants to different types
  // Global constants and variables

    // constants
  .label SIZEOF_UNSIGNED_LONG = 4

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label screen = $400

    // variables

  .label main__1 = 6
  .label main__0 = 6
    // [1] call mul16u
  // [10] phi from main to mul16u [phi:main->mul16u]
  // [10] phi mul16u::a#2 = $a [phi:main->mul16u#0] -- vwuz1=vwuc1 
  lda #<$a
  sta.z mul16u.a
  lda #>$a
  sta.z mul16u.a+1
  // [10] phi mul16u::b#2 = $a [phi:main->mul16u#1] -- vwuz1=vwuc1 
  lda #<$a
  sta.z mul16u.b
  lda #>$a
  sta.z mul16u.b+1
  jsr mul16u
  // [2] mul16u::return#0 = mul16u::return#2
  // main::@1
  // [3] main::$0 = mul16u::return#0
  // [4] *main::screen = main::$0 -- _deref_pduc1=vduz1 
  lda.z main__0
  sta screen
  lda.z main__0+1
  sta screen+1
  lda.z main__0+2
  sta screen+2
  lda.z main__0+3
  sta screen+3
  // [5] call mul16u
  // [10] phi from main::@1 to mul16u [phi:main::@1->mul16u]
  // [10] phi mul16u::a#2 = $3e8 [phi:main::@1->mul16u#0] -- vwuz1=vwuc1 
  lda #<$3e8
  sta.z mul16u.a
  lda #>$3e8
  sta.z mul16u.a+1
  // [10] phi mul16u::b#2 = $3e8 [phi:main::@1->mul16u#1] -- vwuz1=vwuc1 
  lda #<$3e8
  sta.z mul16u.b
  lda #>$3e8
  sta.z mul16u.b+1
  jsr mul16u
  // [6] mul16u::return#1 = mul16u::return#2
  // main::@2
  // [7] main::$1 = mul16u::return#1
  // [8] *(main::screen+1*SIZEOF_UNSIGNED_LONG) = main::$1 -- _deref_pduc1=vduz1 
  lda.z main__1
  sta screen+1*SIZEOF_UNSIGNED_LONG
  lda.z main__1+1
  sta screen+1*SIZEOF_UNSIGNED_LONG+1
  lda.z main__1+2
  sta screen+1*SIZEOF_UNSIGNED_LONG+2
  lda.z main__1+3
  sta screen+1*SIZEOF_UNSIGNED_LONG+3
  // main::@return
  // [9] return 
  rts
}

    // code segment
.segment Code
  // mul16u
// __zp(2) unsigned long mul16u(__zp(8) unsigned int b, __zp(6) unsigned int a)
mul16u: {

    // constants

    // variables

  .label a = 2
  .label b = 4
  .label mb = 6
  .label return = 6
    // [11] mul16u::mb#0 = (unsigned long)mul16u::b#2 -- vduz1=_dword_vwuz2 
  lda.z b
  sta.z mb
  lda.z b+1
  sta.z mb+1
  lda #0
  sta.z mb+2
  sta.z mb+3
  // [12] mul16u::return#2 = mul16u::mb#0 + mul16u::a#2 -- vduz1=vduz1_plus_vwuz2 
  lda.z return
  clc
  adc.z a
  sta.z return
  lda.z return+1
  adc.z a+1
  sta.z return+1
  lda.z return+2
  adc #0
  sta.z return+2
  lda.z return+3
  adc #0
  sta.z return+3
  // mul16u::@return
  // [13] return 
  rts
}

    // File Data Internal or Ignore

