package com.feeblescholar.storemanager.filehandler;

import org.jetbrains.annotations.NotNull;

/**
 * Creates the {@link FileHandler}s of the supported file types.
 */
public interface AbstractFileHandlerFactory {
    /**
     * The file formats the DSL can be stored in.
     */
    enum FileType {
        XML
    }

    /**
     * @param fileType The format the handler reads and writes.
     * @return A handler of the given file type.
     */
    FileHandler createFileHandler(@NotNull FileType fileType);
}
