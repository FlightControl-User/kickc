  // Commodore 64 PRG executable file
.file [name="test-keyboard.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test keyboard input - in the keyboard matrix and mapping screen codes to key codes
  // Global constants and variables

    // constants
  .label KEY_3 = 8
  .label KEY_W = 9
  .label KEY_A = $a
  .label KEY_4 = $b
  .label KEY_Z = $c
  .label KEY_S = $d
  .label KEY_E = $e
  .label KEY_5 = $10
  .label KEY_R = $11
  .label KEY_D = $12
  .label KEY_6 = $13
  .label KEY_C = $14
  .label KEY_F = $15
  .label KEY_T = $16
  .label KEY_X = $17
  .label KEY_7 = $18
  .label KEY_Y = $19
  .label KEY_G = $1a
  .label KEY_8 = $1b
  .label KEY_B = $1c
  .label KEY_H = $1d
  .label KEY_U = $1e
  .label KEY_V = $1f
  .label KEY_9 = $20
  .label KEY_I = $21
  .label KEY_J = $22
  .label KEY_0 = $23
  .label KEY_M = $24
  .label KEY_K = $25
  .label KEY_O = $26
  .label KEY_N = $27
  .label KEY_PLUS = $28
  .label KEY_P = $29
  .label KEY_L = $2a
  .label KEY_MINUS = $2b
  .label KEY_DOT = $2c
  .label KEY_COLON = $2d
  .label KEY_AT = $2e
  .label KEY_COMMA = $2f
  .label KEY_POUND = $30
  .label KEY_ASTERISK = $31
  .label KEY_SEMICOLON = $32
  .label KEY_EQUALS = $35
  .label KEY_ARROW_UP = $36
  .label KEY_SLASH = $37
  .label KEY_1 = $38
  .label KEY_ARROW_LEFT = $39
  .label KEY_2 = $3b
  .label KEY_SPACE = $3c
  .label KEY_Q = $3e
  .label OFFSET_STRUCT_MOS6526_CIA_PORT_A_DDR = 2
  .label OFFSET_STRUCT_MOS6526_CIA_PORT_B_DDR = 3
  .label OFFSET_STRUCT_MOS6526_CIA_PORT_B = 1
  /// $D012 RASTER Raster counter
  .label RASTER = $d012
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

    // [45] *((char *)CIA1+OFFSET_STRUCT_MOS6526_CIA_PORT_A_DDR) = $ff -- _deref_pbuc1=vbuc2 
  // Keyboard Matrix Columns Write Mode
  lda #$ff
  sta CIA1+OFFSET_STRUCT_MOS6526_CIA_PORT_A_DDR
  // [46] *((char *)CIA1+OFFSET_STRUCT_MOS6526_CIA_PORT_B_DDR) = 0 -- _deref_pbuc1=vbuc2 
  // Keyboard Matrix Columns Read Mode
  lda #0
  sta CIA1+OFFSET_STRUCT_MOS6526_CIA_PORT_B_DDR
  // keyboard_init::@return
  // [47] return 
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
// __register(A) char keyboard_matrix_read(__register(X) char rowid)
keyboard_matrix_read: {

    // constants

    // variables

    // [49] *((char *)CIA1) = keyboard_matrix_row_bitmask[keyboard_matrix_read::rowid#2] -- _deref_pbuc1=pbuc2_derefidx_vbuxx 
  lda keyboard_matrix_row_bitmask,x
  sta CIA1
  // [50] keyboard_matrix_read::return#0 = ~ *((char *)CIA1+OFFSET_STRUCT_MOS6526_CIA_PORT_B) -- vbuaa=_bnot__deref_pbuc1 
  lda CIA1+OFFSET_STRUCT_MOS6526_CIA_PORT_B
  eor #$ff
  // keyboard_matrix_read::@return
  // [51] return 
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

    // [54] keyboard_key_pressed::colidx#0 = keyboard_key_pressed::key#0 & 7 -- vbuyy=vbuxx_band_vbuc1 
  txa
  and #7
  tay
  // [55] keyboard_key_pressed::rowidx#0 = keyboard_key_pressed::key#0 >> 3 -- vbuaa=vbuxx_ror_3 
  txa
  lsr
  lsr
  lsr
  // [56] keyboard_matrix_read::rowid#0 = keyboard_key_pressed::rowidx#0 -- vbuxx=vbuaa 
  tax
  // [57] call keyboard_matrix_read
  // [48] phi from keyboard_key_pressed to keyboard_matrix_read [phi:keyboard_key_pressed->keyboard_matrix_read]
  // [48] phi keyboard_matrix_read::rowid#2 = keyboard_matrix_read::rowid#0 [phi:keyboard_key_pressed->keyboard_matrix_read#0] -- register_copy 
  jsr keyboard_matrix_read
  // [58] keyboard_matrix_read::return#2 = keyboard_matrix_read::return#0
  // keyboard_key_pressed::@1
  // [59] keyboard_key_pressed::$2 = keyboard_matrix_read::return#2
  // [60] keyboard_key_pressed::return#0 = keyboard_key_pressed::$2 & keyboard_matrix_col_bitmask[keyboard_key_pressed::colidx#0] -- vbuaa=vbuaa_band_pbuc1_derefidx_vbuyy 
  and keyboard_matrix_col_bitmask,y
  // keyboard_key_pressed::@return
  // [61] return 
  rts
}

    // code segment
.segment Code
  // keyboard_get_keycode
// Get the keycode corresponding to a specific screen code character
// ch is the character to get the key code for ($00-$3f)
// Returns the key code corresponding to the passed character. Only characters with a non-shifted key are handled.
// If there is no non-shifted key representing the char $3f is returned (representing RUN/STOP) .
// __register(A) char keyboard_get_keycode(__register(X) char ch)
keyboard_get_keycode: {

    // constants

    // variables

    // [52] keyboard_get_keycode::return#0 = keyboard_char_keycodes[keyboard_get_keycode::ch#0] -- vbuaa=pbuc1_derefidx_vbuxx 
  lda keyboard_char_keycodes,x
  // keyboard_get_keycode::@return
  // [53] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label ch = 2
  .label i = 3
  .label row = 4
  .label sc = 5
  .label screen = 7
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::sc#2 = (char *) 1024 [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z sc
  lda #>$400
  sta.z sc+1
// Clear screen
  // main::@1
__b1:
  // [2] if(main::sc#2<$400+$3e8) goto main::@2 -- pbuz1_lt_vwuc1_then_la1 
  lda.z sc+1
  cmp #>$400+$3e8
  bcs !__b2+
  jmp __b2
!__b2:
  bne !+
  lda.z sc
  cmp #<$400+$3e8
  bcs !__b2+
  jmp __b2
!__b2:
!:
  // [3] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
  // main::@3
  // [4] call keyboard_init
  // Init keyboard
  jsr keyboard_init
  // main::@4
__b4:
  // [5] if(*RASTER!=$ff) goto main::@4 -- _deref_pbuc1_neq_vbuc2_then_la1 
  lda #$ff
  cmp RASTER
  bne __b4
  // [6] phi from main::@4 to main::@5 [phi:main::@4->main::@5]
  // [6] phi main::screen#13 = (char *) 1024 [phi:main::@4->main::@5#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [6] phi main::row#2 = 0 [phi:main::@4->main::@5#1] -- vbuz1=vbuc1 
  lda #0
  sta.z row
// Read & print keyboard matrix
  // [6] phi from main::@10 to main::@5 [phi:main::@10->main::@5]
  // [6] phi main::screen#13 = main::screen#1 [phi:main::@10->main::@5#0] -- register_copy 
  // [6] phi main::row#2 = main::row#1 [phi:main::@10->main::@5#1] -- register_copy 
  // main::@5
__b5:
  // [7] keyboard_matrix_read::rowid#1 = main::row#2 -- vbuxx=vbuz1 
  ldx.z row
  // [8] call keyboard_matrix_read
  // [48] phi from main::@5 to keyboard_matrix_read [phi:main::@5->keyboard_matrix_read]
  // [48] phi keyboard_matrix_read::rowid#2 = keyboard_matrix_read::rowid#1 [phi:main::@5->keyboard_matrix_read#0] -- register_copy 
  jsr keyboard_matrix_read
  // [9] keyboard_matrix_read::return#3 = keyboard_matrix_read::return#0
  // main::@17
  // [10] main::row_pressed_bits#0 = keyboard_matrix_read::return#3 -- vbuxx=vbuaa 
  tax
  // [11] phi from main::@17 to main::@6 [phi:main::@17->main::@6]
  // [11] phi main::col#2 = 0 [phi:main::@17->main::@6#0] -- vbuyy=vbuc1 
  ldy #0
  // [11] phi main::row_pressed_bits#2 = main::row_pressed_bits#0 [phi:main::@17->main::@6#1] -- register_copy 
  // [11] phi from main::@8 to main::@6 [phi:main::@8->main::@6]
  // [11] phi main::col#2 = main::col#1 [phi:main::@8->main::@6#0] -- register_copy 
  // [11] phi main::row_pressed_bits#2 = main::row_pressed_bits#1 [phi:main::@8->main::@6#1] -- register_copy 
  // main::@6
__b6:
  // [12] main::$4 = main::row_pressed_bits#2 & $80 -- vbuaa=vbuxx_band_vbuc1 
  txa
  and #$80
  // [13] if(main::$4!=0) goto main::@7 -- vbuaa_neq_0_then_la1 
  cmp #0
  bne __b7
  // main::@9
  // [14] main::screen#13[main::col#2] = '0' -- pbuz1_derefidx_vbuyy=vbuc1 
  lda #'0'
  sta (screen),y
  // main::@8
__b8:
  // [15] main::row_pressed_bits#1 = main::row_pressed_bits#2 << 1 -- vbuxx=vbuxx_rol_1 
  txa
  asl
  tax
  // [16] main::col#1 = ++ main::col#2 -- vbuyy=_inc_vbuyy 
  iny
  // [17] if(main::col#1!=8) goto main::@6 -- vbuyy_neq_vbuc1_then_la1 
  cpy #8
  bne __b6
  // main::@10
  // [18] main::screen#1 = main::screen#13 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z screen
  sta.z screen
  bcc !+
  inc.z screen+1
!:
  // [19] main::row#1 = ++ main::row#2 -- vbuz1=_inc_vbuz1 
  inc.z row
  // [20] if(main::row#1!=8) goto main::@5 -- vbuz1_neq_vbuc1_then_la1 
  lda #8
  cmp.z row
  bne __b5
  // main::@11
  // [21] main::screen#2 = main::screen#1 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z screen
  sta.z screen
  bcc !+
  inc.z screen+1
!:
  // [22] phi from main::@11 to main::@12 [phi:main::@11->main::@12]
  // [22] phi main::i#3 = 0 [phi:main::@11->main::@12#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // [22] phi main::ch#2 = 0 [phi:main::@11->main::@12#1] -- vbuz1=vbuc1 
  sta.z ch
  // [22] phi from main::@13 to main::@12 [phi:main::@13->main::@12]
  // [22] phi main::i#3 = main::i#6 [phi:main::@13->main::@12#0] -- register_copy 
  // [22] phi main::ch#2 = main::ch#1 [phi:main::@13->main::@12#1] -- register_copy 
  // main::@12
__b12:
  // [23] keyboard_get_keycode::ch#0 = main::ch#2 -- vbuxx=vbuz1 
  ldx.z ch
  // [24] call keyboard_get_keycode
  jsr keyboard_get_keycode
  // [25] keyboard_get_keycode::return#2 = keyboard_get_keycode::return#0
  // main::@18
  // [26] main::key#0 = keyboard_get_keycode::return#2
  // [27] if(main::key#0==$3f) goto main::@13 -- vbuaa_eq_vbuc1_then_la1 
  cmp #$3f
  beq __b13
  // main::@14
  // [28] keyboard_key_pressed::key#0 = main::key#0 -- vbuxx=vbuaa 
  tax
  // [29] call keyboard_key_pressed
  jsr keyboard_key_pressed
  // [30] keyboard_key_pressed::return#2 = keyboard_key_pressed::return#0
  // main::@19
  // [31] main::$14 = keyboard_key_pressed::return#2
  // [32] if(main::$14==0) goto main::@13 -- vbuaa_eq_0_then_la1 
  cmp #0
  beq __b13
  // main::@15
  // [33] main::screen#2[main::i#3] = main::ch#2 -- pbuz1_derefidx_vbuz2=vbuz3 
  lda.z ch
  ldy.z i
  sta (screen),y
  // [34] main::i#1 = ++ main::i#3 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [35] phi from main::@15 main::@18 main::@19 to main::@13 [phi:main::@15/main::@18/main::@19->main::@13]
  // [35] phi main::i#6 = main::i#1 [phi:main::@15/main::@18/main::@19->main::@13#0] -- register_copy 
  // main::@13
__b13:
  // [36] main::ch#1 = ++ main::ch#2 -- vbuz1=_inc_vbuz1 
  inc.z ch
  // [37] if(main::ch#1!=$40) goto main::@12 -- vbuz1_neq_vbuc1_then_la1 
  lda #$40
  cmp.z ch
  bne __b12
  // [38] phi from main::@13 main::@16 to main::@16 [phi:main::@13/main::@16->main::@16]
__b3:
  // [38] phi main::i#4 = main::i#6 [phi:main::@13/main::@16->main::@16#0] -- register_copy 
// Add some spaces
  // main::@16
  // [39] main::screen#2[main::i#4] = ' ' -- pbuz1_derefidx_vbuz2=vbuc1 
  lda #' '
  ldy.z i
  sta (screen),y
  // [40] main::i#2 = ++ main::i#4 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [41] if(main::i#2<5) goto main::@16 -- vbuz1_lt_vbuc1_then_la1 
  lda.z i
  cmp #5
  bcc __b3
  jmp __b4
  // main::@7
__b7:
  // [42] main::screen#13[main::col#2] = '1' -- pbuz1_derefidx_vbuyy=vbuc1 
  lda #'1'
  sta (screen),y
  jmp __b8
  // main::@2
__b2:
  // [43] *main::sc#2 = ' ' -- _deref_pbuz1=vbuc1 
  lda #' '
  ldy #0
  sta (sc),y
  // [44] main::sc#1 = ++ main::sc#2 -- pbuz1=_inc_pbuz1 
  inc.z sc
  bne !+
  inc.z sc+1
!:
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::sc#2 = main::sc#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  // Keycodes for each screen code character from $00-$3f.
  // Chars that do not have an unmodified keycode return $3f (representing RUN/STOP).
  keyboard_char_keycodes: .byte KEY_AT, KEY_A, KEY_B, KEY_C, KEY_D, KEY_E, KEY_F, KEY_G, KEY_H, KEY_I, KEY_J, KEY_K, KEY_L, KEY_M, KEY_N, KEY_O, KEY_P, KEY_Q, KEY_R, KEY_S, KEY_T, KEY_U, KEY_V, KEY_W, KEY_X, KEY_Y, KEY_Z, $3f, KEY_POUND, $3f, KEY_ARROW_UP, KEY_ARROW_LEFT, KEY_SPACE, $3f, $3f, $3f, $3f, $3f, $3f, $3f, $3f, $3f, KEY_ASTERISK, KEY_PLUS, KEY_COMMA, KEY_MINUS, KEY_DOT, KEY_SLASH, KEY_0, KEY_1, KEY_2, KEY_3, KEY_4, KEY_5, KEY_6, KEY_7, KEY_8, KEY_9, KEY_COLON, KEY_SEMICOLON, $3f, KEY_EQUALS, $3f, $3f
.segment Data
  // Keyboard row bitmask as expected by CIA#1 Port A when reading a specific keyboard matrix row (rows are numbered 0-7)
  keyboard_matrix_row_bitmask: .byte $fe, $fd, $fb, $f7, $ef, $df, $bf, $7f
.segment Data
  // Keyboard matrix column bitmasks for a specific keybooard matrix column when reading the keyboard. (columns are numbered 0-7)
  keyboard_matrix_col_bitmask: .byte 1, 2, 4, 8, $10, $20, $40, $80

