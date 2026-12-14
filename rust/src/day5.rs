//! Day 5: Rhythmic Factory.

use crate::fast_hash::HashSet;

use crate::text::to_int;

const MAX_DISPLAY_VALUE: i64 = 9999;

type Button = Box<dyn Fn(i64) -> i64>;

pub fn sum_reachable_values(labels: &str) -> i64 {
    sum_reachable(labels, 3, i64::MAX)
}

pub fn sum_reachable_four_digit_values(labels: &str) -> i64 {
    // A shortest path cannot revisit a display value, so at most 9999 presses are needed.
    sum_reachable(labels, MAX_DISPLAY_VALUE, MAX_DISPLAY_VALUE)
}

fn sum_reachable(labels: &str, max_presses: i64, max_value: i64) -> i64 {
    let buttons: Vec<Button> = labels.split_whitespace().map(parse_button).collect();

    let mut frontier = HashSet::from_iter([0]);
    let mut seen = frontier.clone();
    let mut sum = 0;

    let mut presses = 0;
    while presses < max_presses && !frontier.is_empty() {
        let mut next = HashSet::default();
        for &value in &frontier {
            for button in &buttons {
                let result = button(value);
                if result <= max_value && seen.insert(result) {
                    next.insert(result);
                    sum += result;
                }
            }
        }
        frontier = next;
        presses += 1;
    }

    sum
}

fn parse_button(label: &str) -> Button {
    let button = label
        .strip_prefix('[')
        .and_then(|rest| rest.strip_suffix(']'))
        .unwrap_or_else(|| panic!("Invalid button: {label}"));

    if button == "oct" {
        return Box::new(|value| to_int(&format!("{value:o}")));
    }
    if button == "bksp" {
        return Box::new(|value| value / 10);
    }
    if is_number(button) {
        let digits = button.to_string();
        return Box::new(move |value| to_int(&format!("{value}{digits}")));
    }
    if let Some(operand) = button.strip_prefix('*').filter(|text| is_number(text)) {
        let factor = to_int(operand);
        return Box::new(move |value| value * factor);
    }
    if let Some(operand) = button.strip_prefix('/').filter(|text| is_number(text)) {
        if !operand.starts_with('0') {
            let divisor = to_int(operand);
            return Box::new(move |value| value / divisor);
        }
    }
    if let [from, b'-', b'>', to] = *button.as_bytes() {
        if from.is_ascii_digit() && to.is_ascii_digit() {
            let from = from as char;
            let to = (to as char).to_string();
            return Box::new(move |value| to_int(&value.to_string().replace(from, &to)));
        }
    }
    panic!("Invalid button: [{button}]");
}

fn is_number(text: &str) -> bool {
    !text.is_empty() && text.bytes().all(|digit| digit.is_ascii_digit())
}
