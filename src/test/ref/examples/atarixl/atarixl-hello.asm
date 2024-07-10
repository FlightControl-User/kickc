  // Atari XL/XE executable XEX file with a single segment
// https://www.atarimax.com/jindroush.atari.org/afmtexe.html
.plugin "dk.camelot64.kickass.xexplugin.AtariXex"
.file [name="atarixl-hello.xex", type="bin", segments="XexFile"]
.segmentdef XexFile [segments="Program", modify="XexFormat", _RunAddr=main]
.segmentdef Program [segments="Code, Data"]
.segmentdef Code [start=$2000]
.segmentdef Data [startAfter="Code"]
    // File Comments
// Hello World for Atari XL / XE
// XEX file format https://www.atarimax.com/jindroush.atari.org/afmtexe.html
// Minimal Hello World https://atariage.com/forums/topic/229742-help-with-hello-world-in-mads/
// Display Lists atariarchives.org/mapping/appendix8.php
  // Global constants and variables

    // constants
  /// 2: High Resolution Text Mode. 8 scanlines per char, 32/40/48 chars wide.  bit 7 controls inversion or blinking, based on modes in CHACTL.
  .label MODE2 = 2
  /// 7:  Single color text in five colors. 16 scanlines per char, 16/20/24 chars wide.  the upper two bits are used to select the foreground color used by 1 bits, with 00-11 producing PF0-PF3.
  .label MODE7 = 7
  /// Load memory scan counter (LMS operation) - Load memory scan counter with new 16-bit address. Can be combined with mode instructions by OR.
  .label LMS = $40
  /// Jump and wait for Vertical Blank - suspends the display list until vertical blank and then jumps. This is usually used to terminate the display list and restart it for the next frame.
  .label JVB = $41
  /// Blank 4 lines
  .label BLANK4 = $30
  /// Blank 8 lines
  .label BLANK8 = $70
  /// Atari OS Shadow registers
  /// OS Shadow ANTIC Direct Memory Access Control ($D400)
  .label SDMCTL = $22f
  /// OS Shadow ANTIC Display List Pointer ($D402)
  .label SDLST = $230

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *SDMCTL = $21 -- _deref_pbuc1=vbuc2 
  // Enable DMA, Narrow Playfield into Shadow ANTIC Direct Memory Access Control
  lda #$21
  sta SDMCTL
  // [1] *SDLST = DISPLAY_LIST -- _deref_qbuc1=pbuc2 
  // Set Shadow ANTIC Display List Pointer
  lda #<DISPLAY_LIST
  sta SDLST
  lda #>DISPLAY_LIST
  sta SDLST+1
  // [2] phi from main main::@1 to main::@1 [phi:main/main::@1->main::@1]
__b1:
// Loop forever
  // main::@1
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  // Message to show
.encoding "ascii"
  TEXT: .text @"\$28\$25\$2c\$2c\$2f\$00atari\$00\$18\$22\$29\$34\$24emonstrates\$00\$21\$2e\$34\$29\$23\$00display\$00list"
  .byte 0
.segment Data
  // ANTIC Display List Program
  // https://en.wikipedia.org/wiki/ANTIC
  DISPLAY_LIST: .byte BLANK8, BLANK8, BLANK8, LMS|MODE7, <TEXT, >TEXT, BLANK4, MODE2, JVB, <DISPLAY_LIST, >DISPLAY_LIST

