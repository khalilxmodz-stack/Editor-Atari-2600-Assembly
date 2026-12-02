; KIX Atari Studio smoke-test cartridge
        processor 6502
        include "vcs.h"

        ORG $F000
Reset:
    sei
    cld
    ldx #$00
    txs
    lda #$46
    sta COLUBK
Forever:
    jmp Forever

        ORG $FFFC
        .word Reset
        .word Reset
