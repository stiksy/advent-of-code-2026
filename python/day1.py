"""Day 1: Dusty Shed."""
from collections import Counter


def multiply_three_most_common_ids(lines):
    return _multiply_three_ids(lines, most_common=True)


def multiply_three_least_common_ids(lines):
    return _multiply_three_ids(lines, most_common=False)


def _multiply_three_ids(lines, most_common):
    counts = Counter(int(line) for line in lines)
    if len(counts) < 3:
        raise ValueError("Expected at least three distinct IDs")

    first, second, third = sorted(counts, key=counts.get, reverse=most_common)[:3]
    return first * second * third
