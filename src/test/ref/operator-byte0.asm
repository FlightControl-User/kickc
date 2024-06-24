  // Commodore 64 PRG executable file
.file [name="operator-byte0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test operator BYTE0()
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

  .label bs = 2
  .label du = 3
  .label bu = 7
  .label ws = 8
  .label wu = $a
  .label ds = $c
  .label ptr = $10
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
  // [7] *main::SCREEN = byte0 $11 -- _deref_pbuc1=vbuc2 
  lda #<$11
  sta SCREEN
  // [8] *(main::SCREEN+1) = byte0 $179 -- _deref_pbuc1=vbuc2 
  lda #<$179
  sta SCREEN+1
  // [9] main::$0 = byte0  main::bu -- vbuaa=_byte0_vbuz1 
  lda.z bu
  // [10] *(main::SCREEN+2) = main::$0 -- _deref_pbuc1=vbuaa 
  sta SCREEN+2
  // [11] main::$1 = byte0  main::bs -- vbuaa=_byte0_vbsz1 
  lda.z bs
  // [12] *(main::SCREEN+3) = main::$1 -- _deref_pbuc1=vbuaa 
  sta SCREEN+3
  // [13] main::$2 = byte0  main::wu -- vbuaa=_byte0_vwuz1 
  lda.z wu
  // [14] *(main::SCREEN+4) = main::$2 -- _deref_pbuc1=vbuaa 
  sta SCREEN+4
  // [15] main::$3 = byte0  main::ws -- vbuaa=_byte0_vwsz1 
  lda.z ws
  // [16] *(main::SCREEN+5) = main::$3 -- _deref_pbuc1=vbuaa 
  sta SCREEN+5
  // [17] main::$4 = byte0  main::du -- vbuaa=_byte0_vduz1 
  lda.z du
  // [18] *(main::SCREEN+6) = main::$4 -- _deref_pbuc1=vbuaa 
  sta SCREEN+6
  // [19] main::$5 = byte0  main::ds -- vbuaa=_byte0_vdsz1 
  lda.z ds
  // [20] *(main::SCREEN+7) = main::$5 -- _deref_pbuc1=vbuaa 
  sta SCREEN+7
  // [21] main::$6 = byte0  main::ptr -- vbuaa=_byte0_pbuz1 
  lda.z ptr
  // [22] *(main::SCREEN+8) = main::$6 -- _deref_pbuc1=vbuaa 
  sta SCREEN+8
  // main::@return
  // [23] return 
  rts
}

    // File Data Internal or Ignore

