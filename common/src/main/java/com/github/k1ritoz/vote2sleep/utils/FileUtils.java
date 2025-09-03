package com.github.k1ritoz.vote2sleep.utils;

import com.github.k1ritoz.vote2sleep.Vote2Sleep;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * Utility class for file operations
 */
public class FileUtils {

    /**
     * Ensure a directory exists, creating it if necessary
     * @param directory The directory to ensure exists
     * @return true if directory exists or was created successfully
     */
    public static boolean ensureDirectoryExists(File directory) {
        if (!directory.exists()) {
            return directory.mkdirs();
        }
        return directory.isDirectory();
    }

    /**
     * Copy a resource from the jar to a file
     * @param resourcePath Path to resource in jar
     * @param targetFile Target file to copy to
     * @return true if copy was successful
     */
    public static boolean copyResourceToFile(String resourcePath, File targetFile) {
        try (InputStream inputStream = FileUtils.class.getResourceAsStream(resourcePath)) {
            if (inputStream == null) {
                Vote2Sleep.getInstance().getLogger().warn("Resource not found: " + resourcePath);
                return false;
            }

            // Ensure parent directory exists
            File parentDir = targetFile.getParentFile();
            if (parentDir != null && !ensureDirectoryExists(parentDir)) {
                Vote2Sleep.getInstance().getLogger().error("Failed to create parent directory: " + parentDir);
                return false;
            }

            Files.copy(inputStream, targetFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException e) {
            Vote2Sleep.getInstance().getLogger().error("Failed to copy resource to file", e);
            return false;
        }
    }

    /**
     * Read a file as a string
     * @param file The file to read
     * @return File contents as string, or null if error
     */
    public static String readFileAsString(File file) {
        try {
            return new String(Files.readAllBytes(file.toPath()));
        } catch (IOException e) {
            Vote2Sleep.getInstance().getLogger().error("Failed to read file: " + file, e);
            return null;
        }
    }

    /**
     * Write a string to a file
     * @param file The file to write to
     * @param content The content to write
     * @return true if write was successful
     */
    public static boolean writeStringToFile(File file, String content) {
        try {
            // Ensure parent directory exists
            File parentDir = file.getParentFile();
            if (parentDir != null && !ensureDirectoryExists(parentDir)) {
                Vote2Sleep.getInstance().getLogger().error("Failed to create parent directory: " + parentDir);
                return false;
            }

            Files.write(file.toPath(), content.getBytes());
            return true;
        } catch (IOException e) {
            Vote2Sleep.getInstance().getLogger().error("Failed to write file: " + file, e);
            return false;
        }
    }

    /**
     * Delete a file or directory recursively
     * @param file The file or directory to delete
     * @return true if deletion was successful
     */
    public static boolean deleteRecursively(File file) {
        if (!file.exists()) {
            return true;
        }

        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    if (!deleteRecursively(child)) {
                        return false;
                    }
                }
            }
        }

        return file.delete();
    }

    /**
     * Get file extension from filename
     * @param filename The filename
     * @return File extension without dot, or empty string if no extension
     */
    public static String getFileExtension(String filename) {
        int lastDotIndex = filename.lastIndexOf('.');
        if (lastDotIndex > 0 && lastDotIndex < filename.length() - 1) {
            return filename.substring(lastDotIndex + 1);
        }
        return "";
    }

    /**
     * Get filename without extension
     * @param filename The filename
     * @return Filename without extension
     */
    public static String getFileNameWithoutExtension(String filename) {
        int lastDotIndex = filename.lastIndexOf('.');
        if (lastDotIndex > 0) {
            return filename.substring(0, lastDotIndex);
        }
        return filename;
    }

    /**
     * Check if a file is readable
     * @param file The file to check
     * @return true if file exists and is readable
     */
    public static boolean isReadable(File file) {
        return file.exists() && file.isFile() && file.canRead();
    }

    /**
     * Check if a file is writable
     * @param file The file to check
     * @return true if file can be written to
     */
    public static boolean isWritable(File file) {
        if (file.exists()) {
            return file.canWrite();
        } else {
            // Check if parent directory is writable
            File parent = file.getParentFile();
            return parent != null && parent.canWrite();
        }
    }
}