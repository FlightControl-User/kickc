  // Create a D64 disk containing the program and a sprite file
.disk [filename="kernalload.d64", name="DISK", id=1] {
        [name="KERNALLOAD", type="prg", segments="Program"],
        [name="SPRITE", type="prg", segments="Sprite"]
}
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$0810]
.segmentdef Data [startAfter="Code"]
.segmentdef Sprite
.segment Basic
:BasicUpstart(main)
.segment Code
    // File Comments
// Load a file to memory using the C64 KERNAL LOAD functions
// The kernalload.ld link file creates a D64 disk image containing the executable and the sprite.
// To execute the program succesfully you must mount the D64 disk image and execute the kernalload.PRG program
  // Global constants and variables

    // constants
  /// The offset of the sprite pointers from the screen start address
  .label OFFSET_SPRITE_PTRS = $3f8
  .label GREEN = 5
  .label OFFSET_STRUCT_MOS6569_VICII_SPRITES_ENABLE = $15
  .label OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR = $20
  /// Sprite X position register for sprite #0
  .label SPRITES_XPOS = $d000
  /// Sprite Y position register for sprite #0
  .label SPRITES_YPOS = $d001
  /// Sprite colors register for sprite #0
  .label SPRITES_COLOR = $d027
  /// The VIC-II MOS 6567/6569
  .label VICII = $d000
  // Address to load to
  .label LOAD_SPRITE = $3000
  .label SCREEN = $400
  .label SPRITES_PTR = SCREEN+OFFSET_SPRITE_PTRS

    // variables

    // code segment
.segment Code
  // strlen
// Computes the length of the string str up to but not including the terminating null character.
// __zp(4) unsigned int strlen(__zp(2) char *str)
strlen: {

    // constants

    // variables

  .label len = 2
  .label return = 2
  .label str = 4
    // [42] phi from strlen to strlen::@1 [phi:strlen->strlen::@1]
  // [42] phi strlen::len#2 = 0 [phi:strlen->strlen::@1#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z len
  sta.z len+1
  // [42] phi strlen::str#2 = strlen::str#1 [phi:strlen->strlen::@1#1] -- register_copy 
  // strlen::@1
__b1:
  // [43] if(0!=*strlen::str#2) goto strlen::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (str),y
  cmp #0
  bne __b2
  // strlen::@return
  // [44] return 
  rts
  // strlen::@2
__b2:
  // [45] strlen::len#1 = ++ strlen::len#2 -- vwuz1=_inc_vwuz1 
  inc.z len
  bne !+
  inc.z len+1
!:
  // [46] strlen::str#0 = ++ strlen::str#2 -- pbuz1=_inc_pbuz1 
  inc.z str
  bne !+
  inc.z str+1
!:
  // [42] phi from strlen::@2 to strlen::@1 [phi:strlen::@2->strlen::@1]
  // [42] phi strlen::len#2 = strlen::len#1 [phi:strlen::@2->strlen::@1#0] -- register_copy 
  // [42] phi strlen::str#2 = strlen::str#0 [phi:strlen::@2->strlen::@1#1] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const toSpritePtr1_return = LOAD_SPRITE/$40

    // variables

    // [1] call loadFileToMemory
  // Load sprite file into memory
  jsr loadFileToMemory
  // [2] loadFileToMemory::return#0 = loadFileToMemory::return#1
  // main::@4
  // [3] main::status#0 = loadFileToMemory::return#0 -- vbuxx=vbuaa 
  tax
  // [4] if(main::status#0==$ff) goto main::@1 -- vbuxx_eq_vbuc1_then_la1 
  cpx #$ff
  beq __b1
  // main::@2
  // [5] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) = 2 -- _deref_pbuc1=vbuc2 
  lda #2
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR
  // [6] error::err = main::status#0 -- vbuz1=vbuxx 
  stx.z error.err
  // [7] call error
  jsr error
  // main::@1
__b1:
  // [8] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_SPRITES_ENABLE) = 1 -- _deref_pbuc1=vbuc2 
  // Show the loaded sprite on screen
  lda #1
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_SPRITES_ENABLE
  // [9] phi from main::@1 to main::toSpritePtr1 [phi:main::@1->main::toSpritePtr1]
  // main::toSpritePtr1
  // main::@3
  // [10] *SPRITES_PTR = main::toSpritePtr1_return#0 -- _deref_pbuc1=vbuc2 
  lda #toSpritePtr1_return
  sta SPRITES_PTR
  // [11] *SPRITES_COLOR = GREEN -- _deref_pbuc1=vbuc2 
  lda #GREEN
  sta SPRITES_COLOR
  // [12] *SPRITES_XPOS = $15 -- _deref_pbuc1=vbuc2 
  lda #$15
  sta SPRITES_XPOS
  // [13] *SPRITES_YPOS = $33 -- _deref_pbuc1=vbuc2 
  lda #$33
  sta SPRITES_YPOS
  // main::@return
  // [14] return 
  rts
.segment Data
  filename: .text "SPRITE"
  .byte 0
}

    // code segment
