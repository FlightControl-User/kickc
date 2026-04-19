# Makefile to compile life
# Compile with:
# java KickC.jar -t=rt -a -Ouplift=100 -Ocoalesce -v -vinclude -vlink -odir=./.target/c64 -make="life.m"

-D__MEM_STACKCALL__

../life-main.c
../life-render.c
../life-glyph.c
../life-pack.c
../life-step.c
../life-rule.c
../life-neighbor.c
../life-seed.c

