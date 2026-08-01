package Utils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class SmartFileProcessor {

    private SmartFileProcessor() {
        // Clase de utilidad.
    }

    /**
     * Punto único de entrada de la herramienta.
     *
     * Si recibe type.hep:
     * reconstruye recursivamente el contenedor.
     *
     * Si recibe cualquier otro archivo:
     * intenta procesarlo mediante FileProcessor:
     *
     * - FJF directo;
     * - CMPS;
     * - CMPS que contiene FJF;
     * - extracción recursiva de FJF internos.
     */
    public static SmartProcessingResult process(
            Path inputPath
    ) throws IOException {

        validateInputPath(inputPath);

        if (isHepMetadataFile(inputPath)) {
            FjfRebuilder.RebuildResult rebuildResult =
                    FjfRebuilder.rebuild(inputPath);

            return SmartProcessingResult.rebuilt(
                    inputPath,
                    rebuildResult
            );
        }

        FileProcessor.ProcessingResult processingResult =
                FileProcessor.process(inputPath);

        return SmartProcessingResult.extracted(
                inputPath,
                processingResult
        );
    }

    private static boolean isHepMetadataFile(
            Path inputPath
    ) {
        if (inputPath == null
                || inputPath.getFileName() == null) {
            return false;
        }

        return inputPath
                .getFileName()
                .toString()
                .equalsIgnoreCase(
                        HepMetadata.FILE_NAME
                );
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

    public enum OperationType {

        /*
         * Se ejecutó extracción o descompresión.
         */
        EXTRACTION,

        /*
         * Se ejecutó reconstrucción.
         */
        REBUILD
    }

    public static final class SmartProcessingResult {

        private final Path inputPath;
        private final OperationType operationType;

        private final FileProcessor.ProcessingResult
                extractionResult;

        private final FjfRebuilder.RebuildResult
                rebuildResult;

        private SmartProcessingResult(
                Path inputPath,
                OperationType operationType,
                FileProcessor.ProcessingResult extractionResult,
                FjfRebuilder.RebuildResult rebuildResult
        ) {
            this.inputPath = inputPath;
            this.operationType = operationType;
            this.extractionResult = extractionResult;
            this.rebuildResult = rebuildResult;
        }

        private static SmartProcessingResult extracted(
                Path inputPath,
                FileProcessor.ProcessingResult extractionResult
        ) {
            return new SmartProcessingResult(
                    inputPath,
                    OperationType.EXTRACTION,
                    extractionResult,
                    null
            );
        }

        private static SmartProcessingResult rebuilt(
                Path inputPath,
                FjfRebuilder.RebuildResult rebuildResult
        ) {
            return new SmartProcessingResult(
                    inputPath,
                    OperationType.REBUILD,
                    null,
                    rebuildResult
            );
        }

        public Path getInputPath() {
            return inputPath;
        }

        public OperationType getOperationType() {
            return operationType;
        }

        public boolean isExtraction() {
            return operationType
                    == OperationType.EXTRACTION;
        }

        public boolean isRebuild() {
            return operationType
                    == OperationType.REBUILD;
        }

        public FileProcessor.ProcessingResult
                getExtractionResult() {

            return extractionResult;
        }

        public FjfRebuilder.RebuildResult
                getRebuildResult() {

            return rebuildResult;
        }
    }
}