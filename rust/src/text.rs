//! Parsing helpers that the solutions share.

/// Parses a whole decimal integer. A leading plus sign is permitted.
pub fn to_int(text: &str) -> i64 {
    text.parse()
        .unwrap_or_else(|_| panic!("Invalid number: {text:?}"))
}
