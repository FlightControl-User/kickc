  // Create a D64 disk containing the program and a sprite file
.disk [filename="krillload.d64", name="DISK", id=1] {
        [name="KRILLLOAD", type="prg", segments="Program"],
        [name="SPRITE", type="prg", segments="Sprite"]
}
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$080d]
.segmentdef Data [startAfter="Code"]
.segmentdef Sprite
.segment Basic
:BasicUpstart(main)
.segment Code
    // File Comments
// Tests Krill Loader
// Load a file to memory using the Krill loader
// The krillload.ld link file creates a D64 disk image containing the executable and the sprite.
// To execute the program succesfully you must mount the D64 disk image and execute the krillload.PRG program
  // Global constants and variables

    // constants
  .label KRILL_OK = 0
  /// The offset of the sprite pointers from the screen start address
  .label OFFSET_SPRITE_PTRS = $3f8
  .label GREEN = 5
  .label OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR = $20
  .label OFFSET_STRUCT_MOS6569_VICII_SPRITES_ENABLE = $15
  /// Sprite X position register for sprite #0
  .label SPRITES_XPOS = $d000
  /// Sprite Y position register for sprite #0
  .label SPRITES_YPOS = $d001
  /// Sprite colors register for sprite #0
  .label SPRITES_COLOR = $d027
  /// The VIC-II MOS 6567/6569
  .label VICII = $d000
  .label SCREEN = $400
  .label SPRITES_PTR = SCREEN+OFFSET_SPRITE_PTRS

    // variables

    // code segment
.segment Code
  // krill_install
// Install drive-side code portion(s) must be installed in the active drive.
// Before the loader can operate, its drive-side code portion(s) must be installed in the drive(s).
// The drive-side portion remains resident in the drive. After successful
// installation, the install routine is not needed any more and may be overwritten.
// The KERNAL ROM may be disabled and zeropage variables clobbered.
// Returns the status of the installation
// __register(A) char krill_install()
krill_install: {

    // constants
  .label status = $ff

    // variables

    // asm { jsrKRILL_INSTALL stastatus  }
  jsr KRILL_INSTALL
  sta status
  // [20] krill_install::return#0 = *krill_install::status -- vbuaa=_deref_pbuc1 
  // krill_install::@return
  // [21] return 
  rts
}

    // code segment
.segment Code
  // krill_loadraw
// Load a file from the active drive without decompression.
// While loading using filenames with wildcards ("?" and "*") is not possible,
// subsequent files following the previously-loaded file can be loaded via a
// zero-length filename
// - filename - The name of the file to load (zero-terminated in petscii encoding)
// Returns the status of the load
// __register(A) char krill_loadraw(char *filename)
krill_loadraw: {

    // constants
  .label status = $ff
  .label fname = $fe

    // variables

    // [22] *krill_loadraw::fname = main::filename -- _deref_qbuc1=pbuc2 
  lda #<main.filename
  sta.z fname
  lda #>main.filename
  sta.z fname+1
  // asm { ldxfname ldyfname+1 jsrKRILL_LOADER stastatus  }
  ldx fname
  tay
  jsr KRILL_LOADER
  sta status
  // [24] krill_loadraw::return#0 = *krill_loadraw::status -- vbuaa=_deref_pbuc1 
  // krill_loadraw::@return
  // [25] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const toSpritePtr1_return = $ff&SPRITE/$40

    // variables

    // [1] call krill_install
  // Install the Krill drive code
  jsr krill_install
  // [2] krill_install::return#2 = krill_install::return#0
  // main::@6
  // [3] main::status#0 = krill_install::return#2
  // [4] if(main::status#0==KRILL_OK) goto main::@1 -- vbuaa_eq_vbuc1_then_la1 
  cmp #KRILL_OK
  beq __b1
  // main::@3
  // [5] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) = 2 -- _deref_pbuc1=vbuc2 
  lda #2
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR
  // main::@return
  // [6] return 
  rts
  // [7] phi from main::@6 to main::@1 [phi:main::@6->main::@1]
  // main::@1
__b1:
  // [8] call krill_loadraw
  jsr krill_loadraw
  // [9] krill_loadraw::return#2 = krill_loadraw::return#0
  // main::@7
  // [10] main::status#1 = krill_loadraw::return#2
  // [11] if(main::status#1==KRILL_OK) goto main::@2 -- vbuaa_eq_vbuc1_then_la1 
  cmp #KRILL_OK
  beq __b2
  // main::@4
  // [12] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) = 2 -- _deref_pbuc1=vbuc2 
  lda #2
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR
  rts
  // main::@2
__b2:
  // [13] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_SPRITES_ENABLE) = 1 -- _deref_pbuc1=vbuc2 
  // Show the loaded sprite on screen
  lda #1
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_SPRITES_ENABLE
  // [14] phi from main::@2 to main::toSpritePtr1 [phi:main::@2->main::toSpritePtr1]
  // main::toSpritePtr1
  // main::@5
  // [15] *SPRITES_PTR = main::toSpritePtr1_return#0 -- _deref_pbuc1=vbuc2 
  lda #toSpritePtr1_return
  sta SPRITES_PTR
  // [16] *SPRITES_COLOR = GREEN -- _deref_pbuc1=vbuc2 
  lda #GREEN
  sta SPRITES_COLOR
  // [17] *SPRITES_XPOS = $15 -- _deref_pbuc1=vbuc2 
  lda #$15
  sta SPRITES_XPOS
  // [18] *SPRITES_YPOS = $33 -- _deref_pbuc1=vbuc2 
  lda #$33
  sta SPRITES_YPOS
  rts
.segment Data
.encoding "petscii_mixed"
  filename: .text "sprite"
  .byte 0
}

  // File Data Internal or Ignore
.segment Data
.pc = $3000 "KRILL_LOADER"
// The Krill loader routine that can load files.
KRILL_LOADER:
.import c64 "loader-c64.prg"

.segment Data
.pc = $3400 "KRILL_INSTALL"
// The Krill Install routine that can install the drive-side code
KRILL_INSTALL:
.import c64 "install-c64.prg"

.segment Sprite
.pc = $2040 "SPRITE"
// The sprite data
SPRITE:
.var pic = LoadPicture("sprite.png", List().add($000000, $ffffff))
    .for (var y=0; y<21; y++)
        .for (var x=0;x<3; x++)
            .byte pic.getSinglecolorByte(x,y)


