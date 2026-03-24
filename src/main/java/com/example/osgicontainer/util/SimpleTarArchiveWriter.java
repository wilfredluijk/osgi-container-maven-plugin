package com.example.osgicontainer.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.Arrays;
import java.util.Map;

public final class SimpleTarArchiveWriter {

    private static final int RECORD_SIZE = 512;

    public void write(Path archiveFile, Map<String, Path> entries) throws IOException {
        try (OutputStream outputStream = Files.newOutputStream(archiveFile)) {
            for (Map.Entry<String, Path> entry : entries.entrySet()) {
                writeEntry(outputStream, entry.getKey(), entry.getValue());
            }
            outputStream.write(new byte[RECORD_SIZE * 2]);
        }
    }

    private void writeEntry(OutputStream outputStream, String entryName, Path source) throws IOException {
        byte[] header = new byte[RECORD_SIZE];
        long size = Files.size(source);
        FileTime lastModifiedTime = Files.getLastModifiedTime(source);

        writeString(header, 0, 100, normalizeEntryName(entryName));
        writeOctal(header, 100, 8, 0644);
        writeOctal(header, 108, 8, 0);
        writeOctal(header, 116, 8, 0);
        writeOctal(header, 124, 12, size);
        writeOctal(header, 136, 12, lastModifiedTime.toMillis() / 1000);
        Arrays.fill(header, 148, 156, (byte) ' ');
        header[156] = '0';
        writeString(header, 257, 6, "ustar");
        writeString(header, 263, 2, "00");
        writeChecksum(header);

        outputStream.write(header);
        try (InputStream inputStream = Files.newInputStream(source)) {
            inputStream.transferTo(outputStream);
        }
        int padding = (int) ((RECORD_SIZE - (size % RECORD_SIZE)) % RECORD_SIZE);
        if (padding > 0) {
            outputStream.write(new byte[padding]);
        }
    }

    private static void writeString(byte[] header, int offset, int length, String value) {
        byte[] bytes = value.getBytes(StandardCharsets.US_ASCII);
        int copyLength = Math.min(bytes.length, length);
        System.arraycopy(bytes, 0, header, offset, copyLength);
    }

    private static void writeOctal(byte[] header, int offset, int length, long value) {
        String octal = Long.toOctalString(value);
        int valueLength = Math.min(octal.length(), length - 1);
        int writeOffset = offset + length - valueLength - 1;
        for (int i = offset; i < writeOffset; i++) {
            header[i] = '0';
        }
        byte[] bytes = octal.substring(Math.max(0, octal.length() - valueLength)).getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(bytes, 0, header, writeOffset, valueLength);
        header[offset + length - 1] = 0;
    }

    private static void writeChecksum(byte[] header) {
        long checksum = 0;
        for (byte value : header) {
            checksum += value & 0xFF;
        }
        String checksumText = String.format("%06o", checksum);
        byte[] bytes = checksumText.getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(bytes, 0, header, 148, bytes.length);
        header[154] = 0;
        header[155] = (byte) ' ';
    }

    private static String normalizeEntryName(String entryName) {
        String normalized = entryName.replace('\\', '/');
        if (normalized.length() > 100) {
            throw new IllegalArgumentException("Tar entry name exceeds the 100 byte ustar limit: " + normalized);
        }
        return normalized;
    }
}
