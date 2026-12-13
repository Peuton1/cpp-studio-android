#include <iostream>
#include <string>

#if __cplusplus < 202100L
#error "Dieses Programm braucht C++23"
#endif

int main() {
    std::string text = "C++23";
    std::cout << text << " " << (__cplusplus >= 202100L) << std::endl;
    return 0;
}
