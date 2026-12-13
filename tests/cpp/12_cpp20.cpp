#include <iostream>
#include <span>
#include <vector>

int summe(std::span<const int> werte) {
    int ergebnis = 0;
    for (int wert : werte) {
        ergebnis += wert;
    }
    return ergebnis;
}

int main() {
    std::vector<int> werte{1, 2, 3, 4};
    std::cout << "C++20 " << summe(werte) << " " << (__cplusplus >= 202002L) << std::endl;
    return 0;
}
