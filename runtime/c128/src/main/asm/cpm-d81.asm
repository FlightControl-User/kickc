// The C128 KERNAL reads this sector through its regular device 8 BOOT path.
* = $0b00 "1581 boot sector"
    .text "CBM"
    .fill 6,0
    tsx
    stx savedStack
    lda #15
    ldx #8
    ldy #15
    jsr $ffba
    // U0 L sets the burst status without sending a reply.
    lda #4
    ldx #<init
    ldy #>init
    jsr $ffbd
    jsr $ffc0
    bcs error
    jsr readSector
    jmp $1800
init: .byte 'U','0',$4c,0
status:
    and #15
    cmp #2
    bcs error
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
    .text "D81 BOOT ERROR"
    .byte 13,0
savedStack: .byte 0
#import "cpm-burst.asm"

// The second stage is at T40/S6..7, physical C39/H0/ID4.
command: .byte 'U','0',0,39,4,1
    .fill $0c00-*,0
    .pseudopc $1800 {
    jmp loadSystem
    .text "C128"
    .byte 1
sectors:
    .byte 0          // physical sector count patched by the converter
loadSystem:
    lda #0
    sta command+3
    // CPM+.SYS follows the 4 KiB directory at T1/S16, C0/H0/ID9.
    lda #9
    sta command+4
    lda #$40
    sta dest+2
next:
    jsr readSector
    dec sectors
    beq loaded
    inc command+4
    lda command+4
    cmp #11
    bne next
    lda #1
    sta command+4
    lda command+2
    eor #$10       // switch heads after every ten sectors
    sta command+2
    bne next
    inc command+3
    jmp next

#import "cpm-start.asm"
    .fill $1a00-*,0
    }
