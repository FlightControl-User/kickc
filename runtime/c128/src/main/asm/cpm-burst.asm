// Read a 512-byte physical record via the C128 ROM and serial CIA.
readSector:
    ldy #6
    jsr send
    jsr receive
    jsr status
    ldx #2          // two 256-byte pages
    ldy #0
copy:
    jsr receive
dest:
    sta $1800,y
    iny
    bne copy
    inc dest+2
    dex
    bne copy
    cli
    rts

// Write a binary DOS command to channel 15 and request the status via CLK.
send:
    sty length
    lda $0a1c
    and #$bf
    sta $0a1c
    ldx #15
    jsr $ffc9       // CHKOUT
    ldx #0
write:
    lda command,x
    jsr $ffd2       // CHROUT
    inx
    cpx length
    bne write
    jsr $ffcc       // CLRCHN
    sei
    bit $dc0d
    jmp toggle

// Each CIA1 serial byte is acknowledged by toggling CIA2 CLK OUT.
// Bound the wait even if the user removes the disk during boot.
receive:
    lda #8
wait:
    bit $dc0d
    bne received
    dec timer
    bne wait
    dec timer+1
    bne wait
    dec timer+2
    bne wait
    jmp error
received:
    jsr toggle
    lda $dc0c
    rts
toggle:
    lda $dd00
    eor #$10
    sta $dd00
    rts
timer: .byte 0,0,0
length: .byte 0
