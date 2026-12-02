; KIX Atari Studio - frame-timed color and TIA audio demo
        processor 6502
        include "vcs.h"

        ORG $F000
Reset:
    sei
    cld
    ldx #$FF
    txs
    lda #$04
    sta AUDC0
    lda #$10
    sta AUDF0
    lda #$08
    sta AUDV0

Frame:
    lda #$02
    sta VBLANK
    sta VSYNC
    sta WSYNC
    sta WSYNC
    sta WSYNC
    lda #$00
    sta VSYNC
    ldx #$22
VBlankLines:
    sta WSYNC
    dex
    bne VBlankLines
    lda #$00
    sta VBLANK
    lda #$46
    sta COLUBK
    ldx #$C0
VisibleLine:
    sta WSYNC
    dex
    bne VisibleLine
    lda #$02
    sta VBLANK
    ldx #$1E
Overscan:
    sta WSYNC
    dex
    bne Overscan
    jmp Frame

        ORG $FFFC
        .word Reset
        .word Reset
