# Makefile to compile life
# Compile with:
# java KickC.jar -t=C64 -a -Ouplift=100 -Ocoalesce -v -vinclude -vlink -odir=./.target/c64 -make="life.m"

-D__ZP_STACKCALL__

../life-main.c
../life-render.c
../life-glyph.c
../life-pack.c
../life-step.c
../life-rule.c
../life-neighbor.c
../life-seed.c

