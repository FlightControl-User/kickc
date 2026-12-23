  // Commodore 64 PRG executable file
.file [name="operator-byte1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test operator BYTE1()
  // Global constants and variables

    // constants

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
  .label ptr = $a
  .label ws = $c
  .label wu = $e
    // [0] main::wu = $4e20 -- vwuz1=vwuc1 
  lda #<$4e20
  sta.z wu
  lda #>$4e20
  sta.z wu+1
  // [1] main::ws = -$b1 -- vwsz1=vwsc1 
  lda #<-$b1
  sta.z ws
  lda #>-$b1
  sta.z ws+1
  // [2] main::du = $1e8480 -- vduz1=vduc1 
  lda #<$1e8480
  sta.z du
  lda #>$1e8480
  sta.z du+1
  lda #<$1e8480>>$10
  sta.z du+2
  lda #>$1e8480>>$10
  sta.z du+3
  // [3] main::ds = -$39a4f1 -- vdsz1=vdsc1 
  lda #<-$39a4f1
  sta.z ds
  lda #>-$39a4f1
  sta.z ds+1
  lda #<-$39a4f1>>$10
  sta.z ds+2
  lda #>-$39a4f1>>$10
  sta.z ds+3
  // [4] main::ptr = (char *) 0 -- pbuz1=pbuc1 
  lda #<0
  sta.z ptr
  sta.z ptr+1
  // [5] *main::SCREEN = 0 -- _deref_pbuc1=vbuc2 
  sta SCREEN
  // [6] *(main::SCREEN+1) = byte1 $179 -- _deref_pbuc1=vbuc2 
  lda #>$179
  sta SCREEN+1
  // [7] *(main::SCREEN+2) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta SCREEN+2
  // [8] *(main::SCREEN+3) = 0 -- _deref_pbuc1=vbuc2 
  sta SCREEN+3
  // [9] main::$2 = byte1  main::wu -- vbuaa=_byte1_vwuz1 
  lda.z wu+1
  // [10] *(main::SCREEN+4) = main::$2 -- _deref_pbuc1=vbuaa 
  sta SCREEN+4
  // [11] main::$3 = byte1  main::ws -- vbuaa=_byte1_vwsz1 
  lda.z ws+1
  // [12] *(main::SCREEN+5) = main::$3 -- _deref_pbuc1=vbuaa 
  sta SCREEN+5
  // [13] main::$4 = byte1  main::du -- vbuaa=_byte1_vduz1 
  lda.z du+1
  // [14] *(main::SCREEN+6) = main::$4 -- _deref_pbuc1=vbuaa 
  sta SCREEN+6
  // [15] main::$5 = byte1  main::ds -- vbuaa=_byte1_vdsz1 
  lda.z ds+1
  // [16] *(main::SCREEN+7) = main::$5 -- _deref_pbuc1=vbuaa 
  sta SCREEN+7
  // [17] main::$6 = byte1  main::ptr -- vbuaa=_byte1_pbuz1 
  lda.z ptr+1
  // [18] *(main::SCREEN+8) = main::$6 -- _deref_pbuc1=vbuaa 
  sta SCREEN+8
  // main::@return
  // [19] return 
  rts
}

    // File Data Internal or Ignore

