  // Commodore 64 PRG executable file
.file [name="test-keyboard-space.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test keyboard input - test the space bar
/// @file
/// Simple Keyboard Input Library
///
/// C64 Keyboard Matrix Reference - from http://codebase64.org/doku.php?id=base:reading_the_keyboard
/// Keyboard Codes are %00rrrccc, where rrr is the row ID (0-7) and ccc is the column ID (0-7)
/// +----+----------------------+-------------------------------------------------------------------------------------------------------+
/// |    | Write                |                                Read $dc01 (C64 screen code in parenthesis):                              |
/// |row:| $dc00: row bits      +------------+------------+------------+------------+------------+------------+------------+------------+
/// |    |                      |   BIT 7    |   BIT 6    |   BIT 5    |   BIT 4    |   BIT 3    |   BIT 2    |   BIT 1    |   BIT 0    |
/// +----+----------------------+------------+------------+------------+------------+------------+------------+------------+------------+
/// |0.  | #%11111110 (254/$fe) | DOWN  ($  )|   F5  ($  )|   F3  ($  )|   F1  ($  )|   F7  ($  )| RIGHT ($  )| RETURN($  )|DELETE ($  )|
/// |1.  | #%11111101 (253/$fd) |LEFT-SH($  )|   e   ($05)|   s   ($13)|   z   ($1a)|   4   ($34)|   a   ($01)|   w   ($17)|   3   ($33)|
/// |2.  | #%11111011 (251/$fb) |   x   ($18)|   t   ($14)|   f   ($06)|   c   ($03)|   6   ($36)|   d   ($04)|   r   ($12)|   5   ($35)|
/// |3.  | #%11110111 (247/$f7) |   v   ($16)|   u   ($15)|   h   ($08)|   b   ($02)|   8   ($38)|   g   ($07)|   y   ($19)|   7   ($37)|
/// |4.  | #%11101111 (239/$ef) |   n   ($0e)|   o   ($0f)|   k   ($0b)|   m   ($0d)|   0   ($30)|   j   ($0a)|   i   ($09)|   9   ($39)|
/// |5.  | #%11011111 (223/$df) |   ,   ($2c)|   @   ($00)|   :   ($3a)|   .   ($2e)|   -   ($2d)|   l   ($0c)|   p   ($10)|   +   ($2b)|
/// |6.  | #%10111111 (191/$bf) |   /   ($2f)|   ^   ($1e)|   =   ($3d)|RGHT-SH($  )|  HOME ($  )|   ;   ($3b)|   *   ($2a)|   £   ($1c)|
/// |7.  | #%01111111 (127/$7f) | STOP  ($  )|   q   ($11)|COMMODR($  )| SPACE ($20)|   2   ($32)|CONTROL($  )|  <-   ($1f)|   1   ($31)|
/// +----+----------------------+------------+------------+------------+------------+------------+------------+------------+------------+
  // Global constants and variables

    // constants
  .label KEY_SPACE = $3c
  .label GREEN = 5
  .label BLUE = 6
  .label OFFSET_STRUCT_MOS6526_CIA_PORT_A_DDR = 2
  .label OFFSET_STRUCT_MOS6526_CIA_PORT_B_DDR = 3
  .label OFFSET_STRUCT_MOS6526_CIA_PORT_B = 1
  /// $D012 RASTER Raster counter
  .label RASTER = $d012
  /// $D021 Background Color 0
  .label BG_COLOR = $d021
  /// The CIA#1: keyboard matrix, joystick #1/#2
  .label CIA1 = $dc00

    // variables

    // code segment
.segment Code
  // keyboard_init
// Initialize keyboard reading by setting CIA#1 Data Direction Registers
// void keyboard_init()
keyboard_init: {

    // constants

    // variables

    // [10] *((char *)CIA1+OFFSET_STRUCT_MOS6526_CIA_PORT_A_DDR) = $ff -- _deref_pbuc1=vbuc2 
  // Keyboard Matrix Columns Write Mode
  lda #$ff
  sta CIA1+OFFSET_STRUCT_MOS6526_CIA_PORT_A_DDR
  // [11] *((char *)CIA1+OFFSET_STRUCT_MOS6526_CIA_PORT_B_DDR) = 0 -- _deref_pbuc1=vbuc2 
  // Keyboard Matrix Columns Read Mode
  lda #0
  sta CIA1+OFFSET_STRUCT_MOS6526_CIA_PORT_B_DDR
  // keyboard_init::@return
  // [12] return 
  rts
}

    // code segment
.segment Code
  // keyboard_matrix_read
// Read a single row of the keyboard matrix
// The row ID (0-7) of the keyboard matrix row to read. See the C64 key matrix for row IDs.
// Returns the keys pressed on the row as bits according to the C64 key matrix.
// Notice: If the C64 normal interrupt is still running it will occasionally interrupt right between the read & write
// leading to erroneous readings. You must disable the normal interrupt or sei/cli around calls to the keyboard matrix reader.
// __register(A) char keyboard_matrix_read(char rowid)
keyboard_matrix_read: {

    // constants

    // variables

    // [19] *((char *)CIA1) = *(keyboard_matrix_row_bitmask+keyboard_key_pressed::rowidx#0) -- _deref_pbuc1=_deref_pbuc2 
  lda keyboard_matrix_row_bitmask+keyboard_key_pressed.rowidx
  sta CIA1
  // [20] keyboard_matrix_read::return#0 = ~ *((char *)CIA1+OFFSET_STRUCT_MOS6526_CIA_PORT_B) -- vbuaa=_bnot__deref_pbuc1 
  lda CIA1+OFFSET_STRUCT_MOS6526_CIA_PORT_B
  eor #$ff
  // keyboard_matrix_read::@return
  // [21] return 
  rts
}

    // code segment
.segment Code
  // keyboard_key_pressed
// Determines whether a specific key is currently pressed by accessing the matrix directly
// The key is a keyboard code defined from the keyboard matrix by %00rrrccc, where rrr is the row ID (0-7) and ccc is the column ID (0-7)
// All keys exist as as KEY_XXX constants.
// Returns zero if the key is not pressed and a non-zero value if the key is currently pressed
// __register(A) char keyboard_key_pressed(char key)
keyboard_key_pressed: {

    // constants
  .const colidx = KEY_SPACE&7
  .label rowidx = KEY_SPACE>>3

    // variables

    // [14] call keyboard_matrix_read
  jsr keyboard_matrix_read
  // [15] keyboard_matrix_read::return#2 = keyboard_matrix_read::return#0
  // keyboard_key_pressed::@1
  // [16] keyboard_key_pressed::$2 = keyboard_matrix_read::return#2
  // [17] keyboard_key_pressed::return#0 = keyboard_key_pressed::$2 & *(keyboard_matrix_col_bitmask+keyboard_key_pressed::colidx#0) -- vbuaa=vbuaa_band__deref_pbuc1 
  and keyboard_matrix_col_bitmask+colidx
  // keyboard_key_pressed::@return
  // [18] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call keyboard_init
  jsr keyboard_init
  // main::@1
__b1:
  // [2] if(*RASTER!=$ff) goto main::@1 -- _deref_pbuc1_neq_vbuc2_then_la1 
  lda #$ff
  cmp RASTER
  bne __b1
  // [3] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [4] call keyboard_key_pressed
  // [13] phi from main::@2 to keyboard_key_pressed [phi:main::@2->keyboard_key_pressed]
  jsr keyboard_key_pressed
  // [5] keyboard_key_pressed::return#2 = keyboard_key_pressed::return#0
  // main::@5
  // [6] main::$2 = keyboard_key_pressed::return#2
  // [7] if(main::$2!=0) goto main::@4 -- vbuaa_neq_0_then_la1 
  cmp #0
  bne __b4
  // main::@3
  // [8] *BG_COLOR = BLUE -- _deref_pbuc1=vbuc2 
  lda #BLUE
  sta BG_COLOR
  jmp __b1
  // main::@4
__b4:
  // [9] *BG_COLOR = GREEN -- _deref_pbuc1=vbuc2 
  lda #GREEN
  sta BG_COLOR
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  // Keyboard row bitmask as expected by CIA#1 Port A when reading a specific keyboard matrix row (rows are numbered 0-7)
  keyboard_matrix_row_bitmask: .byte $fe, $fd, $fb, $f7, $ef, $df, $bf, $7f
.segment Data
  // Keyboard matrix column bitmasks for a specific keybooard matrix column when reading the keyboard. (columns are numbered 0-7)
  keyboard_matrix_col_bitmask: .byte 1, 2, 4, 8, $10, $20, $40, $80

