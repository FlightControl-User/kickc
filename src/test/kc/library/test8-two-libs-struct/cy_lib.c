#pragma encoding(screencode_mixed)
#pragma var_model(local_zp)

#pragma lib_configure
#pragma calling(__varcall)
#pragma lib_export(get_y)
#pragma calling(__phicall)

typedef struct {
    char y1;
    char y2;
    char y3;
} data_t;

data_t y = {128,129,130};

char get_y(char i) {

    return ((char*)(&y))[i];
}

