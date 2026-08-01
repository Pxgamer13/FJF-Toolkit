package Utils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;

public final class HepMetadata {

    public static final String FILE_NAME = "type.hep";

    private final int fileCount;
    private final boolean decompressionRequired;
    private final String originalExtension;

    public HepMetadata(
            int fileCount,
            boolean decompressionRequired,
            String originalExtension
    ) {
        if (fileCount < 0) {
            throw new IllegalArgumentException(
                    "La cantidad de archivos no puede ser negativa."
            );
        }

        this.fileCount = fileCount;
        this.decompressionRequired = decompressionRequired;
        this.originalExtension =
                normalizeExtension(originalExtension);
    }

    public int getFileCount() {
        return fileCount;
    }

    public boolean isDecompressionRequired() {
        return decompressionRequired;
    }

    public String getOriginalExtension() {
        return originalExtension;
    }

    /**
     * Guarda el archivo type.hep dentro del directorio indicado.
     *
     * Formato:
     *
     * cantidadArchivos
     * True/False
     * .extension
     *
     * Se utilizan saltos de línea CRLF para mantener el mismo
     * formato del archivo de ejemplo.
     */
    public Path write(Path outputDirectory)
            throws IOException {

        if (outputDirectory == null) {
            throw new IllegalArgumentException(
                    "El directorio de salida no puede ser null."
            );
        }

        Files.createDirectories(outputDirectory);

        Path metadataPath =
                outputDirectory.resolve(FILE_NAME);

        String booleanText =
                decompressionRequired
                        ? "True"
                        : "False";

        String content =
                fileCount
                        + "\r\n"
                        + booleanText
                        + "\r\n"
                        + originalExtension;

        Files.write(
                metadataPath,
                content.getBytes(StandardCharsets.UTF_8),
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE
        );

        return metadataPath;
    }

    /**
     * Lee un type.hep existente.
     *
     * Este método nos servirá posteriormente durante
     * la reconstrucción del contenedor.
     */
    public static HepMetadata read(Path metadataPath)
            throws IOException {

        if (metadataPath == null) {
            throw new IllegalArgumentException(
                    "La ruta del type.hep no puede ser null."
            );
        }

        if (!Files.isRegularFile(metadataPath)) {
            throw new IllegalArgumentException(
                    "No existe el archivo type.hep: "
                            + metadataPath
            );
        }

        List<String> lines =
                Files.readAllLines(
                        metadataPath,
                        StandardCharsets.UTF_8
                );

        if (lines.size() < 3) {
            throw new IllegalArgumentException(
                    "El archivo type.hep está incompleto. "
                            + "Se esperaban al menos tres líneas."
            );
        }

        int fileCount;

        try {
            fileCount =
                    Integer.parseInt(lines.get(0).trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    "La primera línea de type.hep "
                            + "no contiene una cantidad válida.",
                    exception
            );
        }

        String booleanValue =
                lines.get(1).trim();

        boolean decompressionRequired;

        if (booleanValue.equalsIgnoreCase("true")) {
            decompressionRequired = true;
        } else if (booleanValue.equalsIgnoreCase("false")) {
            decompressionRequired = false;
        } else {
            throw new IllegalArgumentException(
                    "La segunda línea de type.hep debe ser "
                            + "True o False."
            );
        }

        String originalExtension =
                lines.get(2).trim();

        return new HepMetadata(
                fileCount,
                decompressionRequired,
                originalExtension
        );
    }

    private static String normalizeExtension(
            String extension
    ) {
        if (extension == null) {
            return "";
        }

        String normalized = extension.trim();

        if (normalized.isEmpty()) {
            return "";
        }

        if (!normalized.startsWith(".")) {
            normalized = "." + normalized;
        }

        return normalized.toLowerCase();
    }

    @Override
    public String toString() {
        return "HepMetadata{"
                + "fileCount=" + fileCount
                + ", decompressionRequired="
                + decompressionRequired
                + ", originalExtension='"
                + originalExtension + '\''
                + '}';
    }
}