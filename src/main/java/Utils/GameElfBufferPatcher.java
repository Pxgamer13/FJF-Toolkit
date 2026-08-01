package Utils;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;

public final class GameElfBufferPatcher {

    private static final byte[] AFS_MAGIC = {
        0x41, 0x46, 0x53, 0x00
    };

    /*
     * En los ELF originales revisados:
     *
     * 3_403_120 -> ushort 0
     * 3_403_122 -> buffer del archivo AFS número 0
     */
    private static final long ELF_BUFFER_TABLE_OFFSET = 3_403_122L;

    private static final int SECTOR_SIZE = 2048;
    private static final int AFS_ENTRY_SIZE = 8;
    private static final int AFS_HEADER_SIZE = 8;

    private GameElfBufferPatcher() {
    }

    public static PatchResult patch(
            Path elfPath,
            Path afsPath
    ) throws IOException {

        validateRegularFile(elfPath, "ELF");
        validateRegularFile(afsPath, "AFSDATA.AFS");

        AfsBufferTable bufferTable
                = readAfsBufferTable(afsPath);

        long requiredElfSize
                = ELF_BUFFER_TABLE_OFFSET
                + ((long) bufferTable.fileCount * 2L);

        long elfSize
                = Files.size(elfPath);

        if (elfSize < requiredElfSize) {
            throw new IOException(
                    "The ELF is too small for the buffer table. "
                    + "Required at least "
                    + requiredElfSize
                    + " bytes, but found "
                    + elfSize
                    + "."
            );
        }

        int changedEntries = 0;
        int unchangedEntries = 0;

        try (RandomAccessFile elf
                = new RandomAccessFile(
                        elfPath.toFile(),
                        "rw"
                )) {

            elf.seek(
                    ELF_BUFFER_TABLE_OFFSET
            );

            for (int index = 0;
                    index < bufferTable.fileCount;
                    index++) {

                int newSectorCount
                        = bufferTable.sectorCounts[index];

                int oldSectorCount
                        = readUnsignedShortLE(elf);

                if (oldSectorCount != newSectorCount) {
                    changedEntries++;
                } else {
                    unchangedEntries++;
                }

                elf.seek(
                        elf.getFilePointer() - 2L
                );

                writeUnsignedShortLE(
                        elf,
                        newSectorCount
                );
            }
        }

        return new PatchResult(
                elfPath,
                bufferTable.fileCount,
                changedEntries,
                unchangedEntries,
                bufferTable.totalReservedBytes,
                bufferTable.maximumSectorCount
        );
    }

    private static AfsBufferTable readAfsBufferTable(
            Path afsPath
    ) throws IOException {

        /*
         * RandomAccessFile permite leer únicamente el encabezado
         * sin cargar el AFS de aproximadamente 1 GB en memoria.
         */
        try (RandomAccessFile afs
                = new RandomAccessFile(
                        afsPath.toFile(),
                        "r"
                )) {

            validateAfsMagic(afs);

            long unsignedFileCount
                    = readUnsignedIntLE(afs);

            if (unsignedFileCount <= 0
                    || unsignedFileCount > Integer.MAX_VALUE) {

                throw new IOException(
                        "Invalid AFS file count: "
                        + unsignedFileCount
                );
            }

            int fileCount
                    = (int) unsignedFileCount;

            long tableEnd
                    = AFS_HEADER_SIZE
                    + ((long) fileCount * AFS_ENTRY_SIZE);

            if (tableEnd > afs.length()) {
                throw new IOException(
                        "The AFS header is incomplete. "
                        + "Expected an entry table ending at "
                        + tableEnd
                        + ", but the file has only "
                        + afs.length()
                        + " bytes."
                );
            }

            long[] offsets
                    = new long[fileCount];

            long[] fileSizes
                    = new long[fileCount];

            for (int index = 0;
                    index < fileCount;
                    index++) {

                offsets[index]
                        = readUnsignedIntLE(afs);

                fileSizes[index]
                        = readUnsignedIntLE(afs);
            }

            int[] sectorCounts
                    = new int[fileCount];

            long totalReservedBytes = 0L;
            int maximumSectorCount = 0;

            for (int index = 0;
                    index < fileCount;
                    index++) {

                long reservedBytes;

                if (index < fileCount - 1) {
                    long currentOffset
                            = offsets[index];

                    long nextOffset
                            = offsets[index + 1];

                    if (nextOffset < currentOffset) {
                        throw new IOException(
                                "AFS offsets are not increasing at entry "
                                + index
                                + ": current="
                                + currentOffset
                                + ", next="
                                + nextOffset
                        );
                    }

                    reservedBytes
                            = nextOffset - currentOffset;

                    if (reservedBytes < fileSizes[index]) {
                        throw new IOException(
                                "The reserved AFS space is smaller than "
                                + "the real file size at entry "
                                + index
                                + ". Reserved="
                                + reservedBytes
                                + ", file size="
                                + fileSizes[index]
                        );
                    }

                    if (reservedBytes % SECTOR_SIZE != 0) {
                        throw new IOException(
                                "The reserved space for AFS entry "
                                + index
                                + " is not aligned to "
                                + SECTOR_SIZE
                                + " bytes: "
                                + reservedBytes
                        );
                    }

                } else {
                    /*
                     * El último archivo no tiene un puntero siguiente.
                     * Su buffer se obtiene redondeando su tamaño real
                     * al siguiente sector de 2048 bytes.
                     */
                    reservedBytes
                            = alignUp(
                                    fileSizes[index],
                                    SECTOR_SIZE
                            );
                }

                long sectors
                        = reservedBytes / SECTOR_SIZE;

                if (sectors <= 0
                        || sectors > 0xFFFFL) {

                    throw new IOException(
                            "The buffer for AFS entry "
                            + index
                            + " cannot be stored as an unsigned short. "
                            + "Sector count: "
                            + sectors
                    );
                }

                sectorCounts[index]
                        = (int) sectors;

                totalReservedBytes
                        += reservedBytes;

                maximumSectorCount
                        = Math.max(
                                maximumSectorCount,
                                (int) sectors
                        );
            }

            return new AfsBufferTable(
                    fileCount,
                    sectorCounts,
                    totalReservedBytes,
                    maximumSectorCount
            );
        }
    }

