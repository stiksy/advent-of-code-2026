//! Day 7: Lava Flows.

use crate::fast_hash::{HashMap, HashSet};

use crate::text::to_int;

const TARGET: &str = "X";

type Offset = (i64, i64);
type Point = (f64, f64);
type Rules<'a> = HashMap<&'a str, Vec<&'a str>>;
type Coefficients<'a> = HashMap<&'a str, i64>;

struct Rule<'a> {
    offset: Offset,
    references: Vec<&'a str>,
}

struct Equation<'a> {
    coefficients: Coefficients<'a>,
    result: Offset,
}

pub fn shovel_position(instructions: &[String]) -> String {
    let rules = parse_rules(instructions);
    format_point(resolve(
        "SHOVEL",
        &rules,
        &mut HashMap::default(),
        &mut HashSet::default(),
    ))
}

pub fn buried_position(instructions: &[String]) -> String {
    let mut pivots: HashMap<&str, Equation> = HashMap::default();
    for line in instructions {
        let (name, definition) = split_instruction(line);
        let rule = parse_rule(definition);
        let own_coefficient = if rule.references.len() == 2 { 2 } else { 1 };
        let mut coefficients = Coefficients::from_iter([(name, own_coefficient)]);
        for reference in &rule.references {
            add_coefficient(&mut coefficients, reference, -1);
        }

        let mut equation = Equation {
            coefficients,
            result: rule.offset,
        };
        loop {
            if equation.coefficients.is_empty() {
                assert!(
                    equation.result == (0, 0),
                    "Inconsistent location instructions"
                );
                break;
            }
            // Eliminate every other location before X so its pivot gives X directly.
            let pivot = *equation
                .coefficients
                .keys()
                .min_by_key(|&&name| (name == TARGET, name))
                .unwrap();
            let Some(previous) = pivots.get(pivot) else {
                pivots.insert(pivot, equation);
                break;
            };
            equation = eliminate(&equation, pivot, previous);
        }
    }

    let target = pivots
        .get(TARGET)
        .expect("The instructions do not uniquely locate X");
    let divisor = target.coefficients[TARGET] as f64;
    format_point((
        target.result.0 as f64 / divisor,
        target.result.1 as f64 / divisor,
    ))
}

fn eliminate<'a>(equation: &Equation<'a>, pivot: &str, other: &Equation<'a>) -> Equation<'a> {
    let mut left_factor = other.coefficients[pivot];
    let mut right_factor = -equation.coefficients[pivot];
    // Dividing both factors by their GCD keeps every number inside 64 bits.
    let divisor = gcd(left_factor, right_factor);
    left_factor /= divisor;
    right_factor /= divisor;

    let mut coefficients = Coefficients::default();
    for (&name, &value) in &equation.coefficients {
        add_coefficient(&mut coefficients, name, value * left_factor);
    }
    for (&name, &value) in &other.coefficients {
        add_coefficient(&mut coefficients, name, value * right_factor);
    }
    let result = (
        equation.result.0 * left_factor + other.result.0 * right_factor,
        equation.result.1 * left_factor + other.result.1 * right_factor,
    );
    Equation {
        coefficients,
        result,
    }
}

fn gcd(mut a: i64, mut b: i64) -> i64 {
    while b != 0 {
        (a, b) = (b, a % b);
    }
    a.abs()
}

fn add_coefficient<'a>(coefficients: &mut Coefficients<'a>, name: &'a str, value: i64) {
    let total = coefficients.get(name).copied().unwrap_or(0) + value;
    if total == 0 {
        coefficients.remove(name);
    } else {
        coefficients.insert(name, total);
    }
}

fn parse_rules(instructions: &[String]) -> Rules<'_> {
    let mut rules = Rules::default();
    for line in instructions {
        let (name, definition) = split_instruction(line);
        rules.entry(name).or_default().push(definition);
    }
    rules
}

fn split_instruction(line: &str) -> (&str, &str) {
    line.split_once(" is ")
        .unwrap_or_else(|| panic!("Invalid location instruction: {line}"))
}

fn resolve<'a>(
    name: &'a str,
    rules: &Rules<'a>,
    known: &mut HashMap<&'a str, Point>,
    visiting: &mut HashSet<&'a str>,
) -> Point {
    if let Some(&point) = known.get(name) {
        return point;
    }

    let definitions = rules
        .get(name)
        .unwrap_or_else(|| panic!("Unknown location: {name}"));
    assert!(definitions.len() == 1, "Duplicate location: {name}");
    assert!(visiting.insert(name), "Circular location reference: {name}");

    let rule = parse_rule(definitions[0]);
    let point = match rule.references[..] {
        [first, second] => {
            let first = resolve(first, rules, known, visiting);
            let second = resolve(second, rules, known, visiting);
            ((first.0 + second.0) / 2.0, (first.1 + second.1) / 2.0)
        }
        [origin] => {
            let origin = resolve(origin, rules, known, visiting);
            (
                origin.0 + rule.offset.0 as f64,
                origin.1 + rule.offset.1 as f64,
            )
        }
        _ => (rule.offset.0 as f64, rule.offset.1 as f64),
    };

    visiting.remove(name);
    known.insert(name, point);
    point
}

fn parse_rule(rule: &str) -> Rule<'_> {
    if let Some(position) = rule.strip_prefix("at ") {
        return Rule {
            offset: parse_offset(position),
            references: vec![],
        };
    }
    if let Some(names) = rule.strip_prefix("between ") {
        let (first, second) = names
            .split_once(" and ")
            .unwrap_or_else(|| panic!("Invalid midpoint instruction: {rule}"));
        return Rule {
            offset: (0, 0),
            references: vec![first, second],
        };
    }
    let (shift, origin) = rule
        .split_once(" from ")
        .unwrap_or_else(|| panic!("Invalid offset instruction: {rule}"));
    Rule {
        offset: parse_offset(shift),
        references: vec![origin],
    }
}

fn parse_offset(text: &str) -> Offset {
    let (x, y) = text
        .split_once(',')
        .unwrap_or_else(|| panic!("Invalid coordinates: {text}"));
    (to_int(x), to_int(y))
}

fn format_point(point: Point) -> String {
    format!("{},{}", point.0, point.1)
}
