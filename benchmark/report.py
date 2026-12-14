#!/usr/bin/env python3
"""Turns the raw benchmark samples into benchmark/report.html.

Usage: python3 benchmark/report.py

It reads benchmark/results/ (written by benchmark/run.py) and fills in
benchmark/report_template.html with the data and with benchmark/report.js.
The report is one file that has no external dependencies.

If benchmark/baseline/ has the samples of an earlier run, the report also
compares the two runs in its section "Performance improvements".
"""
import json
from math import exp, log, sqrt
from pathlib import Path

HERE = Path(__file__).resolve().parent
RESULTS = HERE / "results"
BASELINE = HERE / "baseline"

# The order of the languages in tables and legends.
DISPLAY_ORDER = ["java", "python", "cpp", "rust", "go"]
COLORS = {"java": "#E69F00", "python": "#CC79A7", "cpp": "#0072B2", "rust": "#D55E00", "go": "#009E73"}

DAYS = {
    1: "Dusty Shed", 2: "Fulminating Farmland", 3: "Foggy Forest", 4: "Perilous Pier",
    5: "Rhythmic Factory", 6: "Obscured Airfield", 7: "Lava Flows", 8: "Word Pass",
    9: "Peaceful Parlor", 10: "Icy Expanse", 11: "Sprawling Warehouse", 12: "Unfathomable Workshop",
}

# What the solution of each part does, and where the implementations are different.
WORK = {
    "Day 1 part 1": ("Counts IDs in a hash map, then sorts the counts", ""),
    "Day 1 part 2": ("Counts IDs in a hash map, then sorts the counts", ""),
    "Day 2 part 1": ("One loop over a string", ""),
    "Day 2 part 2": ("Greedy selection with six counters", ""),
    "Day 3 part 1": ("Nested loops over a grid", ""),
    "Day 3 part 2": ("Nested loops over a grid, with rotated squares", ""),
    "Day 4 part 1": ("Period search in many short strings", ""),
    "Day 4 part 2": ("Period search in one long string", ""),
    "Day 5 part 1": ("Breadth-first search, three levels, digit operations on text",
                     "Java parses the buttons with regular expressions."),
    "Day 5 part 2": ("Breadth-first search to a fixed point, hash sets", ""),
    "Day 6 part 1": ("Graph in hash maps, breadth-first search from the border", ""),
    "Day 6 part 2": ("Graph in hash maps, two breadth-first searches", ""),
    "Day 7 part 1": ("Recursive lookup with a cache",
                     "Number types are different: BigDecimal (Java), Fraction (Python), 64-bit float (C++, Rust, Go)."),
    "Day 7 part 2": ("Sparse Gaussian elimination in hash maps",
                     "Number types are different: BigDecimal (Java), unlimited integers (Python), "
                     "64-bit integers with reduced factors (C++, Rust, Go)."),
    "Day 8 part 1": ("Index arithmetic with a binary search", ""),
    "Day 8 part 2": ("Index arithmetic with a binary search", ""),
    "Day 9 part 1": ("Constraint propagation on a grid", ""),
    "Day 9 part 2": ("Constraint propagation with union-find", ""),
    "Day 10 part 1": ("Breadth-first search on a grid", ""),
    "Day 10 part 2": ("A* search on joint robot positions, hash map and heap",
                      "The type of the search state is different in each language."),
    "Day 11 part 1": ("Parses and runs 174 instructions",
                      "Java parses each line with a regular expression. The other implementations split the text."),
    "Day 11 part 2": ("Backward interval propagation, sort and merge",
                      "Number types are different: 64-bit integers, with BigInteger if a number is too large (Java), "
                      "unlimited integers (Python), 64-bit integers (C++, Rust, Go)."),
    "Day 12 part 1": ("Dijkstra on many small graphs in hash maps", ""),
}


