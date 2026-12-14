//! Day 4: Perilous Pier.

pub fn total_instructions(barcodes: &[String]) -> usize {
    barcodes
        .iter()
        .map(|barcode| minimum_instructions(barcode.as_bytes()))
        .sum()
}

pub fn instructions_for_joined_barcode(lines: &[String]) -> usize {
    minimum_instructions(lines.concat().as_bytes())
}

fn minimum_instructions(barcode: &[u8]) -> usize {
    assert!(!barcode.is_empty(), "Barcode must not be empty");

    (1..barcode.len())
        .find(|&length| can_repeat(barcode, length))
        .unwrap_or(barcode.len())
}

fn can_repeat(barcode: &[u8], length: usize) -> bool {
    let mut instructions = vec![0u8; length];
    for (i, &color) in barcode.iter().enumerate() {
        if color == b'?' {
            continue;
        }

        let slot = i % length;
        if instructions[slot] != 0 && instructions[slot] != color {
            return false;
        }
        instructions[slot] = color;
    }
    true
}
