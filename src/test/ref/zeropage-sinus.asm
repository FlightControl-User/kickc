  // Commodore 64 PRG executable file
.file [name="zeropage-sinus.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Attempt to store and use a sine on zeropage
// $00/$11 is carefully chosen to be $ff - which plays well with the processor port
  // Global constants and variables

    // constants
  /// The offset of the sprite pointers from the screen start address
  .label OFFSET_SPRITE_PTRS = $3f8
  /// Sprite X position register for sprite #0
  .label SPRITES_XPOS = $d000
  /// Sprite Y position register for sprite #0
  .label SPRITES_YPOS = $d001
  /// Sprite enable register
  .label SPRITES_ENABLE = $d015
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // asm { sei  }
  // Stop interrupts
  sei
  // [1] *SPRITES_ENABLE = 1 -- _deref_pbuc1=vbuc2 
  // Show sprite
  lda #1
  sta SPRITES_ENABLE
  // [2] *SPRITES_YPOS = $64 -- _deref_pbuc1=vbuc2 
  lda #$64
  sta SPRITES_YPOS
  // [3] *SPRITES_XPOS = $64 -- _deref_pbuc1=vbuc2 
  sta SPRITES_XPOS
  // [4] *(SCREEN+OFFSET_SPRITE_PTRS) = (char)SPRITE/$40 -- _deref_pbuc1=vbuc2 
  lda #$ff&SPRITE/$40
  sta SCREEN+OFFSET_SPRITE_PTRS
  // [5] call saveZeropage
  jsr saveZeropage
  // [6] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [7] call sinZeropage
  jsr sinZeropage
  // [8] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [9] call animSprite
  jsr animSprite
  // [10] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [11] call restoreZeropage
  jsr restoreZeropage
  // main::@return
  // [12] return 
  rts
}

    // code segment
.segment Code
  // saveZeropage
// Save all values on zeropage
// void saveZeropage()
saveZeropage: {

    // constants

    // variables

    // asm { ldx#0 !: lda$00,x staZP_STORAGE,x inx bne!-  }
  ldx #0
!:
  lda.z 0,x
  sta ZP_STORAGE,x
  inx
  bne !-
  // saveZeropage::@return
  // [14] return 
  rts
}

    // code segment
.segment Code
  // restoreZeropage
// Save all values on zeropage
// void restoreZeropage()
restoreZeropage: {

    // constants

    // variables

    // asm { ldx#0 !: ldaZP_STORAGE,x sta$00,x inx bne!-  }
  ldx #0
!:
  lda ZP_STORAGE,x
  sta.z 0,x
  inx
  bne !-
  // restoreZeropage::@return
  // [20] return 
  rts
}

    // code segment
.segment Code
  // sinZeropage
// Move the SINE values to zeropage
// void sinZeropage()
sinZeropage: {

    // constants

    // variables

    // asm { ldx#0 !: ldaSINTABLE,x sta$00,x inx bne!-  }
  ldx #0
!:
  lda SINTABLE,x
  sta.z 0,x
  inx
  bne !-
  // sinZeropage::@return
  // [16] return 
  rts
}

    // code segment
.segment Code
  // animSprite
// Move a sprite in the sine on zeropage
// void animSprite()
animSprite: {

    // constants

    // variables

    // kickasm() {{ ldx #$00     repeat:         lda #$fe     !:         cmp $d012         bne !-         lda #$ff     !:         cmp $d012         bne !-         .break         lda $00,x         clc         adc #$38         sta $d000         lda #0         adc #0         sta $d010         inx         jmp repeat      }}
  ldx #$00
    repeat:
        lda #$fe
    !:
        cmp $d012
        bne !-
        lda #$ff
    !:
        cmp $d012
        bne !-
        .break
        lda $00,x
        clc
        adc #$38
        sta $d000
        lda #0
        adc #0
        sta $d010
        inx
        jmp repeat
    
  // animSprite::@return
  // [18] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  // A 256-byte (co)sine (with $ff in the first two entries)
  .align $100
SINTABLE:
.for(var i=0;i<$100;i++)
        .byte round(127.5+127.5*cos(toRadians(360*i/256)))

.segment Data
  // Storage for saving/restoring zeropage
  .align $100
  ZP_STORAGE: .fill $100, 0
.segment Data
  // A single sprite to animate
  .align $40
SPRITE:
.fill $40,$ff 

