package Utils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public final class FileProcessor {

    private static final int MAX_RECURSION_DEPTH = 32;

    private FileProcessor() {
        // Clase de utilidad.
    }

    /**
     * Procesa automáticamente un archivo.
     *
     * Casos:
     *
     * 1. FJF directo: extrae los subarchivos y genera type.hep con False.
     *
     * 2. CMPS que contiene FJF: descomprime, extrae el FJF y genera type.hep
     * con True.
     *
     * 3. CMPS que no contiene FJF: guarda únicamente el archivo descomprimido
     * con la extensión detectada.
     *
     * @param inputPath archivo recibido.
     * @return resultado del procesamiento.
     * @throws IOException si ocurre un error de lectura o escritura.
     */
    public static ProcessingResult process(Path inputPath)
            throws IOException {

        return processInternal(
                inputPath,
                0
        );
    }

    private static ProcessingResult processInternal(
            Path inputPath,
            int recursionDepth
    ) throws IOException {

        validateInputPath(inputPath);

        if (recursionDepth > MAX_RECURSION_DEPTH) {
            throw new IllegalStateException(
                    "Se superó la profundidad máxima de procesamiento: "
                    + inputPath
            );
        }

        if (isHepMetadataFile(inputPath)) {
            return ProcessingResult.unsupported(
                    inputPath,
                    FileType.BIN
            );
        }

        byte[] originalData
                = Files.readAllBytes(inputPath);

        FileType originalType
                = FileTypeDetector.detect(originalData);

        System.out.println(
                "[Nivel "
                + recursionDepth
                + "] "
                + inputPath.getFileName()
                + " -> "
                + originalType
        );

        switch (originalType) {
            case FJF:
                return processDirectFjf(
                        inputPath,
                        originalData,
                        recursionDepth
                );

            case CMPS:
                return processCmps(
                        inputPath,
                        originalData,
                        recursionDepth
                );

            default:
                return ProcessingResult.unsupported(
                        inputPath,
                        originalType
                );
        }
    }

    /**
     * Procesa un FJF que ya estaba descomprimido.
     */
    private static ProcessingResult processDirectFjf(
            Path inputPath,
            byte[] fjfData,
            int recursionDepth
    ) throws IOException {

        String originalExtension
                = getOriginalExtension(inputPath);

        FjfExtractor.ExtractionResult extractionResult
                = FjfExtractor.extract(
                        fjfData,
                        inputPath,
                        false,
                        originalExtension
                );

        /*
     * Después de extraer el FJF, revisamos todos los
     * archivos encontrados.
         */
        processExtractedChildren(
                extractionResult,
                recursionDepth + 1
        );

        return ProcessingResult.extractedFjf(
                inputPath,
                false,
                extractionResult
        );
    }

    /**
     * Procesa un archivo CMPS.
     */
    private static ProcessingResult processCmps(
            Path inputPath,
            byte[] compressedData,
            int recursionDepth
    ) throws IOException {

        byte[] decompressedData
                = CmpsDecompressor.decompress(compressedData);

        FileType decompressedType
                = FileTypeDetector.detect(decompressedData);

        /*
     * Caso 1:
     *
     * CMPS -> FJF
     *
     * Se extrae directamente en memoria, sin crear
     * primero un archivo FJF intermedio.
         */
        if (decompressedType == FileType.FJF) {

            String originalExtension
                    = getOriginalExtension(inputPath);

            FjfExtractor.ExtractionResult extractionResult
                    = FjfExtractor.extract(
                            decompressedData,
                            inputPath,
                            true,
                            originalExtension
                    );

            /*
         * Revisamos recursivamente todo lo que salió
         * de este FJF.
             */
            processExtractedChildren(
                    extractionResult,
                    recursionDepth + 1
            );

            return ProcessingResult.extractedFjf(
                    inputPath,
                    true,
                    extractionResult
            );
        }

        /*
     * Caso 2:
     *
     * CMPS -> cualquier otro formato
     *
     * Se escribe el resultado descomprimido.
         */
        Path outputFile
                = buildDecompressedOutputPath(
                        inputPath,
                        decompressedType
                );

        Files.write(
                outputFile,
                decompressedData,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE
        );

        /*
     * Es posible que el resultado vuelva a ser otro CMPS.
     *
     * Ejemplo:
     *
     * CMPS -> CMPS -> FJF
     *
     * En ese caso continuamos automáticamente.
         */
        if (decompressedType == FileType.CMPS) {
            processInternal(
                    outputFile,
                    recursionDepth + 1
            );
        }

        return ProcessingResult.decompressedFile(
                inputPath,
                outputFile,
                decompressedType
        );
    }

    private static void processExtractedChildren(
            FjfExtractor.ExtractionResult extractionResult,
            int recursionDepth
    ) throws IOException {

        if (extractionResult == null) {
            return;
        }

        if (recursionDepth > MAX_RECURSION_DEPTH) {
            throw new IllegalStateException(
                    "Se superó la profundidad máxima procesando la carpeta: "
                    + extractionResult.getOutputDirectory()
            );
        }

        for (FjfExtractor.ExtractedFile extractedFile
                : extractionResult.getExtractedFiles()) {

            Path extractedPath
                    = extractedFile.getPath();

            if (extractedPath == null
                    || !Files.isRegularFile(extractedPath)) {
                continue;
            }

            System.out.println(
                    "    Procesando hijo: "
                    + extractedPath.getFileName()
            );

            /*
         * processInternal decidirá si es:
         *
         * - FJF;
         * - CMPS;
         * - o un archivo que no requiere más procesamiento.
             */
            processInternal(
                    extractedPath,
                    recursionDepth
            );
        }
    }

    private static boolean isHepMetadataFile(
            Path filePath
    ) {
        if (filePath == null
                || filePath.getFileName() == null) {
            return false;
        }

        String fileName
                = filePath.getFileName().toString();

        return fileName.equalsIgnoreCase(
                HepMetadata.FILE_NAME
        );
    }

    /**
     * Construye la ruta para un CMPS descomprimido que no contiene FJF.
     *
     * Ejemplo:
     *
     * title_a_sp.tpl
     *
     * Si el contenido se detecta como TIM2:
     *
     * title_a_sp.tim2
     */
    private static Path buildDecompressedOutputPath(
            Path inputPath,
            FileType detectedType
    ) {
        Path absolutePath
                = inputPath.toAbsolutePath().normalize();

        String inputFileName
                = absolutePath.getFileName().toString();

        String baseName
                = removeLastExtension(inputFileName);

        String extension
                = chooseDecompressedExtension(
                        detectedType
                );

        String outputFileName
                = baseName + "." + extension;

        if (outputFileName.equalsIgnoreCase(inputFileName)) {
            outputFileName
                    = baseName
                    + "_decompressed."
                    + extension;
        }

        Path parent
                = absolutePath.getParent();

        if (parent == null) {
            return Path.of(outputFileName);
        }

        return parent.resolve(outputFileName);
    }

    /**
     * Devuelve la extensión detectada.
     *
     * Cuando no se reconoce el contenido, se utiliza ".bin".
     */
    private static String chooseDecompressedExtension(
            FileType detectedType
    ) {
        if (detectedType == null
                || detectedType == FileType.CMPS) {
            return FileType.BIN.getExtension();
        }

        return detectedType.getExtension();
    }

    private static String removeLastExtension(
            String fileName
    ) {
        int lastDot
                = fileName.lastIndexOf('.');

        if (lastDot <= 0) {
            return fileName;
        }

        return fileName.substring(0, lastDot);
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

        if (lastDot <= 0
                || lastDot == fileName.length() - 1) {
            return "";
        }

        return fileName.substring(lastDot);
    }

    private static void validateInputPath(
            Path inputPath
    ) {
        if (inputPath == null) {
            throw new IllegalArgumentException(
                    "La ruta del archivo no puede ser null."
            );
        }

        if (!Files.isRegularFile(inputPath)) {
            throw new IllegalArgumentException(
                    "El archivo no existe o no es un archivo regular: "
                    + inputPath
            );
        }
    }

    public enum ProcessingType {

        /*
         * Se extrajo un FJF.
         */
        FJF_EXTRACTED,
        /*
         * Se descomprimió un CMPS, pero no contenía FJF.
         */
        FILE_DECOMPRESSED,
        /*
         * El archivo no es compatible todavía.
         */
        UNSUPPORTED
    }

    public static final class ProcessingResult {

        private final Path inputPath;
        private final ProcessingType processingType;
        private final FileType detectedType;
        private final boolean decompressionUsed;
        private final Path outputPath;
        private final FjfExtractor.ExtractionResult extractionResult;

        private ProcessingResult(
                Path inputPath,
                ProcessingType processingType,
                FileType detectedType,
                boolean decompressionUsed,
                Path outputPath,
                FjfExtractor.ExtractionResult extractionResult
        ) {
            this.inputPath = inputPath;
            this.processingType = processingType;
            this.detectedType = detectedType;
            this.decompressionUsed = decompressionUsed;
            this.outputPath = outputPath;
            this.extractionResult = extractionResult;
        }

        private static ProcessingResult extractedFjf(
                Path inputPath,
                boolean decompressionUsed,
                FjfExtractor.ExtractionResult extractionResult
        ) {
            return new ProcessingResult(
                    inputPath,
                    ProcessingType.FJF_EXTRACTED,
                    FileType.FJF,
                    decompressionUsed,
                    extractionResult.getOutputDirectory(),
                    extractionResult
            );
        }

        private static ProcessingResult decompressedFile(
                Path inputPath,
                Path outputFile,
                FileType detectedType
        ) {
            return new ProcessingResult(
                    inputPath,
                    ProcessingType.FILE_DECOMPRESSED,
                    detectedType,
                    true,
                    outputFile,
                    null
            );
        }

        private static ProcessingResult unsupported(
                Path inputPath,
                FileType detectedType
        ) {
            return new ProcessingResult(
                    inputPath,
                    ProcessingType.UNSUPPORTED,
                    detectedType,
                    false,
                    null,
                    null
            );
        }

        public Path getInputPath() {
            return inputPath;
        }

        public ProcessingType getProcessingType() {
            return processingType;
        }

        public FileType getDetectedType() {
            return detectedType;
        }

        public boolean isDecompressionUsed() {
            return decompressionUsed;
        }

        public Path getOutputPath() {
            return outputPath;
        }

        public FjfExtractor.ExtractionResult
                getExtractionResult() {

            return extractionResult;
        }
    }
}
