; KIX Atari Studio - solid-color 2600 frame test
        processor 6502
        include "vcs.h"

        ORG $F000
Reset:
    sei
    cld
    ldx #$FF
    txs
    lda #$02
    sta VBLANK
    sta VSYNC
    sta WSYNC
    sta WSYNC
    sta WSYNC
    lda #$00
    sta VSYNC

Frame:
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
    sta WSYNC
    jmp Frame

        ORG $FFFC
        .word Reset
        .word Reset
