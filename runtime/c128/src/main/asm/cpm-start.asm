// Hand the CPM+.SYS buffer at $4000 to the C128 Z80 BIOS.
loaded:
    lda #15
    jsr $ffc3       // CLOSE
    sei
    jsr $ff84       // IOINIT
    ldx #resumeEnd-resume-1
install:
    lda resume,x
    sta $3d74,x
    dex
    bpl install
    lda #$3e
    sta $ff00
    lda #$c3        // JP z80 via the ROM CPU handoff
    sta $ffee
    lda #<z80
    sta $ffef
    lda #>z80
    sta $fff0
    jmp $ffd0

// The 318020-05 Z80 bootstrap normally clears all of $3000..$feff.
// Keep $4000..$bfff (our file buffer). Run the position-independent
// initialization from the installed ROM up to the GCR loader call.
// It sets up the screen, CPU trampolines, MMU and workspace.
z80:
    .byte $31,$77,$3c           // LD SP,$3c77
    .byte $3e,$3f,$32,$00,$ff   // LD A,$3f / LD ($ff00),A
    .byte $21,$9b,$01           // LD HL,$019b
    .byte $11,$00,$3d           // LD DE,$3d00
    .byte $01,$74,$00,$ed,$b0   // LD BC,$0074 / LDIR
    .byte $c3,$00,$3d           // JP $3d00

// The ROM setup falls through to this continuation at $3d74.
// Pass the system file header to the ROM's CP/M Plus relocator.
// $3c04 points at its next record, $3c07 is the buffer refill boundary.
resume:
    .byte $21,$00,$40           // LD HL,$4000
    .byte $11,$29,$3c           // LD DE,$3c29
    .byte $01,$0c,$00,$ed,$b0   // LD BC,12 / LDIR
    // Copy CP/M's data tables forward before relocating the resident part.
    .byte $2a,$0a,$40,$22,$09,$fd  // LD HL,($400a) / LD ($fd09),HL
    .byte $3a,$08,$40,$67,$2e,$00  // LD A,($4008) / LD H,A / LD L,0
    .byte $22,$0b,$fd,$eb           // LD ($fd0b),HL / EX DE,HL
    .byte $3a,$09,$40,$47,$0e,$00  // LD A,($4009) / LD B,A / LD C,0
    .byte $21,$00,$41,$ed,$b0       // LD HL,$4100 / LDIR
    .byte $22,$04,$3c               // LD ($3c04),HL
    .byte $21,$00,$c0,$22,$07,$3c  // LD HL,$c000 / LD ($3c07),HL
    .byte $21,$2a,$3c,$cd,$24,$03  // LD HL,$3c2a / CALL $0324

    // The destination of the banked code overlaps the tail of the file.
    // Slide the unread records down into the consumed part of the buffer.
    .byte $2a,$04,$3c,$11,$00,$40  // LD HL,($3c04) / LD DE,$4000
    .byte $3a,$2c,$3c,$47           // LD A,($3c2c) / LD B,A
    .byte $3a,$30,$3c,$80,$47       // LD A,($3c30) / ADD A,B / LD B,A
    .byte $0e,$00,$ed,$b0           // LD C,0 / LDIR
    .byte $21,$00,$40,$22,$04,$3c  // LD HL,$4000 / LD ($3c04),HL
    .byte $c3,$a0,$02               // JP $02a0 (banked code, 8502 BIOS, cold start)
resumeEnd:
