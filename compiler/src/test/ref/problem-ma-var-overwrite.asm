  // Commodore 64 PRG executable file
.file [name="problem-ma-var-overwrite.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Demonstrates that a local __ma variable overwrites a parameter§
  // Global constants and variables

    // constants

    // variables

  .label h1 = 2
    // code segment
.segment Code
  // test
// This must be volatile because is used in an interrupt routine...
// void test(__zp(2) char *videoMem, char *colorMem, char *other)
test: {

    // constants
  .label colorMem = $d800
  .label other = $c000

    // variables

  .label diff = 4
  .label dst = 6
  .label test__1 = 4
  .label videoMem = 4
    // [8] test::dst = (char *) 0 -- pbuz1=pbuc1 
  lda #<0
  sta.z dst
  sta.z dst+1
  // [9] test::diff#1 = test::colorMem#0 - test::videoMem#0 -- vwuz1=pbuc1_minus_pbuz1 
  lda #<colorMem
  sec
  sbc.z diff
  sta.z diff
  lda #>colorMem
  sbc.z diff+1
  sta.z diff+1
  // [10] test::$1 = test::other#0 + test::diff#1 -- pbuz1=pbuc1_plus_vwuz1 
  lda.z test__1
  clc
  adc #<other
  sta.z test__1
  lda.z test__1+1
  adc #>other
  sta.z test__1+1
  // [11] test::dst = test::$1 -- pbuz1=pbuz2 
  lda.z test__1
  sta.z dst
  lda.z test__1+1
  sta.z dst+1
  // [12] *test::dst = 1 -- _deref_pbuz1=vbuc1 
  lda #1
  ldy #0
  sta (dst),y
  // asm { ldy#0 lda#1 sta(dst),y  }
  sta (dst),y
  // test::@return
  // [14] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [5] test::videoMem#0 = h1 -- pbuz1=pbuz2 
  lda.z h1
  sta.z test.videoMem
  lda.z h1+1
  sta.z test.videoMem+1
  // [6] call test
  jsr test
  // main::@return
  // [7] return 
  rts
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // __start::__init1
  // [1] h1 = (char *) 0 -- pbuz1=pbuc1 
  lda #<0
  sta.z h1
  sta.z h1+1
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call main
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

