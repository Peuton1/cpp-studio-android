#include <iostream>

int main() {
    int zahl = 4;
    if (zahl % 2 == 0) {
        std::cout << "gerade ";
    } else {
        std::cout << "ungerade ";
    }

    switch (zahl) {
        case 1:
            std::cout << "eins" << std::endl;
            break;
        case 4:
            std::cout << "vier" << std::endl;
            break;
        default:
            std::cout << "anderes" << std::endl;
            break;
    }
    return 0;
}
