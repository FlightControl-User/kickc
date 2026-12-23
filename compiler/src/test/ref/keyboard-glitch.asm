  // Commodore 64 PRG executable file
.file [name="keyboard-glitch.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Exploring keyboard glitch that finds "C" press when pressing space
// The glitch is caused by the "normal" C64 interrupt occuring just as the keyboard is read.
// Press "I" to disable interrupts (red border)
// Press "E" to enable interrupts (green border)
// Press "C" to enter pressed state (increaded BG_COLOR) - and "SPACE" to leave presssed state again.
// Holding SPACE will sometimes trigger the pressed state when normal interrupts are enabled (green border)
// but never when they are disabled (red border)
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
  .label KEY_E = $e
  .label KEY_C = $14
  .label KEY_I = $21
  .label KEY_SPACE = $3c
  .label RED = 2
  .label GREEN = 5
  .label OFFSET_STRUCT_MOS6526_CIA_PORT_B = 1
  /// $D020 Border Color
  .label BORDER_COLOR = $d020
  /// $D021 Background Color 0
  .label BG_COLOR = $d021
  /// The CIA#1: keyboard matrix, joystick #1/#2
  .label CIA1 = $dc00
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // keyboard_matrix_read
// Read a single row of the keyboard matrix
// The row ID (0-7) of the keyboard matrix row to read. See the C64 key matrix for row IDs.
// Returns the keys pressed on the row as bits according to the C64 key matrix.
// Notice: If the C64 normal interrupt is still running it will occasionally interrupt right between the read & write
// leading to erroneous readings. You must disable the normal interrupt or sei/cli around calls to the keyboard matrix reader.
// __register(A) char keyboard_matrix_read(__register(X) char rowid)
keyboard_matrix_read: {

    // constants

    // variables

    // [43] *((char *)CIA1) = keyboard_matrix_row_bitmask[keyboard_matrix_read::rowid#0] -- _deref_pbuc1=pbuc2_derefidx_vbuxx 
  lda keyboard_matrix_row_bitmask,x
  sta CIA1
  // [44] keyboard_matrix_read::return#0 = ~ *((char *)CIA1+OFFSET_STRUCT_MOS6526_CIA_PORT_B) -- vbuaa=_bnot__deref_pbuc1 
  lda CIA1+OFFSET_STRUCT_MOS6526_CIA_PORT_B
  eor #$ff
  // keyboard_matrix_read::@return
  // [45] return 
  rts
}

    // code segment
.segment Code
  // keyboard_key_pressed
// Determines whether a specific key is currently pressed by accessing the matrix directly
// The key is a keyboard code defined from the keyboard matrix by %00rrrccc, where rrr is the row ID (0-7) and ccc is the column ID (0-7)
// All keys exist as as KEY_XXX constants.
// Returns zero if the key is not pressed and a non-zero value if the key is currently pressed
// __register(A) char keyboard_key_pressed(__register(X) char key)
keyboard_key_pressed: {

    // constants

    // variables

    // [28] keyboard_key_pressed::colidx#0 = keyboard_key_pressed::key#4 & 7 -- vbuyy=vbuxx_band_vbuc1 
  txa
  and #7
  tay
  // [29] keyboard_key_pressed::rowidx#0 = keyboard_key_pressed::key#4 >> 3 -- vbuaa=vbuxx_ror_3 
  txa
  lsr
  lsr
  lsr
  // [30] keyboard_matrix_read::rowid#0 = keyboard_key_pressed::rowidx#0 -- vbuxx=vbuaa 
  tax
  // [31] call keyboard_matrix_read
  jsr keyboard_matrix_read
  // [32] keyboard_matrix_read::return#2 = keyboard_matrix_read::return#0
  // keyboard_key_pressed::@1
  // [33] keyboard_key_pressed::$2 = keyboard_matrix_read::return#2
  // [34] keyboard_key_pressed::return#0 = keyboard_key_pressed::$2 & keyboard_matrix_col_bitmask[keyboard_key_pressed::colidx#0] -- vbuaa=vbuaa_band_pbuc1_derefidx_vbuyy 
  and keyboard_matrix_col_bitmask,y
  // keyboard_key_pressed::@return
  // [35] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *BORDER_COLOR = GREEN -- _deref_pbuc1=vbuc2 
  lda #GREEN
  sta BORDER_COLOR
  // [1] phi from main main::@1 to main::@1 [phi:main/main::@1->main::@1]
  // main::@1
__b1:
  // [2] call menu
  // [3] phi from main::@1 to menu [phi:main::@1->menu]
  jsr menu
  jmp __b1
}

    // code segment
.segment Code
  // menu
// void menu()
menu: {

    // constants

    // variables

    // [4] phi from menu menu::@4 to menu::@1 [phi:menu/menu::@4->menu::@1]
  // menu::@1
__b1:
  // [5] call keyboard_key_pressed
  // [27] phi from menu::@1 to keyboard_key_pressed [phi:menu::@1->keyboard_key_pressed]
  // [27] phi keyboard_key_pressed::key#4 = KEY_C [phi:menu::@1->keyboard_key_pressed#0] -- vbuxx=vbuc1 
  ldx #KEY_C
  jsr keyboard_key_pressed
  // [6] keyboard_key_pressed::return#2 = keyboard_key_pressed::return#0
  // menu::@8
  // [7] menu::$0 = keyboard_key_pressed::return#2
  // [8] if(menu::$0==0) goto menu::@2 -- vbuaa_eq_0_then_la1 
  cmp #0
  beq __b2
  // [9] phi from menu::@8 to menu::@5 [phi:menu::@8->menu::@5]
  // menu::@5
  // [10] call pressed
  jsr pressed
  // menu::@return
  // [11] return 
  rts
  // [12] phi from menu::@8 to menu::@2 [phi:menu::@8->menu::@2]
  // menu::@2
__b2:
  // [13] call keyboard_key_pressed
  // [27] phi from menu::@2 to keyboard_key_pressed [phi:menu::@2->keyboard_key_pressed]
  // [27] phi keyboard_key_pressed::key#4 = KEY_I [phi:menu::@2->keyboard_key_pressed#0] -- vbuxx=vbuc1 
  ldx #KEY_I
  jsr keyboard_key_pressed
  // [14] keyboard_key_pressed::return#3 = keyboard_key_pressed::return#0
  // menu::@9
  // [15] menu::$4 = keyboard_key_pressed::return#3
  // [16] if(menu::$4==0) goto menu::@3 -- vbuaa_eq_0_then_la1 
  cmp #0
  beq __b3
  // menu::@6
  // [17] *BORDER_COLOR = RED -- _deref_pbuc1=vbuc2 
  lda #RED
  sta BORDER_COLOR
  // asm { sei  }
  sei
  rts
  // [19] phi from menu::@9 to menu::@3 [phi:menu::@9->menu::@3]
  // menu::@3
__b3:
  // [20] call keyboard_key_pressed
  // [27] phi from menu::@3 to keyboard_key_pressed [phi:menu::@3->keyboard_key_pressed]
  // [27] phi keyboard_key_pressed::key#4 = KEY_E [phi:menu::@3->keyboard_key_pressed#0] -- vbuxx=vbuc1 
  ldx #KEY_E
  jsr keyboard_key_pressed
  // [21] keyboard_key_pressed::return#4 = keyboard_key_pressed::return#0
  // menu::@10
  // [22] menu::$7 = keyboard_key_pressed::return#4
  // [23] if(menu::$7==0) goto menu::@4 -- vbuaa_eq_0_then_la1 
  cmp #0
  beq __b4
  // menu::@7
  // [24] *BORDER_COLOR = GREEN -- _deref_pbuc1=vbuc2 
  lda #GREEN
  sta BORDER_COLOR
  // asm { cli  }
  cli
  rts
  // menu::@4
__b4:
  // [26] *SCREEN = ++ *SCREEN -- _deref_pbuc1=_inc__deref_pbuc1 
  inc SCREEN
  jmp __b1
}

    // code segment
.segment Code
  // pressed
// void pressed()
pressed: {

    // constants

    // variables

    // [36] *BG_COLOR = ++ *BG_COLOR -- _deref_pbuc1=_inc__deref_pbuc1 
  inc BG_COLOR
  // [37] phi from pressed pressed::@2 to pressed::@1 [phi:pressed/pressed::@2->pressed::@1]
  // pressed::@1
__b1:
  // [38] call keyboard_key_pressed
  // [27] phi from pressed::@1 to keyboard_key_pressed [phi:pressed::@1->keyboard_key_pressed]
  // [27] phi keyboard_key_pressed::key#4 = KEY_SPACE [phi:pressed::@1->keyboard_key_pressed#0] -- vbuxx=vbuc1 
  ldx #KEY_SPACE
  jsr keyboard_key_pressed
  // [39] keyboard_key_pressed::return#10 = keyboard_key_pressed::return#0
  // pressed::@2
  // [40] pressed::$1 = keyboard_key_pressed::return#10
  // [41] if(pressed::$1!=0) goto pressed::@return -- vbuaa_neq_0_then_la1 
  cmp #0
  bne __breturn
  jmp __b1
  // pressed::@return
__breturn:
  // [42] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  // Keyboard row bitmask as expected by CIA#1 Port A when reading a specific keyboard matrix row (rows are numbered 0-7)
  keyboard_matrix_row_bitmask: .byte $fe, $fd, $fb, $f7, $ef, $df, $bf, $7f
.segment Data
  // Keyboard matrix column bitmasks for a specific keybooard matrix column when reading the keyboard. (columns are numbered 0-7)
  keyboard_matrix_col_bitmask: .byte 1, 2, 4, 8, $10, $20, $40, $80

