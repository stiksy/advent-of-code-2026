#!/usr/bin/env python3
"""Builds the five implementations, runs the benchmark, and writes the report.

Usage: python3 benchmark/run.py [--iterations N] [--startup-runs N]
                                [--languages ID ...] [--no-build]

Each language runs alone, one after the other. The raw samples go to
benchmark/results/, and benchmark/report.py makes benchmark/report.html.
The Python implementation runs with the interpreter that runs this script.
"""
import argparse
import json
import os
import platform
import shutil
import subprocess
import sys
import time
from datetime import datetime
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RESULTS = ROOT / "benchmark" / "results"
JAR = "java/build/install/advent-of-code-2026/lib/advent-of-code-2026-1.0-SNAPSHOT.jar"
CARGO = shutil.which("cargo") or str(Path.home() / ".cargo" / "bin" / "cargo")
RUSTC = str(Path(CARGO).with_name("rustc"))

# Run order. Each build step is a (directory, command) pair.
LANGUAGES = [
    {
        "id": "cpp",
        "name": "C++",
        "build": [(".", ["make", "-C", "cpp"])],
        "run": ["cpp/build/aoc", "inputs"],
        "version": ["c++", "--version"],
        "flags": "c++ -std=c++20 -O3",
    },
    {
        "id": "rust",
        "name": "Rust",
        "build": [("rust", [CARGO, "build", "--release", "--quiet"])],
        "run": ["rust/target/release/aoc", "inputs"],
        "version": [RUSTC, "--version"],
        "flags": "cargo build --release (opt-level 3, LTO, 1 codegen unit, panic = abort)",
    },
    {
        "id": "go",
        "name": "Go",
        "build": [("go", ["go", "build", "-o", "build/aoc", "."])],
        "run": ["go/build/aoc", "inputs"],
        "version": ["go", "version"],
        "flags": "go build (default optimizations), GC target 400% in main.go",
    },
    {
        "id": "java",
        "name": "Java",
        "build": [("java", ["./gradlew", "--no-daemon", "--console=plain", "--quiet", "installDist"])],
        "run": ["java", "-cp", JAR, "org.example.Main"],
        "version": ["java", "-version"],
        "flags": "javac (Gradle), default JVM options",
    },
    {
        "id": "python",
        "name": "Python",
        "build": [],
        "run": [sys.executable, "python/main.py", "inputs"],
        "version": [sys.executable, "--version"],
        "flags": "CPython, cycle collector off in main.py",
    },
]


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--iterations", type=int, default=1000, help="suite runs per language")
    parser.add_argument("--startup-runs", type=int, default=20, help="cold process launches per language")
    parser.add_argument("--languages", nargs="+", choices=[language["id"] for language in LANGUAGES])
    parser.add_argument("--no-build", action="store_true", help="use the existing binaries")
    options = parser.parse_args()

    languages = [language for language in LANGUAGES
                 if not options.languages or language["id"] in options.languages]
    RESULTS.mkdir(parents=True, exist_ok=True)
    keep_awake()

    if not options.no_build:
        for language in languages:
            for directory, command in language["build"]:
                log(f"build {language['id']}: {' '.join(command)}")
                subprocess.run(command, cwd=ROOT / directory, check=True)

    meta = {
        "generated": datetime.now().astimezone().isoformat(timespec="seconds"),
        "iterations": options.iterations,
        "startup_runs": options.startup_runs,
        "machine": machine(),
        "load_average": [round(os.getloadavg()[0], 2)],
        "languages": [],
    }
    for language in languages:
        log(f"benchmark {language['id']}: {options.iterations} suite runs")
        seconds = benchmark(language, options.iterations)
        log(f"benchmark {language['id']}: done in {seconds:.1f} s")
        meta["languages"].append({
            "id": language["id"],
            "name": language["name"],
            "version": version(language["version"]),
            "flags": language["flags"],
            "command": " ".join(display(language["run"])),
            "bench_seconds": round(seconds, 2),
        })

    for language, entry in zip(languages, meta["languages"]):
        log(f"cold start {language['id']}: {options.startup_runs} process launches")
        entry["startup_seconds"] = cold_starts(language, options.startup_runs)

    meta["load_average"].append(round(os.getloadavg()[0], 2))
    check_answers(languages)
    (RESULTS / "meta.json").write_text(json.dumps(meta, indent=2) + "\n")
    subprocess.run([sys.executable, str(ROOT / "benchmark" / "report.py")], check=True)


def benchmark(language, iterations):
    """Runs the suite in one process and saves one line of samples per part."""
    start = time.perf_counter()
    result = subprocess.run(language["run"] + [str(iterations)], cwd=ROOT, check=True,
                            stdout=subprocess.PIPE, text=True)
    seconds = time.perf_counter() - start
    (RESULTS / f"{language['id']}.tsv").write_text(result.stdout)
    return seconds


def cold_starts(language, runs):
    """Measures the wall time of a new process that runs the suite one time."""
    seconds = []
    for _ in range(runs):
        start = time.perf_counter()
        subprocess.run(language["run"], cwd=ROOT, check=True, stdout=subprocess.DEVNULL)
        seconds.append(round(time.perf_counter() - start, 6))
    return seconds


def check_answers(languages):
    answers = {}
    for language in languages:
        for line in (RESULTS / f"{language['id']}.tsv").read_text().splitlines():
            label, answer, _ = line.split("\t")
            expected = answers.setdefault(label, answer)
            if answer != expected:
                sys.exit(f"error: {language['id']} gives {answer} for {label}, expected {expected}")
    log(f"answers: {len(answers)} parts agree in {len(languages)} languages")


def version(command):
    result = subprocess.run(command, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, check=True)
    return result.stdout.splitlines()[0].strip()


def display(command):
    """Shortens absolute paths in a command for the report."""
    return [Path(word).name if word.startswith("/") else word for word in command]


def machine():
    info = {"os": f"{platform.system()} {platform.release()}", "arch": platform.machine(),
            "cpu": platform.processor(), "cores": os.cpu_count()}
    if platform.system() == "Darwin":
        info["os"] = "macOS " + platform.mac_ver()[0]
        info["cpu"] = sysctl("machdep.cpu.brand_string")
        info["memory_gb"] = round(int(sysctl("hw.memsize")) / 2 ** 30)
        info["performance_cores"] = int(sysctl("hw.perflevel0.physicalcpu"))
    return info


def sysctl(name):
    return subprocess.run(["sysctl", "-n", name], stdout=subprocess.PIPE, text=True, check=True).stdout.strip()


def keep_awake():
    """Stops macOS idle sleep until this script exits."""
    if platform.system() == "Darwin":
        subprocess.Popen(["caffeinate", "-i", "-w", str(os.getpid())])


def log(message):
    print(f"[{datetime.now():%H:%M:%S}] {message}", file=sys.stderr, flush=True)


if __name__ == "__main__":
    main()
