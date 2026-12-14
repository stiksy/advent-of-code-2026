"""Day 4: Perilous Pier."""


def total_instructions(barcodes):
    return sum(_minimum_instructions(barcode) for barcode in barcodes)


def instructions_for_joined_barcode(lines):
    return _minimum_instructions("".join(lines))


def _minimum_instructions(barcode):
    if not barcode:
        raise ValueError("Barcode must not be empty")

    for length in range(1, len(barcode)):
        if _can_repeat(barcode, length):
            return length
    return len(barcode)


def _can_repeat(barcode, length):
    instructions = [None] * length
    for i, color in enumerate(barcode):
        if color == "?":
            continue

        slot = i % length
        if instructions[slot] is not None and instructions[slot] != color:
            return False
        instructions[slot] = color
    return True
