# Makefile to compile lru-cache-library
# Compile with:
# java KickC.jar -t=C64 -a -Ouplift=100 -Ocoalesce -v -vinclude -vlink -odir=./.target/c64 -make="lru-cache-library.m"

-D__MEM_STACKCALL__

../lru-cache-library.c
../lru-cache-lib.c
../conio-lib.c
