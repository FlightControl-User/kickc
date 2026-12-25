#pragma target(rt)
typedef unsigned char BYTE;

struct fileentry {
    BYTE bFlag;
    BYTE bError;
};

typedef struct fileentry ENTRY;

ENTRY *filesEnd;
ENTRY *dir;

void main(){
    ENTRY *file;
#ifdef __RT__
    file = (ENTRY*)0x0400;
    filesEnd = file + 4;
    dir = file + 2;
#endif
    while(file != filesEnd){
        PrintName(file);
        ++file;
    }
}

void PrintName(ENTRY *file) {
#ifdef __RT__
    if (file == dir) file->bFlag = 1;
#else
    if (file == dir) *(BYTE *)0xC7 = 1;
#endif
}
