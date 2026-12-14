# Advent of Code 2026

Solutions for [Advent of Code 2026](https://adventofcode.com/2026) in five languages: Java, Python, C++, Rust, and Go.

The Java implementation is the reference. The Python, C++, Rust, and Go implementations use the same algorithms.
A benchmark compares the five languages for each part of each day.

## Layout

| Path | Content |
|---|---|
| `java/` | The reference implementation. It is a Gradle project with JUnit tests. |
| `python/`, `cpp/`, `rust/`, `go/` | The implementations in the other four languages. |
| `benchmark/` | The benchmark tools, the raw samples, and the report. |
| `benchmark/baseline/` | The raw samples of the code without the performance changes. The report compares them with the current samples. |
| `inputs/` | Your puzzle inputs. This folder is not in the repository. |

## Add your puzzle inputs

Advent of Code asks you not to share puzzle inputs. Thus the repository does not contain them.

To add your inputs:

1. Create the folder `inputs` in the repository root.
2. Log in to [Advent of Code](https://adventofcode.com/2026).
3. For each day from 1 to 12, open `https://adventofcode.com/2026/day/<day>/input`.
4. Save each page as `inputs/day<day>.txt`. For example, the input of day 3 goes into `inputs/day3.txt`.

Each account gets different inputs. As a result, your answers are different from the answers in the report.

## Run an implementation

Run each command from the repository root. Each program prints the answer and the time of each part.

| Language | Command |
|---|---|
| Java | `cd java && ./gradlew run` |
| Python | `python3 python/main.py` |
| C++ | `make -C cpp && cpp/build/aoc` |
| Rust | `cargo build --release --manifest-path rust/Cargo.toml && rust/target/release/aoc` |
| Go | `(cd go && go build -o build/aoc .) && go/build/aoc` |

To run the Java tests, run `./gradlew test` in the `java` folder.

The first Rust build downloads the `rustc-hash` crate from crates.io.

## Run the benchmark

To run the benchmark:

1. Run `python3 benchmark/run.py` from the repository root.
2. Open `benchmark/report.html` in a browser.

The script builds the five implementations. Then each language solves the full suite 1000 times in one process.
The languages run one after the other. After that, the script starts each program 20 times as a new process.

On an Apple M4 Max, the benchmark takes approximately 27 minutes. Python uses 18 of these minutes.

| Option | Effect |
|---|---|
| `--iterations N` | Sets the number of suite runs for each language. The default is 1000. |
| `--startup-runs N` | Sets the number of new processes for each language. The default is 20. |
| `--languages ID ...` | Runs only the given languages: `cpp`, `rust`, `go`, `java`, `python`. |
| `--no-build` | Uses the existing binaries. |

The script writes the raw samples to `benchmark/results/`.
To make the report again from these samples, run `python3 benchmark/report.py`.

The Python implementation runs with the interpreter that runs the script.
For example, `python3.13 benchmark/run.py` measures CPython 3.13.

The report also compares the samples with the samples in `benchmark/baseline/`.
The script does not change that folder.

## Results

The report in this repository comes from an Apple M4 Max with macOS 26.7.3.

| Language | Median suite run | Part ratio | New process |
|---|---|---|---|
| C++ | 78.7 ms | 1.35 | 85.5 ms |
| Rust | 90.5 ms | 1.13 | 97.4 ms |
| Go | 159 ms | 1.67 | 168 ms |
| Java | 165 ms | 2.25 | 385 ms |
| Python | 1.09 s | 16.89 | 1.11 s |

The columns are:

- **Median suite run.** A suite run solves all 23 parts one time. The benchmark measures 1000 suite runs in one process.
- **Part ratio.** This is the geometric mean, for all parts, of the ratio to the fastest language in that part. A value of 1.00 is the best possible value.
- **New process.** This is the median time of a new process that solves the suite one time.

Day 10 part 2 takes approximately half of the suite time in each language.

To read the full report, clone the repository. Then open `benchmark/report.html` in a browser.
The report shows the time of each part, the spread of the samples, the warm-up of each language, and the cold start.

## Performance changes

Each implementation has a small number of changes that use the tools of its language to decrease the time.
The algorithms are the same with and without these changes.

| Language | Changes | Without | With | Difference |
|---|---|---|---|---|
| C++ | Memory arenas (`std::pmr`) for the searches in Day 10 and Day 12 | 104 ms | 78.7 ms | -24% |
| Rust | The Fx hash function of the `rustc-hash` crate, and link-time optimization | 141 ms | 90.5 ms | -36% |
| Go | A typed heap in place of `container/heap`, and a garbage collector target of 400% | 193 ms | 159 ms | -17% |
| Java | An `int[]` search state in Day 10, and `long` arithmetic with a `BigInteger` fallback in Day 11 | 223 ms | 165 ms | -26% |
| Python | CPython 3.13 in place of CPython 3.11, and no cycle collector | 1.17 s | 1.09 s | -7% |

"Without" and "With" are the median suite runs of the code without and with the changes.
The samples of the code without the changes are in `benchmark/baseline/`.
On this machine, the time of the same code differs by as much as 5% between two benchmark runs.

The report section "Performance improvements" explains each change and shows the difference for each part.
It also lists the changes that are not in the code.

## Toolchains

The report used these toolchains:

| Language | Toolchain | Build |
|---|---|---|
| Java | OpenJDK 25 | Gradle, default JVM options |
| Python | CPython 3.13.15 | No options. The program stops the cycle collector. |
| C++ | Apple clang 21.0.0 | `-std=c++20 -O3` |
| Rust | rustc 1.100.1 | `cargo build --release` with link-time optimization |
| Go | Go 1.27.5 | `go build`. The program sets the garbage collector target to 400%. |

## Limits of the comparison

The five implementations use the same algorithms, but they are not fully equal.
For example, Java uses `BigDecimal` in Day 7. C++, Rust, and Go use 64-bit numbers for the same work.
The report gives the full list in its section "Limits of the comparison".