    private static void validateAfsMagic(
            RandomAccessFile afs
    ) throws IOException {

        byte[] magic
                = new byte[AFS_MAGIC.length];

        afs.readFully(magic);

        for (int index = 0;
                index < AFS_MAGIC.length;
                index++) {

            if (magic[index] != AFS_MAGIC[index]) {
                throw new IOException(
                        "The selected file is not a valid AFS container. "
                        + "Expected AFS\\0 magic."
                );
            }
        }
    }

    private static long alignUp(
            long value,
            int alignment
    ) {
        if (value <= 0) {
            return alignment;
        }

        long remainder
                = value % alignment;

        if (remainder == 0) {
            return value;
        }

        return value
                + alignment
                - remainder;
    }

    private static long readUnsignedIntLE(
            RandomAccessFile file
    ) throws IOException {

        int b0 = file.read();
        int b1 = file.read();
        int b2 = file.read();
        int b3 = file.read();

        if ((b0 | b1 | b2 | b3) < 0) {
            throw new EOFException(
                    "Unexpected end of file while reading uint32."
            );
        }

        return ((long) b0)
                | ((long) b1 << 8)
                | ((long) b2 << 16)
                | ((long) b3 << 24);
    }

    private static int readUnsignedShortLE(
            RandomAccessFile file
    ) throws IOException {

        int low = file.read();
        int high = file.read();

        if ((low | high) < 0) {
            throw new EOFException(
                    "Unexpected end of ELF buffer table."
            );
        }

        return low
                | (high << 8);
    }

    private static void writeUnsignedShortLE(
            RandomAccessFile file,
            int value
    ) throws IOException {

        if (value < 0
                || value > 0xFFFF) {

            throw new IllegalArgumentException(
                    "Unsigned short value out of range: "
                    + value
            );
        }

        file.write(value & 0xFF);
        file.write((value >>> 8) & 0xFF);
    }

   

    private static void validateRegularFile(
            Path path,
            String description
    ) throws IOException {

        Objects.requireNonNull(
                path,
                description + " path"
        );

        if (!Files.isRegularFile(path)) {
            throw new IOException(
                    description
                    + " file not found: "
                    + path
            );
        }

        if (!Files.isReadable(path)) {
            throw new IOException(
                    description
                    + " file is not readable: "
                    + path
            );
        }
    }

    private static final class AfsBufferTable {

        private final int fileCount;
        private final int[] sectorCounts;
        private final long totalReservedBytes;
        private final int maximumSectorCount;

        private AfsBufferTable(
                int fileCount,
                int[] sectorCounts,
                long totalReservedBytes,
                int maximumSectorCount
        ) {
            this.fileCount = fileCount;
            this.sectorCounts = sectorCounts;
            this.totalReservedBytes = totalReservedBytes;
            this.maximumSectorCount = maximumSectorCount;
        }
    }

   public static final class PatchResult {

    private final Path outputPath;
    private final int fileCount;
    private final int changedEntries;
    private final int unchangedEntries;
    private final long totalReservedBytes;
    private final int maximumSectorCount;

    private PatchResult(
            Path outputPath,
            int fileCount,
            int changedEntries,
            int unchangedEntries,
            long totalReservedBytes,
            int maximumSectorCount
    ) {
        this.outputPath = outputPath;
        this.fileCount = fileCount;
        this.changedEntries = changedEntries;
        this.unchangedEntries = unchangedEntries;
        this.totalReservedBytes = totalReservedBytes;
        this.maximumSectorCount = maximumSectorCount;
    }

    public Path getOutputPath() {
        return outputPath;
    }

    public int getFileCount() {
        return fileCount;
    }

    public int getChangedEntries() {
        return changedEntries;
    }

    public int getUnchangedEntries() {
        return unchangedEntries;
    }

    public long getTotalReservedBytes() {
        return totalReservedBytes;
    }

    public int getMaximumSectorCount() {
        return maximumSectorCount;
    }
}
}
