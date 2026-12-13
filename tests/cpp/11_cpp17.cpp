#include <iostream>
#include <optional>
#include <tuple>

int main() {
    if constexpr (__cplusplus >= 201703L) {
        std::optional<int> wert = 17;
        auto [a, b] = std::make_tuple(1, 2);
        std::cout << "C++17 " << *wert << " " << (a + b) << std::endl;
    } else {
        std::cout << "kein C++17" << std::endl;
    }
    return 0;
}
