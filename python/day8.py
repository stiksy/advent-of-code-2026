"""Day 8: Word Pass."""

PART_TWO_OFFSET = 100_000_000_000_000


def password(lines):
    return _password(lines, 0)


def distant_password(lines):
    return _password(lines, PART_TWO_OFFSET)


def _password(lines, offset):
    if len(lines) != 3:
        raise ValueError("Expected a seed, password start, and password length")

    seed = _read_value(lines[0], "Seed: ")
    start = int(_read_value(lines[1], "Password start: "))
    length = int(_read_value(lines[2], "Password length: "))
    if start < 1 or length < 1:
        raise ValueError("Password start and length must be positive")

    first = start + offset
    last = first + length - 1
    if len(seed) == 1 and last > 2:
        raise ValueError("Seed is too short for step 2")

    return "".join(_letter_at(seed, first + i) for i in range(length))


def _letter_at(seed, position):
    while position > len(seed):
        appended_position = position - len(seed)
        step = _step_for(appended_position)
        position_in_block = appended_position - _triangular(step - 1)
        # Step N appends source positions 2N-1 down to N.
        position = 2 * step - position_in_block
    return seed[position - 1]


def _step_for(appended_position):
    low = 1
    high = min(appended_position, 1 << 32)
    while low < high:
        middle = (low + high + 1) // 2
        if _triangular(middle - 1) < appended_position:
            low = middle
        else:
            high = middle - 1
    return low


def _triangular(n):
    return n * (n + 1) // 2


def _read_value(line, prefix):
    if not line.startswith(prefix) or len(line) == len(prefix):
        raise ValueError(f"Expected a value for {prefix.rstrip()}")
    return line[len(prefix):]
