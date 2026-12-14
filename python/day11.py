"""Day 11: Sprawling Warehouse."""


def location_id(program, item):
    acc = item
    for line in program:
        adds, value, comparison, threshold = _parse(line)
        if _applies(comparison, threshold, acc):
            acc = acc + value if adds else value - acc
    return acc


def count_matching_locations(program, item):
    ranges = [(item, item)]
    for line in reversed(program):
        adds, value, comparison, threshold = _parse(line)
        predecessors = []

        for range_first, range_last in ranges:
            if adds:
                first, last = range_first - value, range_last - value
            else:
                first, last = value - range_last, value - range_first

            # The inverse must satisfy the condition; an unchanged predecessor must fail it.
            if comparison == "<":
                _add_range(predecessors, first, min(last, threshold - 1))
                _add_range(predecessors, max(range_first, threshold), range_last)
            elif comparison == ">":
                _add_range(predecessors, max(first, threshold + 1), last)
                _add_range(predecessors, range_first, min(range_last, threshold))
            else:
                _add_range(predecessors, first, last)
        ranges = _merge_ranges(predecessors)

    return sum(last - first + 1 for first, last in ranges)


def _applies(comparison, threshold, acc):
    if comparison == "<":
        return acc < threshold
    if comparison == ">":
        return acc > threshold
    return True


def _parse(line):
    """Returns whether the instruction adds, its value, and its optional condition."""
    tokens = line.split()
    conditional = len(tokens) == 9 and tokens[5:7] == ["if", "acc"] and tokens[7] in ("<", ">")
    if tokens[:2] != ["acc", "="] or not (len(tokens) == 5 or conditional):
        raise ValueError(f"Invalid accumulator instruction: {line}")

    if tokens[2:4] == ["acc", "+"]:
        adds, value = True, int(tokens[4])
    elif tokens[3:5] == ["-", "acc"]:
        adds, value = False, int(tokens[2])
    else:
        raise ValueError(f"Invalid accumulator instruction: {line}")

    if conditional:
        return adds, value, tokens[7], int(tokens[8])
    return adds, value, "", 0


def _add_range(ranges, first, last):
    if first <= last:
        ranges.append((first, last))


def _merge_ranges(ranges):
    ranges.sort()
    merged = []
    for first, last in ranges:
        if not merged or first > merged[-1][1] + 1:
            merged.append((first, last))
        else:
            merged[-1] = (merged[-1][0], max(merged[-1][1], last))
    return merged
