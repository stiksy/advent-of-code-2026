CXX ?= c++
CXXFLAGS ?= -std=c++20 -O3 -Wall -Wextra -pedantic

build/aoc: *.cpp *.hpp
	mkdir -p build
	$(CXX) $(CXXFLAGS) -o $@ *.cpp

.PHONY: clean
clean:
	rm -rf build
