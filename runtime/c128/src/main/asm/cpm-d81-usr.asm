// 1581 USR autoloader for a CP/M D81. The disk builder adds the utility
// file's byte count and checksum to this ordinary $0300 PRG.
// The C128 asks for 1/0, which CP/M needs as its first directory block.
// Redirect only the first translation after initialization, as described in
// The Transactor, vol. 9 issue 6, pp. 21-22 (August 1989).
.const translate = $01b8
.const jobs = $02
.const currentJob = $83
.const headerIndex = $99
.const tracks = $0b
.const sectors = $0c

* = $0300 "1581 CP/M boot redirect"
    sei
    ldx #1
install:
    lda translate,x
    sta previous,x
    lda replacement,x
    sta translate,x
    dex
    bpl install
    lda #$81
    sta $6d
    jmp $ff5a       // JCBMBOOTRTN

replacement: .word firstJob
previous:    .word 0

firstJob:
    ldx #1
restore:
    lda previous,x
    sta translate,x
    dex
    bpl restore
    ldx currentJob
    lda jobs,x
    cmp #$80        // logical read
    bne resume
    ldy headerIndex
    lda sectors,y
    bne resume
    lda tracks,y
    cmp #1
    bne resume
    lda #40
    sta tracks,y
    lda #5
    sta sectors,y
resume:
    jmp $ff3c       // JTRANS_TS now uses the original DOS translation vector
