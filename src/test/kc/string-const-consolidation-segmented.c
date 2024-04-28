// Tests that identical strings are consolidated

#pragma link("string-const-link.ld")
#pragma data_seg(StringTest)

__export char* test[2] = {"hello", "world"};


void main() {



}