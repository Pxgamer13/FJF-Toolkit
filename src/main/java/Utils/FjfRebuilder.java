package Utils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class FjfRebuilder {

    private static final int FILE_TYPE_FLAG = 0x40;
    private static final int HEADER_ALIGNMENT = 16;

    /*
     * Ejemplos reconocidos:
     *
     * 00_file.bin
     * 01_file.txt
     * 02_file_00.fjf
     * 03_cualquier_nombre_0A.tim2
     *
     * Grupo 1: índice inicial.
     * Grupo 2: supuesto tipo interno antes de la extensión.
     */
    private static final Pattern EXTRACTED_FILE_PATTERN
            = Pattern.compile(
                    "^(\\d+)_.*?(?:_([0-9A-Fa-f]+))?\\.([^.]+)$"
            );

    private static final Pattern WITH_TYPE_PATTERN
            = Pattern.compile(
                    "^(\\d+)_.*_([0-9A-Fa-f]{2,4})\\.[^.]+$"
            );

    private static final Pattern WITHOUT_TYPE_PATTERN
            = Pattern.compile(
                    "^(\\d+)_.*\\.[^.]+$"
            );

    private FjfRebuilder() {
        // Clase de utilidad.
    }

    public static RebuildResult rebuild(
            Path metadataPath
    ) throws IOException {

        return rebuild(
                metadataPath,
                false
        );
    }

    /**
     * Reconstruye recursivamente todos los contenedores internos y finalmente
     * reconstruye el type.hep seleccionado.
     *
     * El orden es de la carpeta más profunda hacia la raíz.
     */
    public static RebuildResult rebuild(
            Path metadataPath,
            boolean applySpanishTextPatch
    ) throws IOException {

        validateMetadataPath(metadataPath);

        Path normalizedMetadataPath
                = metadataPath
                        .toAbsolutePath()
                        .normalize();

        Path rootDirectory
                = normalizedMetadataPath.getParent();

        if (rootDirectory == null) {
            throw new IllegalArgumentException(
                    "No se pudo determinar la carpeta raíz del type.hep."
            );
        }

        int patchedTextFiles = 0;
        int textReplacements = 0;

        /*
     * El parche se ejecuta antes de iniciar cualquier
     * reconstrucción interna.
     *
     * No se crean respaldos .bak porque podrían ser
     * detectados como archivos pertenecientes al FJF.
         */
        if (applySpanishTextPatch) {
            SpanishTextPatcher.DirectoryPatchResult patchResult
                    = SpanishTextPatcher.patchDirectory(
                            rootDirectory,
                            true,
                            false
                    );

            patchedTextFiles
                    = patchResult.getPatchedFiles();

            textReplacements
                    = patchResult.getTotalReplacements();

            System.out.println(
                    "Parche de texto completado. "
                    + "Archivos modificados: "
                    + patchedTextFiles
                    + ", reemplazos: "
                    + textReplacements
            );
        }

        List<Path> metadataFiles
                = findMetadataFiles(rootDirectory);

        metadataFiles.sort(
                Comparator
                        .comparingInt(
                                FjfRebuilder::getPathDepth
                        )
                        .reversed()
                        .thenComparing(Path::toString)
        );

        RebuildResult rootResult = null;

        for (Path currentMetadataPath : metadataFiles) {

            System.out.println(
                    "Reconstruyendo: "
                    + currentMetadataPath
            );

            RebuildResult currentResult
                    = rebuildSingle(
                            currentMetadataPath
                    );

            if (currentMetadataPath.equals(
                    normalizedMetadataPath
            )) {
                rootResult = currentResult;
            }
        }

        if (rootResult == null) {
            throw new IllegalStateException(
                    "No fue posible reconstruir el type.hep seleccionado."
            );
        }

        /*
     * El resultado de rebuildSingle no conoce las estadísticas
     * globales del parche. Creamos el resultado final con esos datos.
         */
        return rootResult.withTextPatchResult(
                applySpanishTextPatch,
                patchedTextFiles,
                textReplacements
        );
    }

    private static int getPathDepth(
            Path path
    ) {
        if (path == null) {
            return 0;
        }

        return path
                .toAbsolutePath()
                .normalize()
                .getNameCount();
    }

    private static List<Path> findMetadataFiles(
            Path rootDirectory
    ) throws IOException {

        List<Path> metadataFiles
                = new ArrayList<Path>();

        try (java.util.stream.Stream<Path> paths
                = Files.walk(rootDirectory)) {

            paths
                    .filter(Files::isRegularFile)
                    .filter(FjfRebuilder::isMetadataFile)
                    .map(path
                            -> path.toAbsolutePath().normalize()
                    )
                    .forEach(metadataFiles::add);
        }

        return metadataFiles;
    }

    private static boolean isMetadataFile(
            Path path
    ) {
        if (path == null
                || path.getFileName() == null) {
            return false;
        }

        return path
                .getFileName()
                .toString()
                .equalsIgnoreCase(
                        HepMetadata.FILE_NAME
                );
    }

    /**
     * Reconstruye un solo FJF a partir de un type.hep.
     *
     * No aplica todavía reconstrucción recursiva.
     */
    private static RebuildResult rebuildSingle(
            Path metadataPath
    ) throws IOException {

        validateMetadataPath(metadataPath);

        HepMetadata metadata
                = HepMetadata.read(metadataPath);

        Path inputDirectory
                = metadataPath
                        .toAbsolutePath()
                        .normalize()
                        .getParent();

        if (inputDirectory == null) {
            throw new IllegalArgumentException(
                    "No se pudo determinar la carpeta del type.hep."
            );
        }

        List<InputFile> inputFiles
                = collectInputFiles(inputDirectory);

        validateInputFiles(
                inputFiles,
                metadata.getFileCount()
        );

        boolean hasFileTypes
                = determineHasFileTypes(inputFiles);

        validateFileTypeConsistency(
                inputFiles,
                hasFileTypes
        );

        byte[] fjfData
                = buildFjf(
                        inputFiles,
                        hasFileTypes
                );

        boolean compressionRequired
                = metadata.isDecompressionRequired();

        byte[] finalData;

        if (compressionRequired) {
            finalData
                    = CmpsCodec.compress(fjfData);

            /*
             * Si en tu proyecto el compresor está en otra clase,
             * cambia la línea anterior por:
             *
             * CmpsCompressor.compress(fjfData);
             */
        } else {
            finalData = fjfData;
        }

        Path outputPath
                = createOutputPath(
                        inputDirectory,
                        metadata.getOriginalExtension()
                );

        Files.write(
                outputPath,
                finalData,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE
        );

        return new RebuildResult(
                metadataPath,
                inputDirectory,
                outputPath,
                inputFiles.size(),
                hasFileTypes,
                compressionRequired,
                fjfData.length,
                finalData.length
        );
    }

    /**
     * Recoge únicamente archivos regulares cuyo nombre comience por un número
     * seguido de "_".
     */
    private static List<InputFile> collectInputFiles(
            Path inputDirectory
    ) throws IOException {

        List<InputFile> inputFiles
                = new ArrayList<InputFile>();

        try (java.util.stream.Stream<Path> paths
                = Files.list(inputDirectory)) {

            paths
                    .filter(Files::isRegularFile)
                    .forEach(path -> {
                        InputFile inputFile
                                = parseInputFile(path);

                        if (inputFile != null) {
                            inputFiles.add(inputFile);
                        }
                    });
        }

        inputFiles.sort(
                Comparator.comparingInt(
                        InputFile::getIndex
                )
        );

        return inputFiles;
    }

    private static InputFile parseInputFile(
            Path path
    ) {
        String fileName
                = path.getFileName().toString();

        Matcher withTypeMatcher
                = WITH_TYPE_PATTERN.matcher(fileName);

        if (withTypeMatcher.matches()) {
            int index
                    = Integer.parseInt(
                            withTypeMatcher.group(1)
                    );

            int fileType
                    = Integer.parseInt(
                            withTypeMatcher.group(2),
                            16
                    );

            return new InputFile(
                    index,
                    fileType,
                    path
            );
        }

        Matcher withoutTypeMatcher
                = WITHOUT_TYPE_PATTERN.matcher(fileName);

        if (withoutTypeMatcher.matches()) {
            int index
                    = Integer.parseInt(
                            withoutTypeMatcher.group(1)
                    );

            return new InputFile(
                    index,
                    null,
                    path
            );
        }

        return null;
    }

    private static void validateInputFiles(
            List<InputFile> inputFiles,
            int expectedFileCount
    ) {
        if (inputFiles.size() != expectedFileCount) {
            throw new IllegalArgumentException(
                    "La cantidad de archivos encontrados no coincide "
                    + "con type.hep. Esperados: "
                    + expectedFileCount
                    + ", encontrados: "
                    + inputFiles.size()
            );
        }

        /*
         * Los índices deben ser:
         *
         * 00, 01, 02, 03...
         */
        for (int expectedIndex = 0;
                expectedIndex < inputFiles.size();
                expectedIndex++) {

            InputFile inputFile
                    = inputFiles.get(expectedIndex);

            if (inputFile.getIndex() != expectedIndex) {
                throw new IllegalArgumentException(
                        "Falta el archivo con índice "
                        + String.format(
                                "%02d",
                                expectedIndex
                        )
                        + " o existe un índice duplicado."
                );
            }
        }
    }

    /**
     * Si cualquiera de los archivos tiene un sufijo de tipo, el FJF debe usar
     * la flag 0x40.
     */
    private static boolean determineHasFileTypes(
            List<InputFile> inputFiles
    ) {
        for (InputFile inputFile : inputFiles) {
            if (inputFile.getFileType() != null) {
                return true;
            }
        }

        return false;
    }

    /**
     * Si se utiliza la tabla de tipos, todos los archivos deben tener su tipo
     * indicado en el nombre.
     */
    private static void validateFileTypeConsistency(
            List<InputFile> inputFiles,
            boolean hasFileTypes
    ) {
        if (!hasFileTypes) {
            return;
        }

        for (InputFile inputFile : inputFiles) {
            if (inputFile.getFileType() == null) {
                throw new IllegalArgumentException(
                        "Se detectó un FJF con tipos, pero el archivo "
                        + inputFile.getPath().getFileName()
                        + " no incluye un sufijo _tipo."
                );
            }

            if (inputFile.getFileType() < 0
                    || inputFile.getFileType() > 0xFFFF) {

                throw new IllegalArgumentException(
                        "Tipo fuera del rango unsigned short: "
                        + inputFile.getPath().getFileName()
                );
            }
        }
    }

    private static byte[] buildFjf(
            List<InputFile> inputFiles,
            boolean hasFileTypes
    ) throws IOException {

        int fileCount
                = inputFiles.size();

        if (fileCount <= 0) {
            throw new IllegalArgumentException(
                    "No existen archivos para reconstruir."
            );
        }

        if (fileCount > 0xFFFF) {
            throw new IllegalArgumentException(
                    "El formato FJF solo permite hasta 65535 archivos."
            );
        }

        List<byte[]> fileContents
                = new ArrayList<byte[]>(fileCount);

        for (InputFile inputFile : inputFiles) {
            byte[] data
                    = Files.readAllBytes(
                            inputFile.getPath()
                    );

            fileContents.add(data);
        }

        /*
         * FJF sin flag:
         *
         * 8 bytes base
         * N offsets
         *
         * FJF con flag:
         *
         * 8 bytes base
         * N offsets de inicio
         * 1 offset terminal
         * N tipos unsigned short
         */
        int rawHeaderSize;

        if (hasFileTypes) {
            rawHeaderSize
                    = 8
                    + (fileCount + 1) * 4
                    + fileCount * 2;
        } else {
            rawHeaderSize
                    = 8
                    + fileCount * 4;
        }

        int alignedHeaderSize
                = alignHeaderSize(rawHeaderSize);

        int[] fileOffsets
                = new int[fileCount];

        int currentOffset
                = alignedHeaderSize;

        for (int i = 0; i < fileCount; i++) {
            fileOffsets[i]
                    = currentOffset;

            currentOffset
                    += fileContents.get(i).length;
        }

        int terminalOffset
                = currentOffset;

        ByteArrayOutputStream output
                = new ByteArrayOutputStream(
                        terminalOffset
                );

        /*
         * Magic:
         *
         * 46 4A 46 00
         */
        output.write('F');
        output.write('J');
        output.write('F');
        output.write(0x00);

        /*
 * Bytes 4 y 5:
 * cantidad de archivos como unsigned short little-endian.
         */
        writeUnsignedShortLittleEndian(
                output,
                fileCount
        );

        /*
 * Byte 6: reservado.
         */
        output.write(0x00);

        /*
 * Byte 7: flags.
         */
        output.write(
                hasFileTypes
                        ? FILE_TYPE_FLAG
                        : 0x00
        );

        /*
         * Índices de inicio.
         */
        for (int fileOffset : fileOffsets) {
            writeIntLittleEndian(
                    output,
                    fileOffset
            );
        }

        /*
         * Los FJF con flag 0x40 incluyen un índice adicional
         * que marca el final absoluto del último subarchivo.
         *
         * Los FJF sin flag no lo incluyen.
         */
        if (hasFileTypes) {
            writeIntLittleEndian(
                    output,
                    terminalOffset
            );
        }

        /*
         * Tabla de tipos.
         */
        if (hasFileTypes) {
            for (InputFile inputFile : inputFiles) {
                writeUnsignedShortLittleEndian(
                        output,
                        inputFile.getFileType()
                );
            }
        }

        /*
         * Padding del encabezado hasta la posición calculada.
         */
        while (output.size() < alignedHeaderSize) {
            output.write(0x00);
        }

        /*
         * Contenido de los subarchivos.
         *
         * Los archivos extraídos conservan su padding interno,
         * por lo cual se concatenan sin modificar sus bytes.
         */
        for (byte[] fileContent : fileContents) {
            output.write(fileContent);
        }

        return output.toByteArray();
    }

    /**
     * Alinea el header a 16 bytes.
     *
     * Según lo observado:
     *
     * - si no está alineado, avanza al siguiente múltiplo de 16; - si ya está
     * alineado, agrega otros 16 bytes de padding.
     */
    private static int alignHeaderSize(
            int rawHeaderSize
    ) {
        int remainder
                = rawHeaderSize % HEADER_ALIGNMENT;

        if (remainder == 0) {
            return rawHeaderSize
                    + HEADER_ALIGNMENT;
        }

        return rawHeaderSize
                + (HEADER_ALIGNMENT - remainder);
    }

    private static Path createOutputPath(
            Path inputDirectory,
            String originalExtension
    ) {
        Path absoluteDirectory
                = inputDirectory
                        .toAbsolutePath()
                        .normalize();

        Path directoryNamePath
                = absoluteDirectory.getFileName();

        if (directoryNamePath == null) {
            throw new IllegalArgumentException(
                    "No se pudo determinar el nombre de la carpeta."
            );
        }

        String directoryName
                = directoryNamePath.toString();

        String normalizedExtension
                = normalizeExtension(
                        originalExtension
                );

        String outputFileName
                = directoryName
                + normalizedExtension;

        Path parent
                = absoluteDirectory.getParent();

        if (parent == null) {
            return Path.of(outputFileName);
        }

        return parent.resolve(outputFileName);
    }

    private static String normalizeExtension(
            String extension
    ) {
        if (extension == null
                || extension.isBlank()) {
            return ".bin";
        }

        String normalized
                = extension.trim();

        if (!normalized.startsWith(".")) {
            normalized
                    = "." + normalized;
        }

        return normalized;
    }

    private static void validateMetadataPath(
            Path metadataPath
    ) {
        if (metadataPath == null) {
            throw new IllegalArgumentException(
                    "La ruta del type.hep no puede ser null."
            );
        }

        if (!Files.isRegularFile(metadataPath)) {
            throw new IllegalArgumentException(
                    "No existe el archivo: "
                    + metadataPath
            );
        }

        String fileName
                = metadataPath
                        .getFileName()
                        .toString();

        if (!fileName.equalsIgnoreCase(
                HepMetadata.FILE_NAME
        )) {
            throw new IllegalArgumentException(
                    "El archivo proporcionado debe llamarse "
                    + HepMetadata.FILE_NAME
            );
        }
    }

    private static void writeIntLittleEndian(
            ByteArrayOutputStream output,
            int value
    ) {
        output.write(value & 0xFF);
        output.write((value >>> 8) & 0xFF);
        output.write((value >>> 16) & 0xFF);
        output.write((value >>> 24) & 0xFF);
    }

    private static void writeUnsignedShortLittleEndian(
            ByteArrayOutputStream output,
            int value
    ) {
        output.write(value & 0xFF);
        output.write((value >>> 8) & 0xFF);
    }

    private static final class InputFile {

        private final int index;
        private final Integer fileType;
        private final Path path;

        private InputFile(
                int index,
                Integer fileType,
                Path path
        ) {
            this.index = index;
            this.fileType = fileType;
            this.path = path;
        }

        public int getIndex() {
            return index;
        }

        public Integer getFileType() {
            return fileType;
        }

        public Path getPath() {
            return path;
        }
    }

    public static final class RebuildResult {

        private final Path metadataPath;
        private final Path sourceDirectory;
        private final Path outputPath;
        private final int fileCount;
        private final boolean hasFileTypes;
        private final boolean compressionUsed;
        private final int uncompressedSize;
        private final int finalSize;
        private final boolean textPatchApplied;
        private final int patchedTextFiles;
        private final int textReplacements;

        private RebuildResult(
                Path metadataPath,
                Path sourceDirectory,
                Path outputPath,
                int fileCount,
                boolean hasFileTypes,
                boolean compressionUsed,
                int uncompressedSize,
                int finalSize
        ) {
            this(
                    metadataPath,
                    sourceDirectory,
                    outputPath,
                    fileCount,
                    hasFileTypes,
                    compressionUsed,
                    uncompressedSize,
                    finalSize,
                    false,
                    0,
                    0
            );
        }

        private RebuildResult(
                Path metadataPath,
                Path sourceDirectory,
                Path outputPath,
                int fileCount,
                boolean hasFileTypes,
                boolean compressionUsed,
                int uncompressedSize,
                int finalSize,
                boolean textPatchApplied,
                int patchedTextFiles,
                int textReplacements
        ) {
            this.metadataPath = metadataPath;
            this.sourceDirectory = sourceDirectory;
            this.outputPath = outputPath;
            this.fileCount = fileCount;
            this.hasFileTypes = hasFileTypes;
            this.compressionUsed = compressionUsed;
            this.uncompressedSize = uncompressedSize;
            this.finalSize = finalSize;
            this.textPatchApplied = textPatchApplied;
            this.patchedTextFiles = patchedTextFiles;
            this.textReplacements = textReplacements;
        }

        private RebuildResult withTextPatchResult(
                boolean textPatchApplied,
                int patchedTextFiles,
                int textReplacements
        ) {
            return new RebuildResult(
                    metadataPath,
                    sourceDirectory,
                    outputPath,
                    fileCount,
                    hasFileTypes,
                    compressionUsed,
                    uncompressedSize,
                    finalSize,
                    textPatchApplied,
                    patchedTextFiles,
                    textReplacements
            );
        }

        public boolean isTextPatchApplied() {
            return textPatchApplied;
        }

        public int getPatchedTextFiles() {
            return patchedTextFiles;
        }

        public int getTextReplacements() {
            return textReplacements;
        }

        public Path getMetadataPath() {
            return metadataPath;
        }

        public Path getSourceDirectory() {
            return sourceDirectory;
        }

        public Path getOutputPath() {
            return outputPath;
        }

        public int getFileCount() {
            return fileCount;
        }

        public boolean hasFileTypes() {
            return hasFileTypes;
        }

        public boolean isCompressionUsed() {
            return compressionUsed;
        }

        public int getUncompressedSize() {
            return uncompressedSize;
        }

        public int getFinalSize() {
            return finalSize;
        }
    }
}
