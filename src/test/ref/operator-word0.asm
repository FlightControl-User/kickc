  // Commodore 64 PRG executable file
.file [name="operator-word0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test operator WORD0()
  // Global constants and variables

    // constants
  .label SIZEOF_UNSIGNED_INT = 2

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

  .label ds = 2
  .label ptr = 6
  .label main__1 = 8
  .label bs = $a
  .label du = $b
  .label main__2 = $f
  .label main__3 = $11
  .label bu = $13
  .label main__4 = $14
  .label main__5 = $16
  .label main__6 = $18
  .label ws = $1a
  .label wu = $1c
  .label main__0 = $1e
    // [0] main::bu = 7 -- vbuz1=vbuc1 
  lda #7
  sta.z bu
  // [1] main::bs = 7 -- vbsz1=vbsc1 
  sta.z bs
  // [2] main::wu = $4e20 -- vwuz1=vwuc1 
  lda #<$4e20
  sta.z wu
  lda #>$4e20
  sta.z wu+1
  // [3] main::ws = -$b1 -- vwsz1=vwsc1 
  lda #<-$b1
  sta.z ws
  lda #>-$b1
  sta.z ws+1
  // [4] main::du = $1e8480 -- vduz1=vduc1 
  lda #<$1e8480
  sta.z du
  lda #>$1e8480
  sta.z du+1
  lda #<$1e8480>>$10
  sta.z du+2
  lda #>$1e8480>>$10
  sta.z du+3
  // [5] main::ds = -$39a4f1 -- vdsz1=vdsc1 
  lda #<-$39a4f1
  sta.z ds
  lda #>-$39a4f1
  sta.z ds+1
  lda #<-$39a4f1>>$10
  sta.z ds+2
  lda #>-$39a4f1>>$10
  sta.z ds+3
  // [6] main::ptr = (char *) 0 -- pbuz1=pbuc1 
  lda #<0
  sta.z ptr
  sta.z ptr+1
  // [7] *main::SCREEN = word0 $11 -- _deref_pwuc1=vwuc2 
  lda #<$11&$ffff
  sta SCREEN
  lda #>$11&$ffff
  sta SCREEN+1
  // [8] *(main::SCREEN+1*SIZEOF_UNSIGNED_INT) = word0 $179 -- _deref_pwuc1=vwuc2 
  lda #<$179&$ffff
  sta SCREEN+1*SIZEOF_UNSIGNED_INT
  lda #>$179&$ffff
  sta SCREEN+1*SIZEOF_UNSIGNED_INT+1
  // [9] main::$0 = word0  main::bu -- vwuz1=_word0_vbuz2 
  lda.z bu
  sta.z main__0
  lda #0
  sta.z main__0+1
  // [10] *(main::SCREEN+2*SIZEOF_UNSIGNED_INT) = main::$0 -- _deref_pwuc1=vwuz1 
  lda.z main__0
  sta SCREEN+2*SIZEOF_UNSIGNED_INT
  lda.z main__0+1
  sta SCREEN+2*SIZEOF_UNSIGNED_INT+1
  // [11] main::$1 = word0  main::bs -- vwuz1=_word0_vbsz2 
  lda.z bs
  sta.z main__1
  ora #$7f
  bmi !+
  lda #0
!:
  sta.z main__1+1
  // [12] *(main::SCREEN+3*SIZEOF_UNSIGNED_INT) = main::$1 -- _deref_pwuc1=vwuz1 
  lda.z main__1
  sta SCREEN+3*SIZEOF_UNSIGNED_INT
  lda.z main__1+1
  sta SCREEN+3*SIZEOF_UNSIGNED_INT+1
  // [13] main::$2 = word0  main::wu -- vwuz1=_word0_vwuz2 
  lda.z wu
  sta.z main__2
  lda.z wu+1
  sta.z main__2+1
  // [14] *(main::SCREEN+4*SIZEOF_UNSIGNED_INT) = main::$2 -- _deref_pwuc1=vwuz1 
  lda.z main__2
  sta SCREEN+4*SIZEOF_UNSIGNED_INT
  lda.z main__2+1
  sta SCREEN+4*SIZEOF_UNSIGNED_INT+1
  // [15] main::$3 = word0  main::ws -- vwuz1=_word0_vwsz2 
  lda.z ws
  sta.z main__3
  lda.z ws+1
  sta.z main__3+1
  // [16] *(main::SCREEN+5*SIZEOF_UNSIGNED_INT) = main::$3 -- _deref_pwuc1=vwuz1 
  lda.z main__3
  sta SCREEN+5*SIZEOF_UNSIGNED_INT
  lda.z main__3+1
  sta SCREEN+5*SIZEOF_UNSIGNED_INT+1
  // [17] main::$4 = word0  main::du -- vwuz1=_word0_vduz2 
  lda.z du
  sta.z main__4
  lda.z du+1
  sta.z main__4+1
  // [18] *(main::SCREEN+6*SIZEOF_UNSIGNED_INT) = main::$4 -- _deref_pwuc1=vwuz1 
  lda.z main__4
  sta SCREEN+6*SIZEOF_UNSIGNED_INT
  lda.z main__4+1
  sta SCREEN+6*SIZEOF_UNSIGNED_INT+1
  // [19] main::$5 = word0  main::ds -- vwuz1=_word0_vdsz2 
  lda.z ds
  sta.z main__5
  lda.z ds+1
  sta.z main__5+1
  // [20] *(main::SCREEN+7*SIZEOF_UNSIGNED_INT) = main::$5 -- _deref_pwuc1=vwuz1 
  lda.z main__5
  sta SCREEN+7*SIZEOF_UNSIGNED_INT
  lda.z main__5+1
  sta SCREEN+7*SIZEOF_UNSIGNED_INT+1
  // [21] main::$6 = word0  main::ptr -- vwuz1=_word0_pbuz2 
  lda.z ptr
  sta.z main__6
  lda.z ptr+1
  sta.z main__6+1
  // [22] *(main::SCREEN+8*SIZEOF_UNSIGNED_INT) = main::$6 -- _deref_pwuc1=vwuz1 
  lda.z main__6
  sta SCREEN+8*SIZEOF_UNSIGNED_INT
  lda.z main__6+1
  sta SCREEN+8*SIZEOF_UNSIGNED_INT+1
  // main::@return
  // [23] return 
  rts
}

    // File Data Internal or Ignore

