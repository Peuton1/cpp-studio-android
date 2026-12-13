#include <iostream>

int main() {
    int a = 7;
    int b = 3;

    std::cout << (a + b) << " " << (a - b) << " " << (a * b) << " " << (a / b)
              << " " << (static_cast<double>(a) / b) << std::endl;
    return 0;
}
