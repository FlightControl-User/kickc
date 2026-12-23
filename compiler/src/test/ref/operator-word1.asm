  // Commodore 64 PRG executable file
.file [name="operator-word1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test operator WORD1()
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
  .label du = 6
  .label main__4 = $a
  .label main__5 = $c
    // [0] main::du = $1e8480 -- vduz1=vduc1 
  lda #<$1e8480
  sta.z du
  lda #>$1e8480
  sta.z du+1
  lda #<$1e8480>>$10
  sta.z du+2
  lda #>$1e8480>>$10
  sta.z du+3
  // [1] main::ds = -$39a4f1 -- vdsz1=vdsc1 
  lda #<-$39a4f1
  sta.z ds
  lda #>-$39a4f1
  sta.z ds+1
  lda #<-$39a4f1>>$10
  sta.z ds+2
  lda #>-$39a4f1>>$10
  sta.z ds+3
  // [2] *main::SCREEN = 0 -- _deref_pwuc1=vwuc2 
  lda #<0
  sta SCREEN
  sta SCREEN+1
  // [3] *(main::SCREEN+1*SIZEOF_UNSIGNED_INT) = 0 -- _deref_pwuc1=vwuc2 
  sta SCREEN+1*SIZEOF_UNSIGNED_INT
  sta SCREEN+1*SIZEOF_UNSIGNED_INT+1
  // [4] *(main::SCREEN+2*SIZEOF_UNSIGNED_INT) = 0 -- _deref_pwuc1=vwuc2 
  sta SCREEN+2*SIZEOF_UNSIGNED_INT
  sta SCREEN+2*SIZEOF_UNSIGNED_INT+1
  // [5] *(main::SCREEN+3*SIZEOF_UNSIGNED_INT) = 0 -- _deref_pwuc1=vwuc2 
  sta SCREEN+3*SIZEOF_UNSIGNED_INT
  sta SCREEN+3*SIZEOF_UNSIGNED_INT+1
  // [6] *(main::SCREEN+4*SIZEOF_UNSIGNED_INT) = 0 -- _deref_pwuc1=vwuc2 
  sta SCREEN+4*SIZEOF_UNSIGNED_INT
  sta SCREEN+4*SIZEOF_UNSIGNED_INT+1
  // [7] *(main::SCREEN+5*SIZEOF_UNSIGNED_INT) = 0 -- _deref_pwuc1=vwuc2 
  sta SCREEN+5*SIZEOF_UNSIGNED_INT
  sta SCREEN+5*SIZEOF_UNSIGNED_INT+1
  // [8] main::$4 = word1  main::du -- vwuz1=_word1_vduz2 
  lda.z du+2
  sta.z main__4
  lda.z du+3
  sta.z main__4+1
  // [9] *(main::SCREEN+6*SIZEOF_UNSIGNED_INT) = main::$4 -- _deref_pwuc1=vwuz1 
  lda.z main__4
  sta SCREEN+6*SIZEOF_UNSIGNED_INT
  lda.z main__4+1
  sta SCREEN+6*SIZEOF_UNSIGNED_INT+1
  // [10] main::$5 = word1  main::ds -- vwuz1=_word1_vdsz2 
  lda.z ds+2
  sta.z main__5
  lda.z ds+3
  sta.z main__5+1
  // [11] *(main::SCREEN+7*SIZEOF_UNSIGNED_INT) = main::$5 -- _deref_pwuc1=vwuz1 
  lda.z main__5
  sta SCREEN+7*SIZEOF_UNSIGNED_INT
  lda.z main__5+1
  sta SCREEN+7*SIZEOF_UNSIGNED_INT+1
  // [12] *(main::SCREEN+8*SIZEOF_UNSIGNED_INT) = 0 -- _deref_pwuc1=vwuc2 
  lda #<0
  sta SCREEN+8*SIZEOF_UNSIGNED_INT
  sta SCREEN+8*SIZEOF_UNSIGNED_INT+1
  // main::@return
  // [13] return 
  rts
}

    // File Data Internal or Ignore

