package Utils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class FjfExtractor {

    private static final int MAGIC_OFFSET = 0x00;
    private static final int FILE_COUNT_OFFSET = 0x04;
    private static final int FLAGS_OFFSET = 0x07;
    private static final int OFFSETS_TABLE_OFFSET = 0x08;

    private static final int FILE_TYPE_FLAG = 0x40;

    private FjfExtractor() {
        // Clase de utilidad.
    }

    /**
     * Extrae los subarchivos de un contenedor FJF.
     *
     * Si se recibe:
     *
     * C:\juego\msg_story.bin
     *
     * se crea:
     *
     * C:\juego\msg_story\
     *
     * @param containerPath ruta del archivo .bin/FJF.
     * @return información de los archivos extraídos.
     * @throws IOException si no se puede leer o escribir algún archivo.
     */
    public static ExtractionResult extract(Path containerPath)
            throws IOException {

        if (containerPath == null) {
            throw new IllegalArgumentException(
                    "La ruta del contenedor no puede ser null."
            );
        }

        if (!Files.isRegularFile(containerPath)) {
            throw new IllegalArgumentException(
                    "El archivo no existe o no es un archivo regular: "
                    + containerPath
            );
        }

        byte[] containerData
                = Files.readAllBytes(containerPath);

        return extract(
                containerData,
                containerPath,
                false,
                getOriginalExtension(containerPath)
        );
    }

    /**
     * Extrae un FJF recibido como byte[] y utiliza containerPath para
     * determinar el nombre y ubicación de la carpeta de salida.
     */
    public static ExtractionResult extract(
            byte[] containerData,
            Path containerPath,
            boolean decompressionRequired,
            String originalExtension
    ) throws IOException {

        validateContainer(containerData);

        int fileCount
                = readUnsignedShortLittleEndian(
                        containerData,
                        FILE_COUNT_OFFSET
                );
        int flags = containerData[FLAGS_OFFSET] & 0xFF;

        boolean hasFileTypes
                = (flags & FILE_TYPE_FLAG) != 0;

        List<Integer> fileOffsets = readFileOffsets(
                containerData,
                fileCount
        );

        TerminalOffsetResult terminalResult
                = detectTerminalOffset(
                        containerData,
                        fileCount,
                        fileOffsets
                );

        int terminalOffset = terminalResult.terminalOffset;
        boolean hasTerminalOffset
                = terminalResult.hasTerminalOffset;

        int[] fileTypes = null;

        if (hasFileTypes) {
            fileTypes = readFileTypes(
                    containerData,
                    fileCount,
                    hasTerminalOffset
            );
        }

        Path outputDirectory
                = createOutputDirectoryPath(containerPath);

        Files.createDirectories(outputDirectory);

        List<ExtractedFile> extractedFiles
                = new ArrayList<ExtractedFile>();

        for (int fileIndex = 0;
                fileIndex < fileCount;
                fileIndex++) {

            int startOffset = fileOffsets.get(fileIndex);

            int endOffset;

            if (fileIndex + 1 < fileCount) {
                endOffset = fileOffsets.get(fileIndex + 1);
            } else {
                endOffset = terminalOffset;
            }

            validateFileRange(
                    fileIndex,
                    startOffset,
                    endOffset,
                    containerData.length
            );

            byte[] fileData = Arrays.copyOfRange(
                    containerData,
                    startOffset,
                    endOffset
            );

            FileType detectedType
                    = FileTypeDetector.detect(fileData);

            String extension
                    = detectedType.getExtension();

            Integer fileType = hasFileTypes
                    ? fileTypes[fileIndex]
                    : null;

            String extractedFileName
                    = buildFileName(
                            fileIndex,
                            fileType,
                            extension
                    );

            Path outputFile
                    = outputDirectory.resolve(extractedFileName);

            Files.write(
                    outputFile,
                    fileData,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.WRITE
            );

            ExtractedFile extractedFile
                    = new ExtractedFile(
                            fileIndex,
                            fileType,
                            startOffset,
                            endOffset,
                            outputFile
                    );

            extractedFiles.add(extractedFile);
        }

        HepMetadata metadata
                = new HepMetadata(
                        fileCount,
                        decompressionRequired,
                        originalExtension
                );

        Path metadataPath
                = metadata.write(outputDirectory);

        return new ExtractionResult(
                containerPath,
                outputDirectory,
                metadataPath,
                fileCount,
                flags,
                hasFileTypes,
                hasTerminalOffset,
                extractedFiles
        );
    }

    public static ExtractionResult extract(
            byte[] containerData,
            Path containerPath
    ) throws IOException {

        return extract(
                containerData,
                containerPath,
                false,
                getOriginalExtension(containerPath)
        );
    }

    /**
     * Lee los offsets iniciales de cada subarchivo.
     *
     * La tabla comienza en 0x08.
     */
    private static List<Integer> readFileOffsets(
            byte[] containerData,
            int fileCount
    ) {
        long tableEnd
                = OFFSETS_TABLE_OFFSET
                + (long) fileCount * 4L;

        if (tableEnd > containerData.length) {
            throw new IllegalArgumentException(
                    "La tabla de offsets se sale del archivo."
            );
        }

        List<Integer> offsets
                = new ArrayList<Integer>(fileCount);

        int previousOffset = -1;

        for (int i = 0; i < fileCount; i++) {
            int offsetPosition
                    = OFFSETS_TABLE_OFFSET + i * 4;

            int offset
                    = readIntLittleEndian(
                            containerData,
                            offsetPosition
                    );

            if (offset < 0
                    || offset > containerData.length) {

                throw new IllegalArgumentException(
                        "Offset inválido para el archivo "
                        + i
                        + ": 0x"
                        + toHex(offset)
                );
            }

            /*
         * Se permiten offsets iguales porque representan
         * subarchivos vacíos de 0 bytes.
         *
         * Solo es inválido que un offset sea menor
         * que el anterior.
             */
            if (previousOffset >= 0
                    && offset < previousOffset) {

                throw new IllegalArgumentException(
                        "Los offsets no están ordenados. "
                        + "Archivo "
                        + i
                        + ": 0x"
                        + toHex(offset)
                );
            }

            offsets.add(offset);
            previousOffset = offset;
        }

        return offsets;
    }

    /**
     * Algunos FJF tienen un offset adicional después de los offsets de los
     * archivos. Este indica el final del último subarchivo.
     *
     * Otros no lo tienen; en esos casos se utiliza el final completo del
     * contenedor.
     */
    private static TerminalOffsetResult detectTerminalOffset(
            byte[] containerData,
            int fileCount,
            List<Integer> fileOffsets
    ) {
        int lastFileOffset
                = fileOffsets.get(fileOffsets.size() - 1);

        int possibleTerminalPosition
                = OFFSETS_TABLE_OFFSET + fileCount * 4;

        if (possibleTerminalPosition + 4
                <= containerData.length) {

            int possibleTerminalOffset
                    = readIntLittleEndian(
                            containerData,
                            possibleTerminalPosition
                    );

            boolean isValidTerminalOffset
                    = possibleTerminalOffset > lastFileOffset
                    && possibleTerminalOffset
                    <= containerData.length;

            if (isValidTerminalOffset) {
                return new TerminalOffsetResult(
                        possibleTerminalOffset,
                        true
                );
            }
        }

        return new TerminalOffsetResult(
                containerData.length,
                false
        );
    }

    /**
     * Lee los indicadores de tipo.
     *
     * Según los ejemplos, cada tipo ocupa dos bytes:
     *
     * 00 00 01 00 02 00
     *
     * Es decir, un valor unsigned short little-endian.
     */
    private static int[] readFileTypes(
            byte[] containerData,
            int fileCount,
            boolean hasTerminalOffset
    ) {
        int offsetEntryCount
                = fileCount + (hasTerminalOffset ? 1 : 0);

        int typeTableOffset
                = OFFSETS_TABLE_OFFSET + offsetEntryCount * 4;

        int requiredSize
                = typeTableOffset + fileCount * 2;

        if (requiredSize > containerData.length) {
            throw new IllegalArgumentException(
                    "El contenedor indica que tiene tipos de archivo, "
                    + "pero la tabla está incompleta."
            );
        }

        int[] fileTypes = new int[fileCount];

        for (int i = 0; i < fileCount; i++) {
            int typePosition
                    = typeTableOffset + i * 2;

            fileTypes[i]
                    = readUnsignedShortLittleEndian(
                            containerData,
                            typePosition
                    );
        }

        return fileTypes;
    }

    private static void validateContainer(byte[] data) {
        if (data == null) {
            throw new IllegalArgumentException(
                    "Los datos del contenedor no pueden ser null."
            );
        }

        if (data.length < 0x10) {
            throw new IllegalArgumentException(
                    "El archivo es demasiado pequeño para ser un FJF."
            );
        }

        boolean validMagic
                = data[MAGIC_OFFSET] == 'F'
                && data[MAGIC_OFFSET + 1] == 'J'
                && data[MAGIC_OFFSET + 2] == 'F'
                && data[MAGIC_OFFSET + 3] == 0;

        if (!validMagic) {
            throw new IllegalArgumentException(
                    "El archivo no tiene una cabecera FJF válida."
            );
        }

        int fileCount
                = readUnsignedShortLittleEndian(
                        data,
                        FILE_COUNT_OFFSET
                );

        if (fileCount == 0) {
            throw new IllegalArgumentException(
                    "El contenedor FJF indica cero archivos."
            );
        }
    }

    private static void validateFileRange(
            int fileIndex,
            int startOffset,
            int endOffset,
            int containerSize
    ) {
        if (startOffset < 0
                || endOffset < 0
                || startOffset > containerSize
                || endOffset > containerSize
                || endOffset < startOffset) {

            throw new IllegalArgumentException(
                    "Rango inválido para el archivo "
                    + fileIndex
                    + ": 0x"
                    + toHex(startOffset)
                    + " - 0x"
                    + toHex(endOffset)
            );
        }
    }

    private static String buildFileName(
            int fileIndex,
            Integer fileType,
            String extension
    ) {
        String indexText
                = String.format("%02d", fileIndex);

        if (fileType == null) {
            return indexText
                    + "_file."
                    + extension;
        }

        String typeText = fileType <= 0xFF
                ? String.format("%02X", fileType)
                : String.format("%04X", fileType);

        return indexText
                + "_file_"
                + typeText
                + "."
                + extension;
    }

    private static Path createOutputDirectoryPath(
            Path containerPath
    ) {
        Path absolutePath
                = containerPath.toAbsolutePath().normalize();

        String fileName
                = absolutePath.getFileName().toString();

        int lastDot = fileName.lastIndexOf('.');

        String directoryName
                = lastDot > 0
                        ? fileName.substring(0, lastDot)
                        : fileName;

        Path parent = absolutePath.getParent();

        if (parent == null) {
            return Path.of(directoryName);
        }

        return parent.resolve(directoryName);
    }

    private static int readIntLittleEndian(
            byte[] data,
            int offset
    ) {
        return (data[offset] & 0xFF)
                | ((data[offset + 1] & 0xFF) << 8)
                | ((data[offset + 2] & 0xFF) << 16)
                | ((data[offset + 3] & 0xFF) << 24);
    }

    private static int readUnsignedShortLittleEndian(
            byte[] data,
            int offset
    ) {
        return (data[offset] & 0xFF)
                | ((data[offset + 1] & 0xFF) << 8);
    }

    private static String toHex(int value) {
        return String.format("%08X", value);
    }

    private static final class TerminalOffsetResult {

        private final int terminalOffset;
        private final boolean hasTerminalOffset;

        private TerminalOffsetResult(
                int terminalOffset,
                boolean hasTerminalOffset
        ) {
            this.terminalOffset = terminalOffset;
            this.hasTerminalOffset = hasTerminalOffset;
        }
    }

    public static final class ExtractedFile {

        private final int index;
        private final Integer fileType;
        private final int startOffset;
        private final int endOffset;
        private final Path path;

        private ExtractedFile(
                int index,
                Integer fileType,
                int startOffset,
                int endOffset,
                Path path
        ) {
            this.index = index;
            this.fileType = fileType;
            this.startOffset = startOffset;
            this.endOffset = endOffset;
            this.path = path;
        }

        public int getIndex() {
            return index;
        }

        public Integer getFileType() {
            return fileType;
        }

        public int getStartOffset() {
            return startOffset;
        }

        public int getEndOffset() {
            return endOffset;
        }

        public int getSize() {
            return endOffset - startOffset;
        }

        public Path getPath() {
            return path;
        }
    }

    public static final class ExtractionResult {

        private final Path sourceFile;
        private final Path outputDirectory;
        private final int fileCount;
        private final int flags;
        private final boolean hasFileTypes;
        private final boolean hasTerminalOffset;
        private final List<ExtractedFile> extractedFiles;
        private final Path metadataPath;

        private ExtractionResult(
                Path sourceFile,
                Path outputDirectory,
                Path metadataPath,
                int fileCount,
                int flags,
                boolean hasFileTypes,
                boolean hasTerminalOffset,
                List<ExtractedFile> extractedFiles
        ) {
            this.sourceFile = sourceFile;
            this.outputDirectory = outputDirectory;
            this.fileCount = fileCount;
            this.flags = flags;
            this.hasFileTypes = hasFileTypes;
            this.hasTerminalOffset = hasTerminalOffset;
            this.metadataPath = metadataPath;
            this.extractedFiles
                    = new ArrayList<ExtractedFile>(
                            extractedFiles
                    );
        }

        public Path getMetadataPath() {
            return metadataPath;
        }

        public Path getSourceFile() {
            return sourceFile;
        }

        public Path getOutputDirectory() {
            return outputDirectory;
        }

        public int getFileCount() {
            return fileCount;
        }

        public int getFlags() {
            return flags;
        }

        public boolean hasFileTypes() {
            return hasFileTypes;
        }

        public boolean hasTerminalOffset() {
            return hasTerminalOffset;
        }

        public List<ExtractedFile> getExtractedFiles() {
            return new ArrayList<ExtractedFile>(
                    extractedFiles
            );
        }
    }

    private static String getOriginalExtension(
            Path filePath
    ) {
        if (filePath == null
                || filePath.getFileName() == null) {
            return "";
        }

        String fileName
                = filePath.getFileName().toString();

        int lastDot
                = fileName.lastIndexOf('.');

        /*
     * No tiene extensión o el punto es el primer carácter.
         */
        if (lastDot <= 0
                || lastDot == fileName.length() - 1) {
            return "";
        }

        return fileName.substring(lastDot);
    }
}
