package org.example;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class PuzzleInput {
    private PuzzleInput() {
    }

    public static List<String> readLines(String fileName) {
        InputStream input = PuzzleInput.class.getClassLoader().getResourceAsStream(fileName);
        if (input == null) {
            throw new IllegalArgumentException("Input resource not found: " + fileName);
        }

        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                lines.add(line);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read input resource: " + fileName, e);
        }
        return lines;
    }
}
