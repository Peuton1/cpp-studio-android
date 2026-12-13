#include <iostream>
#include <vector>

int main() {
    int zahlen[3] = {1, 2, 3};
    int arraySumme = 0;
    for (int zahl : zahlen) {
        arraySumme += zahl;
    }

    std::vector<int> werte{1, 2, 3, 4};
    int vektorSumme = 0;
    for (int wert : werte) {
        vektorSumme += wert;
    }

    werte.push_back(5);
    std::cout << arraySumme << " " << vektorSumme << " " << werte.size() << std::endl;
    return 0;
}
