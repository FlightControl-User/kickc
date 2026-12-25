// Kick Assembler. The PRG contains a C128 SYS program and a separate
// 512-byte MFM boot sector. Neither contains a DOS ROM or CP/M binaries.
// The 8502 KERNAL's standard BOOT issues U1 (GCR). Run this first stage
// instead, then execute sector zero read through the 1571 on device 8.
// https://www.devili.iki.fi/Computers/Commodore/C1571/firmware/fastutl.html
* = $1600 "MFM bootstrap"
    tsx
    stx savedStack
    lda #15
    ldx #8
    ldy #15
    jsr $ffba       // SETLFS
    lda #0
    jsr $ffbd       // SETNAM
    jsr $ffc0       // OPEN
    bcs error
    ldy #3          // INQUIRE establishes the drive's recording mode.
    jsr send
    jsr receive
    jsr status
    cli
    lda #0
    sta command+2
    jsr readSector  // C0/H0/S0 -> $1800
    ldx #7
check:
    lda signature,x
    cmp stage2,x
    bne error
    dex
    bpl check
    jmp loadSystem

signature:
    .text "C128MFM"
    .byte 1         // loader ABI

// Reject a GCR reply, wrong record size, or DOS error.
status:
    and #$fe
    cmp #$a0        // MFM, 512 bytes, status 0 or 1
    bne error
    rts
error:
    ldx savedStack
    txs
    cli
    lda #15
    jsr $ffc3
    ldx #0
print:
    lda message,x
    beq done
    jsr $ffd2
    inx
    bne print
done:
    rts
message:
    .byte 13
    .text "MFM BOOT ERROR"
    .byte 13,0
savedStack: .byte 0

#import "cpm-burst.asm"
command: .byte 'U','0',4,0,0,1

* = $1800 "Kaypro IV system sector"
stage2:
    .text "C128MFM"
    .byte 1
sectors:
    .byte 0         // patched by the image creator
loadSystem:
    // The converter places CPM+.SYS in contiguous blocks starting
    // immediately after the directory at C0/H1/S18.
    lda #18
    sta command+4
    lda #$40
    sta dest+2
next:
    lda command+4
    cmp #10
    lda #0
    bcc side
    lda #$10        // side 1 has IDs 10..19
side:
    sta command+2
    jsr readSector
    dec sectors
    beq loaded
    inc command+4
    lda command+4
    cmp #20
    bne next
    inc command+3
    lda #0
    sta command+4
    jmp next

#import "cpm-start.asm"
    .fill $1a00-*,0
