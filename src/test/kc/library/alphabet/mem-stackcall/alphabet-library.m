# Makefile to compile alphabet-library
# Compile with:
# java KickC.jar -t=C64 -a -Ouplift=100 -Ocoalesce -v -vinclude -vlink -odir=./.target/c64 -make="alphabet-library.m"

-D__MEM_STACKCALL__

../alphabet-library.c
../alphabet-e.c
../alphabet-d.c
../alphabet-c.c
../alphabet-b.c
../alphabet-a.c
