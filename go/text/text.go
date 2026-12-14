// Package text has the parsing helpers that the solutions share.
package text

import (
	"fmt"
	"strconv"
)

// ToInt parses a whole decimal integer. A leading plus sign is permitted.
func ToInt(text string) int64 {
	value, err := strconv.ParseInt(text, 10, 64)
	if err != nil {
		panic(fmt.Sprintf("invalid number: %q", text))
	}
	return value
}