.segment Code
  // loadFileToMemory
// Load a file to memory
// Returns a status:
// - 0xff: Success
// - other: Kernal Error Code (https://commodore.ca/manuals/pdfs/commodore_error_messages.pdf)
// __register(A) char loadFileToMemory(char device, char *filename, char *address)
loadFileToMemory: {

    // constants
  .const device = 8

    // variables

    // [15] setnam::filename = main::filename -- pbuz1=pbuc1 
  lda #<main.filename
  sta.z setnam.filename
  lda #>main.filename
  sta.z setnam.filename+1
  // [16] call setnam
  jsr setnam
  // loadFileToMemory::@1
  // [17] setlfs::device = loadFileToMemory::device#0 -- vbuz1=vbuc1 
  lda #device
  sta.z setlfs.device
  // [18] call setlfs
  jsr setlfs
  // loadFileToMemory::@2
  // [19] load::address = LOAD_SPRITE -- pbuz1=pbuc1 
  lda #<LOAD_SPRITE
  sta.z load.address
  lda #>LOAD_SPRITE
  sta.z load.address+1
  // [20] load::verify = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z load.verify
  // [21] call load
  jsr load
  // [22] load::return#0 = load::return#2
  // loadFileToMemory::@3
  // [23] loadFileToMemory::return#1 = load::return#0
  // loadFileToMemory::@return
  // [24] return 
  rts
}

    // code segment
.segment Code
  // error
// Basic ERROR function
// ERROR. Show error.
// void error(__zp($e) volatile char err)
error: {

    // constants

    // variables

  .label err = $e
    // asm { ldxerr jsr$a437  }
  ldx err
  jsr $a437
  // error::@return
  // [26] return 
  rts
}

    // code segment
.segment Code
  // setnam
// Kernal SETNAM function
// SETNAM. Set file name parameters.
// void setnam(__zp(8) char * volatile filename)
setnam: {

    // constants

    // variables

  .label filename = 6
  .label filename_len = 8
  .label setnam__0 = 2
    // [27] strlen::str#1 = setnam::filename -- pbuz1=pbuz2 
  lda.z filename
  sta.z strlen.str
  lda.z filename+1
  sta.z strlen.str+1
  // [28] call strlen
  // [41] phi from setnam to strlen [phi:setnam->strlen]
  jsr strlen
  // [29] strlen::return#2 = strlen::len#2
  // setnam::@1
  // [30] setnam::$0 = strlen::return#2
  // [31] setnam::filename_len = (char)setnam::$0 -- vbuz1=_byte_vwuz2 
  lda.z setnam__0
  sta.z filename_len
  // asm { ldafilename_len ldxfilename ldyfilename+1 jsr$ffbd  }
  ldx filename
  ldy filename+1
  jsr $ffbd
  // setnam::@return
  // [33] return 
  rts
}

    // code segment
.segment Code
  // setlfs
// SETLFS. Set file parameters.
// void setlfs(__zp($a) volatile char device)
setlfs: {

    // constants

    // variables

  .label device = 9
    // asm { ldxdevice lda#1 ldy#0 jsr$ffba  }
  ldx device
  lda #1
  ldy #0
  jsr $ffba
  // setlfs::@return
  // [35] return 
  rts
}

    // code segment
.segment Code
  // load
// LOAD. Load or verify file. (Must call SETLFS and SETNAM beforehands.)
// - verify: 0 = Load, 1-255 = Verify
//
// Returns a status, 0xff: Success other: Kernal Error Code
// __register(A) char load(__zp($c) char * volatile address, __zp($b) volatile char verify)
load: {

    // constants

    // variables

  .label address = $a
  .label status = $c
  .label verify = $d
    // [36] load::status = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z status
  // asm { ldxaddress ldyaddress+1 ldaverify jsr$ffd5 bcserror lda#$ff error: stastatus  }
  ldx address
  ldy address+1
  lda verify
  jsr $ffd5
  bcs error
  lda #$ff
error:
  sta status
  // [38] load::return#1 = load::status -- vbuaa=vbuz1 
  // load::@return
  // [39] load::return#2 = load::return#1
  // [40] return 
  rts
}

    // File Data Internal or Ignore
.segment Sprite
SPRITE:
.var pic = LoadPicture("sprite.png", List().add($000000, $ffffff))
    .for (var y=0; y<21; y++)
        .for (var x=0;x<3; x++)
            .byte pic.getSinglecolorByte(x,y)