def main():
    meta, languages, labels, answers, samples = load(RESULTS)
    totals = {language_id: [sum(run) for run in zip(*parts)] for language_id, parts in samples.items()}
    data = {
        "meta": {
            "generated": meta["generated"],
            "iterations": meta["iterations"],
            "startupRuns": meta["startup_runs"],
            "machine": meta["machine"],
            "loadAverage": meta.get("load_average"),
            "clockStep": clock_step(samples),
        },
        "languages": [
            {
                "id": language["id"],
                "name": language["name"],
                "color": COLORS[language["id"]],
                "version": language["version"],
                "flags": language["flags"],
                "command": language["command"],
                "benchSeconds": language["bench_seconds"],
            }
            for language in languages
        ],
        "parts": [
            {
                "label": label,
                "day": int(label.split()[1]),
                "part": int(label.split()[3]),
                "title": DAYS[int(label.split()[1])],
                "work": WORK[label][0],
                "note": WORK[label][1],
                "answer": answer,
            }
            for label, answer in zip(labels, answers)
        ],
        "stats": {language_id: [summarize(values) for values in parts]
                  for language_id, parts in samples.items()},
        "totals": {language_id: summarize(values) for language_id, values in totals.items()},
        "samples": samples,
        "totalSamples": totals,
        "startup": {
            language["id"]: summarize([round(seconds * 1e9) for seconds in language["startup_seconds"]])
            for language in languages
        },
    }
    data["partRatio"] = part_ratios(data["stats"])
    data["baseline"] = baseline(labels, answers)
    data["findings"] = findings(data)

    template = (HERE / "report_template.html").read_text()
    script = (HERE / "report.js").read_text()
    blob = json.dumps(data, separators=(",", ":")).replace("<", "\\u003c")
    report = template.replace("/*SCRIPT*/", script).replace("/*DATA*/", blob)
    (HERE / "report.html").write_text(report)
    print(f"wrote {HERE / 'report.html'}")


def load(directory):
    """Reads the metadata and the samples of one benchmark run."""
    meta = json.loads((directory / "meta.json").read_text())
    known = {language["id"]: language for language in meta["languages"]}
    languages = [known[language_id] for language_id in DISPLAY_ORDER if language_id in known]

    labels, answers, samples = None, None, {}
    for language in languages:
        rows = [line.split("\t") for line in (directory / f"{language['id']}.tsv").read_text().splitlines()]
        if labels is None:
            labels = [row[0] for row in rows]
            answers = [row[1] for row in rows]
        elif [row[0] for row in rows] != labels or [row[1] for row in rows] != answers:
            raise SystemExit(f"error: {language['id']} has different parts or answers in {directory.name}/")
        samples[language["id"]] = [[int(value) for value in row[2].split()] for row in rows]
    return meta, languages, labels, answers, samples


def baseline(labels, answers):
    """Returns the statistics of the run in benchmark/baseline/, which used the code before the performance changes."""
    if not (BASELINE / "meta.json").exists():
        return None
    meta, languages, old_labels, old_answers, samples = load(BASELINE)
    if (old_labels, old_answers) != (labels, answers):
        print("The baseline run has different parts or answers. The report does not compare the two runs.")
        return None
    return {
        "generated": meta["generated"],
        "iterations": meta["iterations"],
        "versions": {language["id"]: language["version"] for language in languages},
        "stats": {language_id: [summarize(values) for values in parts] for language_id, parts in samples.items()},
        "totals": {language_id: summarize([sum(run) for run in zip(*parts)])
                   for language_id, parts in samples.items()},
        "startup": {
            language["id"]: summarize([round(seconds * 1e9) for seconds in language["startup_seconds"]])
            for language in languages
        },
    }


def summarize(values):
    ordered = sorted(values)
    count = len(ordered)
    mean = sum(ordered) / count
    variance = sum((value - mean) ** 2 for value in ordered) / (count - 1) if count > 1 else 0.0
    return {
        "count": count,
        "min": ordered[0],
        "p25": quantile(ordered, 0.25),
        "median": quantile(ordered, 0.5),
        "mean": mean,
        "p75": quantile(ordered, 0.75),
        "p95": quantile(ordered, 0.95),
        "p99": quantile(ordered, 0.99),
        "max": ordered[-1],
        "stddev": sqrt(variance),
        "first": values[0],
    }


def quantile(ordered, fraction):
    position = fraction * (len(ordered) - 1)
    lower = int(position)
    upper = min(lower + 1, len(ordered) - 1)
    return ordered[lower] + (ordered[upper] - ordered[lower]) * (position - lower)


def part_ratios(stats):
    """Returns the geometric mean, over all parts, of the ratio to the fastest language in each part."""
    part_count = len(next(iter(stats.values())))
    fastest = [min(entries[part]["median"] for entries in stats.values()) for part in range(part_count)]
    return {
        language_id: exp(sum(log(entry["median"] / best) for entry, best in zip(entries, fastest)) / part_count)
        for language_id, entries in stats.items()
    }


def clock_step(samples):
    """Tells if the samples agree with the clock tick of Apple silicon, which is 125/3 ns."""
    values = [value for parts in samples.values() for part in parts for value in part]
    on_tick = sum(value % 125 in (0, 41, 42, 83, 84) for value in values)
    return on_tick >= 0.99 * len(values)


