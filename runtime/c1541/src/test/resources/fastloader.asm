// Original PAL C64 / C128 fastloader test. Assemble with Kick Assembler.
// Rebuild from this directory using PowerShell and the project's assembler.
// java -cp "$HOME/.m2/repository/cml/kickass/kickassembler/5.25-65ce02/kickassembler-5.25-65ce02.jar" kickass.KickAssembler65CE02 fastloader.asm -o fastloader.prg
// SYS 8192 uploads a drive routine and captures raw GCR at $2400.
// Sector 18/3 starts with a program that sets $2600 and returns.
* = $2000
.const cia = $dd00
.const via = $1800
.const disk = $1c00
.const result = $2400
.const decoded = $2500
.const header = $0400
.const pairs = $0420

    jsr listen
    lda #$49                // I0 reads the BAM and leaves the head on track 18
    jsr $ffa8
    lda #$30
    jsr $ffa8
    jsr $ffae
upload:
    jsr listen
    ldx #0
sendCommand:
    txa
    pha
    lda mw,x
    jsr $ffa8               // CIOUT
    pla
    tax
    inx
    cpx #6
    bne sendCommand
sendCode:
    ldx offset
    lda program,x
    jsr $ffa8
    inc offset
    lda offset
    and #31
    bne sendCode
    jsr $ffae               // UNLSN
    lda offset
    beq uploaded            // full page
    cmp #(programEnd-program)
    bcc upload

uploaded:
    jsr listen
    ldx #0
execute:
    txa
    pha
    lda me,x
    jsr $ffa8
    pla
    tax
    inx
    cpx #5
    bne execute
    jsr $ffae

    sei
    lda #0
    sta $d011               // avoid badline stalls during the timed burst
    sta $d030               // normal C128 clock
    lda #$3f
    sta cia+2
    lda #3
    sta cia
    ldx #0
settle:
    dex
    bne settle
receive:
    lda #$13
    sta cia                 // pull CLK low to request one byte
    lda #3
waitAck:
    bit cia
    bmi waitAck             // drive acknowledges by pulling DATA low
    sta cia                 // release CLK, starting the timed transfer
    .fill 9, $ea
    .for (var i = 0; i < 4; i++) {
        lda cia             // sample PA7:6 at clocks 22, 46, 70, 94
        asl
        rol result,x
        asl
        rol result,x
        nop
    }
    inx
    cpx #20
    bne receive

    // Two 5-byte GCR groups decode to a block identifier and 7 payload bytes.
    ldx #0
    ldy #0
decode:
    jsr nibble
    asl
    asl
    asl
    asl
    sta decoded,y
    jsr nibble
    ora decoded,y
    sta decoded,y
    iny
    cpy #8
    bne decode
    lda decoded
    cmp #7
    bne halt
    jsr decoded+1
halt:
    jmp *

nibble:
    lda #8                  // sentinel bit exits on the fifth shift
getBit:
    asl source
    bne append
    pha
    lda result+10,x
    inx
    sec                     // sentinel marks the end of the source byte
    rol
    sta source
    pla
append:
    rol
    bcc getBit
    stx save
    tax
    lda inverse,x
    ldx save
    rts
source:
    .byte 0
save:
    .byte 0
inverse:
    .byte 0,0,0,0,0,0,0,0,0,8,0,1,0,12,4,5
    .byte 0,0,2,3,0,15,6,7,0,9,10,11,0,13,14,0

listen:
    lda #8
    jsr $ffb1               // LISTEN
    lda #$6f
    jmp $ff93               // SECOND, command channel
mw:
    .byte $4d,$2d,$57       // M-W in 32-byte blocks
offset:
    .byte 0,5,32
me:
    .byte $4d,$2d,$45,0,5   // M-E at $0500

program:
.pseudopc $0500 {
    sei
    lda #0
    sta via
    lda #$ee
    sta disk+12             // enable read mode and SO
    lda disk+11
    ora #1
    sta disk+11             // latch the byte on CA1
    lda disk
    and #$9f
    ora #$44
    sta disk                // motor on, density 2, keep current phase
waitSync:
    bit disk
    bmi waitSync
waitEnd:
    bit disk
    bpl waitEnd
    ldx #0
read:
    clv
    bvc *                   // wait for BYTE READY
    lda disk+1
    sta header,x
    inx
    cpx #10
    bne read
    lda header
    cmp #$52                // GCR header marker, skip data blocks
    bne waitSync
    lda header+3
    cmp #$4d                // GCR sector 3, high track nibble 1
    bne waitSync
dataSync:
    bit disk
    bmi dataSync
dataStart:
    bit disk
    bpl dataStart
readData:
    clv
    bvc *
    lda disk+1
    sta header,x
    inx
    cpx #20
    bne readData
    lda disk
    and #$fb
    sta disk

    ldx #0
    ldy #0
prepare:
    lda header,x
    and #3
    stx $0480
    tax
    lda levels,x
    sta pairs,y
    ldx $0480
    lsr header,x
    lsr header,x
    iny
    tya
    and #3
    bne prepare
    inx
    cpx #20
    bne prepare

    ldx #0
send:
    lda #4
request:
    bit via
    beq request
    lda #2
    sta via                 // pull DATA low
    lda #4
release:
    bit via
    bne release
    .for (var i = 3; i >= 0; i--) {
        lda pairs+i,x
        sta via             // change both lines every 24 drive clocks
        .fill 8, $ea
    }
    lda #0
    sta via
    inx
    inx
    inx
    inx
    cpx #80
    bne send
    cli
    rts
levels:
    .byte 10,2,8,0          // inverted VIA PB1 DATA and PB3 CLK
}
programEnd:
    .fill 31, 0
