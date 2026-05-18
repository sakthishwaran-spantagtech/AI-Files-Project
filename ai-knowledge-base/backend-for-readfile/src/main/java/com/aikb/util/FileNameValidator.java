package com.aikb.util;

import com.aikb.exception.InvalidFileNameException;

public final class FileNameValidator {

    private static final String VALID_PATTERN = "^[a-zA-Z0-9_\\-]+\\.txt$";

    private FileNameValidator() {}

    /**
     * Ensures the file name is safe (no path traversal, valid characters)
     * and normalizes it to always carry the .txt suffix.
     */
    public static String normalize(String rawName) {
        if (rawName == null || rawName.isBlank()) {
            throw new InvalidFileNameException("File name must not be blank");
        }
        String name = rawName.trim();
        if (name.contains("/") || name.contains("\\") || name.contains("..")) {
            throw new InvalidFileNameException("File name contains illegal characters");
        }
        if (!name.toLowerCase().endsWith(".txt")) {
            name = name + ".txt";
        }
        if (!name.matches(VALID_PATTERN)) {
            throw new InvalidFileNameException(
                "File name must only contain letters, digits, '_' and '-' (with .txt extension)");
        }
        return name;
    }
}
