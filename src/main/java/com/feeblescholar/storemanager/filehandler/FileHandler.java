package com.feeblescholar.storemanager.filehandler;

import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;

/**
 * File handler interface that allows DSL to be managed through files on the disk.
 */
public interface FileHandler {
    /**
     * Thrown when a file exists but its content is not in the format the handler expects.
     */
    class MalformedFileException extends IOException { //NOSONAR
        MalformedFileException(@NotNull String message) {
            super(message);
        }
    }

    /**
     * @param directory The target directory.
     * @param filename The name of the file to be written, without the extension (added by the handler).
     * @param dsl The DSL to be transcribed to the target file.
     * @throws IOException If the file cannot be written.
     */
    void writeToDirectory(@NotNull File directory, @NotNull String filename, @NotNull String dsl) throws IOException;

    /**
     * @param directory The source directory.
     * @param filename The name of the file to read from, without the extension (added by the handler).
     * @return The DSL transcribed from the source file.
     * @throws MalformedFileException If the file is not in the expected format.
     * @throws IOException If the file does not exist or cannot be read.
     */
    String readFromDirectory(@NotNull File directory, @NotNull String filename) throws IOException;
}
