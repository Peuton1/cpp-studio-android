#include <iostream>
#include <string>

int main() {
    int ganzzahl = 42;
    double kommazahl = 3.5;
    char buchstabe = 'A';
    bool wahr = true;
    std::string text = "C++";

    std::cout << ganzzahl << " " << kommazahl << " " << buchstabe << " "
              << (wahr ? "true" : "false") << " " << text << std::endl;
    return 0;
}
