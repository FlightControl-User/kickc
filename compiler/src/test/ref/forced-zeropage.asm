  // Commodore 64 PRG executable file
.file [name="forced-zeropage.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test some forced zeropage access
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label main__1 = 2
  .label u = 4
    // [0] main::u#1 = *((unsigned int *) 160) - $22b -- vwuz1=_deref_pwuc1_minus_vwuc2 
  sec
  lda.z $a0
  sbc #<$22b
  sta.z u
  lda.z $a0+1
  sbc #>$22b
  sta.z u+1
  // [1] *((unsigned int *) 1024) = main::u#1 -- _deref_pwuc1=vwuz1 
  lda.z u
  sta $400
  lda.z u+1
  sta $400+1
  // [2] main::$1 = *((char **) 209) + $d400 -- pbuz1=_deref_qbuc1_plus_vwuc2 
  clc
  lda.z $d1
  adc #<$d400
  sta.z main__1
  lda.z $d1+1
  adc #>$d400
  sta.z main__1+1
  // [3] *((char **) 243) = main::$1 -- _deref_qbuc1=pbuz1 
  lda.z main__1
  sta.z $f3
  lda.z main__1+1
  sta.z $f3+1
  // main::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

