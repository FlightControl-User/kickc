  // Commodore 64 PRG executable file
.file [name="operator-byte3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test operator BYTE3()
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

  .label du = 2
  .label ds = 6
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
  // [2] *main::SCREEN = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta SCREEN
  // [3] *(main::SCREEN+1) = 0 -- _deref_pbuc1=vbuc2 
  sta SCREEN+1
  // [4] *(main::SCREEN+2) = byte3 $13def0f1 -- _deref_pbuc1=vbuc2 
  lda #>$13def0f1>>$10
  sta SCREEN+2
  // [5] *(main::SCREEN+3) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta SCREEN+3
  // [6] *(main::SCREEN+4) = 0 -- _deref_pbuc1=vbuc2 
  sta SCREEN+4
  // [7] *(main::SCREEN+5) = 0 -- _deref_pbuc1=vbuc2 
  sta SCREEN+5
  // [8] *(main::SCREEN+6) = 0 -- _deref_pbuc1=vbuc2 
  sta SCREEN+6
  // [9] main::$4 = byte3  main::du -- vbuaa=_byte3_vduz1 
  lda.z du+3
  // [10] *(main::SCREEN+7) = main::$4 -- _deref_pbuc1=vbuaa 
  sta SCREEN+7
  // [11] main::$5 = byte3  main::ds -- vbuaa=_byte3_vdsz1 
  lda.z ds+3
  // [12] *(main::SCREEN+8) = main::$5 -- _deref_pbuc1=vbuaa 
  sta SCREEN+8
  // [13] *(main::SCREEN+9) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta SCREEN+9
  // main::@return
  // [14] return 
  rts
}

    // File Data Internal or Ignore

