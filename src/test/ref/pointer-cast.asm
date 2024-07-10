  // Commodore 64 PRG executable file
.file [name="pointer-cast.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests casting pointer types to other pointer types
  // Global constants and variables

    // constants
  .label SIZEOF_UNSIGNED_INT = 2
  .label SIZEOF_INT = 2
  .label ub = $29
  .label sb = -$29
  .label uw = $3000
  .label sw = -$3000
  .label ub_screen = $400
  .label sb_screen = $428
  .label uw_screen = $450
  .label sw_screen = $478

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *ub_screen = ub -- _deref_pbuc1=vbuc2 
  lda #ub
  sta ub_screen
  // [1] *((signed char *)ub_screen+1) = sb -- _deref_pbsc1=vbsc2 
  lda #sb
  sta ub_screen+1
  // [2] *((unsigned int *)ub_screen+1*SIZEOF_UNSIGNED_INT) = uw -- _deref_pwuc1=vwuc2 
  lda #<uw
  sta ub_screen+1*SIZEOF_UNSIGNED_INT
  lda #>uw
  sta ub_screen+1*SIZEOF_UNSIGNED_INT+1
  // [3] *((int *)ub_screen+2*SIZEOF_INT) = sw -- _deref_pwsc1=vwsc2 
  lda #<sw
  sta ub_screen+2*SIZEOF_INT
  lda #>sw
  sta ub_screen+2*SIZEOF_INT+1
  // [4] *((char *)sb_screen) = ub -- _deref_pbuc1=vbuc2 
  lda #ub
  sta sb_screen
  // [5] *(sb_screen+1) = sb -- _deref_pbsc1=vbsc2 
  lda #sb
  sta sb_screen+1
  // [6] *((unsigned int *)sb_screen+1*SIZEOF_UNSIGNED_INT) = uw -- _deref_pwuc1=vwuc2 
  lda #<uw
  sta sb_screen+1*SIZEOF_UNSIGNED_INT
  lda #>uw
  sta sb_screen+1*SIZEOF_UNSIGNED_INT+1
  // [7] *((int *)sb_screen+2*SIZEOF_INT) = sw -- _deref_pwsc1=vwsc2 
  lda #<sw
  sta sb_screen+2*SIZEOF_INT
  lda #>sw
  sta sb_screen+2*SIZEOF_INT+1
  // [8] *((char *)uw_screen) = ub -- _deref_pbuc1=vbuc2 
  lda #ub
  sta uw_screen
  // [9] *((signed char *)uw_screen+1) = sb -- _deref_pbsc1=vbsc2 
  lda #sb
  sta uw_screen+1
  // [10] *(uw_screen+1*SIZEOF_UNSIGNED_INT) = uw -- _deref_pwuc1=vwuc2 
  lda #<uw
  sta uw_screen+1*SIZEOF_UNSIGNED_INT
  lda #>uw
  sta uw_screen+1*SIZEOF_UNSIGNED_INT+1
  // [11] *((int *)uw_screen+2*SIZEOF_INT) = sw -- _deref_pwsc1=vwsc2 
  lda #<sw
  sta uw_screen+2*SIZEOF_INT
  lda #>sw
  sta uw_screen+2*SIZEOF_INT+1
  // [12] *((char *)sw_screen) = ub -- _deref_pbuc1=vbuc2 
  lda #ub
  sta sw_screen
  // [13] *((signed char *)sw_screen+1) = sb -- _deref_pbsc1=vbsc2 
  lda #sb
  sta sw_screen+1
  // [14] *((unsigned int *)sw_screen+1*SIZEOF_UNSIGNED_INT) = uw -- _deref_pwuc1=vwuc2 
  lda #<uw
  sta sw_screen+1*SIZEOF_UNSIGNED_INT
  lda #>uw
  sta sw_screen+1*SIZEOF_UNSIGNED_INT+1
  // [15] *(sw_screen+2*SIZEOF_INT) = sw -- _deref_pwsc1=vwsc2 
  lda #<sw
  sta sw_screen+2*SIZEOF_INT
  lda #>sw
  sta sw_screen+2*SIZEOF_INT+1
  // main::@return
  // [16] return 
  rts
}

    // File Data Internal or Ignore

