package org.example;

import java.util.List;

public class Day4 {
    public int totalInstructions(List<String> barcodes) {
        int total = 0;
        for (String barcode : barcodes) {
            total += minimumInstructions(barcode);
        }
        return total;
    }

    public int instructionsForJoinedBarcode(List<String> lines) {
        return minimumInstructions(String.join("", lines));
    }

    private int minimumInstructions(String barcode) {
        if (barcode.isEmpty()) {
            throw new IllegalArgumentException("Barcode must not be empty");
        }

        for (int length = 1; length < barcode.length(); length++) {
            if (canRepeat(barcode, length)) {
                return length;
            }
        }
        return barcode.length();
    }

    private boolean canRepeat(String barcode, int length) {
        char[] instructions = new char[length];
        for (int i = 0; i < barcode.length(); i++) {
            char color = barcode.charAt(i);
            if (color == '?') {
                continue;
            }

            int slot = i % length;
            if (instructions[slot] != 0 && instructions[slot] != color) {
                return false;
            }
            instructions[slot] = color;
        }
        return true;
    }
}
