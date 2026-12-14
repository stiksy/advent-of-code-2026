// Package day7 solves Day 7: Lava Flows.
package day7

import (
	"fmt"
	"strconv"
	"strings"

	"aoc2026/text"
)

const target = "X"

type offset struct {
	x, y int64
}

type point struct {
	x, y float64
}

type rule struct {
	offset     offset
	references []string
}

type equation struct {
	coefficients map[string]int64
	result       offset
}

func ShovelPosition(instructions []string) string {
	return formatPoint(resolve("SHOVEL", parseRules(instructions), map[string]point{}, map[string]bool{}))
}

func BuriedPosition(instructions []string) string {
	pivots := make(map[string]equation)
	for _, line := range instructions {
		name, definition := splitInstruction(line)
		rule := parseRule(definition)
		coefficients := map[string]int64{name: 1}
		if len(rule.references) == 2 {
			coefficients[name] = 2
		}
		for _, reference := range rule.references {
			addCoefficient(coefficients, reference, -1)
		}

		current := equation{coefficients, rule.offset}
		for len(current.coefficients) > 0 {
			// Eliminate every other location before X so its pivot gives X directly.
			pivot := firstPivot(current.coefficients)
			previous, found := pivots[pivot]
			if !found {
				pivots[pivot] = current
				break
			}
			current = eliminate(current, pivot, previous)
		}
		if len(current.coefficients) == 0 && current.result != (offset{}) {
			panic("inconsistent location instructions")
		}
	}

	solved, found := pivots[target]
	if !found {
		panic("the instructions do not uniquely locate X")
	}
	divisor := float64(solved.coefficients[target])
	return formatPoint(point{float64(solved.result.x) / divisor, float64(solved.result.y) / divisor})
}

func firstPivot(coefficients map[string]int64) string {
	pivot, found := "", false
	for name := range coefficients {
		if !found || pivotBefore(name, pivot) {
			pivot, found = name, true
		}
	}
	return pivot
}

// pivotBefore orders the names so that the target comes last.
func pivotBefore(a, b string) bool {
	if (a == target) != (b == target) {
		return b == target
	}
	return a < b
}

func eliminate(current equation, pivot string, other equation) equation {
	leftFactor := other.coefficients[pivot]
	rightFactor := -current.coefficients[pivot]
	// Dividing both factors by their GCD keeps every number inside 64 bits.
	divisor := gcd(leftFactor, rightFactor)
	leftFactor /= divisor
	rightFactor /= divisor

	remaining := make(map[string]int64, len(current.coefficients)+len(other.coefficients))
	for name, value := range current.coefficients {
		addCoefficient(remaining, name, value*leftFactor)
	}
	for name, value := range other.coefficients {
		addCoefficient(remaining, name, value*rightFactor)
	}
	return equation{remaining, offset{
		current.result.x*leftFactor + other.result.x*rightFactor,
		current.result.y*leftFactor + other.result.y*rightFactor,
	}}
}

func gcd(a, b int64) int64 {
	for b != 0 {
		a, b = b, a%b
	}
	if a < 0 {
		return -a
	}
	return a
}

func addCoefficient(coefficients map[string]int64, name string, value int64) {
	total := coefficients[name] + value
	if total == 0 {
		delete(coefficients, name)
	} else {
		coefficients[name] = total
	}
}

func parseRules(instructions []string) map[string][]string {
	rules := make(map[string][]string)
	for _, line := range instructions {
		name, definition := splitInstruction(line)
		rules[name] = append(rules[name], definition)
	}
	return rules
}

func splitInstruction(line string) (name, definition string) {
	name, definition, found := strings.Cut(line, " is ")
	if !found {
		panic(fmt.Sprintf("invalid location instruction: %s", line))
	}
	return name, definition
}

func resolve(name string, rules map[string][]string, known map[string]point, visiting map[string]bool) point {
	if position, found := known[name]; found {
		return position
	}

	definitions, found := rules[name]
	if !found {
		panic(fmt.Sprintf("unknown location: %s", name))
	}
	if len(definitions) != 1 {
		panic(fmt.Sprintf("duplicate location: %s", name))
	}
	if visiting[name] {
		panic(fmt.Sprintf("circular location reference: %s", name))
	}
	visiting[name] = true

	rule := parseRule(definitions[0])
	var position point
	switch len(rule.references) {
	case 2:
		first := resolve(rule.references[0], rules, known, visiting)
		second := resolve(rule.references[1], rules, known, visiting)
		position = point{(first.x + second.x) / 2, (first.y + second.y) / 2}
	case 1:
		origin := resolve(rule.references[0], rules, known, visiting)
		position = point{origin.x + float64(rule.offset.x), origin.y + float64(rule.offset.y)}
	default:
		position = point{float64(rule.offset.x), float64(rule.offset.y)}
	}

	delete(visiting, name)
	known[name] = position
	return position
}

func parseRule(definition string) rule {
	if position, found := strings.CutPrefix(definition, "at "); found {
		return rule{offset: parseOffset(position)}
	}
	if names, found := strings.CutPrefix(definition, "between "); found {
		first, second, found := strings.Cut(names, " and ")
		if !found {
			panic(fmt.Sprintf("invalid midpoint instruction: %s", definition))
		}
		return rule{references: []string{first, second}}
	}
	shift, origin, found := strings.Cut(definition, " from ")
	if !found {
		panic(fmt.Sprintf("invalid offset instruction: %s", definition))
	}
	return rule{parseOffset(shift), []string{origin}}
}

func parseOffset(coordinates string) offset {
	x, y, found := strings.Cut(coordinates, ",")
	if !found {
		panic(fmt.Sprintf("invalid coordinates: %s", coordinates))
	}
	return offset{text.ToInt(x), text.ToInt(y)}
}

func formatPoint(position point) string {
	return strconv.FormatFloat(position.x, 'f', -1, 64) + "," + strconv.FormatFloat(position.y, 'f', -1, 64)
}
