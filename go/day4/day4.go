// Package day4 solves Day 4: Perilous Pier.
package day4

import "strings"

func TotalInstructions(barcodes []string) int {
	total := 0
	for _, barcode := range barcodes {
		total += minimumInstructions(barcode)
	}
	return total
}

func InstructionsForJoinedBarcode(lines []string) int {
	return minimumInstructions(strings.Join(lines, ""))
}

func minimumInstructions(barcode string) int {
	if barcode == "" {
		panic("barcode must not be empty")
	}

	for length := 1; length < len(barcode); length++ {
		if canRepeat(barcode, length) {
			return length
		}
	}
	return len(barcode)
}

func canRepeat(barcode string, length int) bool {
	instructions := make([]byte, length)
	for i := 0; i < len(barcode); i++ {
		color := barcode[i]
		if color == '?' {
			continue
		}

		slot := i % length
		if instructions[slot] != 0 && instructions[slot] != color {
			return false
		}
		instructions[slot] = color
	}
	return true
}
