#include <iostream>

int quadrat(int wert) {
    return wert * wert;
}

int summe(int a, int b) {
    return a + b;
}

int main() {
    std::cout << quadrat(5) << " " << summe(quadrat(3), quadrat(4)) << std::endl;
    return 0;
}