def findings(data):
    names = {language["id"]: language["name"] for language in data["languages"]}
    totals = data["totals"]
    ranked = sorted(totals, key=lambda language_id: totals[language_id]["median"])
    fastest = ranked[0]
    part_count = len(data["parts"])
    lines = [
        f"{names[fastest]} is the fastest language for the full suite. "
        f"Its median time for one suite run is {duration(totals[fastest]['median'])}."
    ]
    for language_id in ranked[1:]:
        ratio = totals[language_id]["median"] / totals[fastest]["median"]
        lines.append(
            f"The median suite run of {names[language_id]} takes {duration(totals[language_id]['median'])}. "
            f"That is {factor(ratio)} times the time of {names[fastest]}."
        )

    previous = data["baseline"]
    if previous:
        changes = [
            f"{100 * (totals[language_id]['median'] / previous['totals'][language_id]['median'] - 1):+.0f}% "
            f"in {names[language_id]}"
            for language_id in ranked if language_id in previous["totals"]
        ]
        lines.append(f"Compared with the previous run, the median suite time changed by {join(changes)}. "
                     'The section "Performance improvements" lists the changes in the code.')

    wins = {language_id: 0 for language_id in ranked}
    for part in range(part_count):
        wins[min(ranked, key=lambda language_id: data["stats"][language_id][part]["median"])] += 1
    winners = [f"{names[language_id]} in {count}" for language_id, count in wins.items() if count]
    lines.append(f"The language with the lowest median time is different from part to part: {join(winners)} "
                 f"of the {part_count} parts.")

    if "java" in totals:
        java = data["stats"]["java"]
        beaten = []
        for language_id in ranked:
            count = sum(java[part]["median"] < data["stats"][language_id][part]["median"]
                        for part in range(part_count))
            if language_id != "java" and count:
                beaten.append(f"{names[language_id]} in {count} parts")
        if beaten:
            lines.append(f"The median time of Java is lower than the median time of {join(beaten)}.")
        ratio = totals["java"]["first"] / totals["java"]["median"]
        if ratio >= 1.5:
            lines.append(
                f"The first Java suite run takes {duration(totals['java']['first'])}. "
                f"That is {factor(ratio)} times its median. "
                "The JVM loads classes and compiles the frequently used code during the first runs."
            )

    shares = {}
    for language_id in ranked:
        medians = [entry["median"] for entry in data["stats"][language_id]]
        heaviest = max(range(part_count), key=medians.__getitem__)
        shares[language_id] = (data["parts"][heaviest]["label"], medians[heaviest] / sum(medians))
    if len({label for label, _ in shares.values()}) == 1:
        label = shares[fastest][0]
        low = min(share for _, share in shares.values())
        high = max(share for _, share in shares.values())
        lines.append(f"{label} is the longest part in every language. "
                     f"It takes between {low:.0%} and {high:.0%} of the sum of the median part times. "
                     "As a result, the suite time depends strongly on this part.")
    by_ratio = sorted(data["partRatio"], key=data["partRatio"].get)
    lines.append(
        "The geometric mean of the part ratios gives each part the same weight. With this metric, the order is "
        + join([f"{names[language_id]} ({data['partRatio'][language_id]:.2f})" for language_id in by_ratio]) + "."
    )

    spreads = []
    for part, info in enumerate(data["parts"]):
        medians = [data["stats"][language_id][part]["median"] for language_id in ranked]
        spreads.append((max(medians) / min(medians), info["label"]))
    ratio, label = max(spreads)
    lines.append(f"The largest difference is in {label}. "
                 f"There, the slowest language takes {factor(ratio)} times the time of the fastest language.")

    startup = data["startup"]
    quickest = min(startup, key=lambda language_id: startup[language_id]["median"])
    slowest = max(startup, key=lambda language_id: startup[language_id]["median"])
    lines.append(
        f"A new process that solves the suite one time takes {duration(startup[quickest]['median'])} "
        f"in {names[quickest]} and {duration(startup[slowest]['median'])} in {names[slowest]}."
    )
    if "java" in startup:
        lines.append(
            f"A new Java process takes {duration(startup['java']['median'])} for one suite run. "
            f"The median suite run in the benchmark process takes {duration(totals['java']['median'])}."
        )
    return lines


def duration(nanoseconds):
    for limit, unit in ((1e3, "ns"), (1e6, "µs"), (1e9, "ms")):
        if nanoseconds < limit:
            return f"{significant(nanoseconds * 1e3 / limit)} {unit}"
    return f"{significant(nanoseconds / 1e9)} s"


def significant(value):
    return f"{value:.0f}" if value >= 100 else f"{value:.1f}" if value >= 10 else f"{value:.2f}"


def factor(ratio):
    return f"{ratio:.0f}" if ratio >= 20 else f"{ratio:.1f}"


def join(items):
    return items[0] if len(items) == 1 else ", ".join(items[:-1]) + " and " + items[-1]


if __name__ == "__main__":
    main()
