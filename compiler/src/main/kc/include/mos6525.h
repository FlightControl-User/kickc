/// @file
/// MOS 6525 tri-port interface. In interrupt mode DDRC is the mask register.
struct MOS6525_TPI {
    char PORT_A;
    char PORT_B;
    char PORT_C;
    char DDR_A;
    char DDR_B;
    char DDR_C;
    char CONTROL;
    char ACTIVE_INTERRUPT;
};
