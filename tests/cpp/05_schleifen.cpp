#include <iostream>

int main() {
    for (int i = 1; i <= 3; ++i) {
        std::cout << i << " ";
    }
    std::cout << "| ";

    int rest = 3;
    while (rest > 0) {
        std::cout << rest << " ";
        --rest;
    }
    std::cout << "| ";

    int einmal = 0;
    do {
        std::cout << "1" << std::endl;
        ++einmal;
    } while (einmal < 1);

    return 0;
}
