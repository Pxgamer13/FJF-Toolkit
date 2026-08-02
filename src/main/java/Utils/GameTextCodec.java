package Utils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Lee y reconstruye los archivos de subtítulos del juego.
 *
 * La extensión puede ser:
 *
 * - .txt - .bin
 *
 * La extensión no modifica la estructura interna.
 *
 * Formato:
 *
 * uint16 count uint16 offsets[count] UTF-16LE subtitle data
 *
 * Cada entrada normalmente termina con:
 *
 * 00 00 FF 00
 *
 * equivalente a:
 *
 * U+0000 U+00FF
 */
public final class GameTextCodec {

    private static final int MAX_UNSIGNED_SHORT
            = 0xFFFF;

    private static final int TERMINATOR
            = 0x0000;

    private static final int ENTRY_SEPARATOR
            = 0x00FF;

    private static final String GAME_NEWLINE
            = "\u0000\u0001";

    private GameTextCodec() {
    }

    public static GameTextDocument read(
            Path inputPath
    ) throws IOException {

        return read(
                inputPath,
                false
        );
    }

    public static GameTextDocument read(
            Path inputPath,
            boolean restoreSpanishCharacters
    ) throws IOException {

        Objects.requireNonNull(
                inputPath,
                "The input path cannot be null."
        );

        Path normalizedPath
                = inputPath
                        .toAbsolutePath()
                        .normalize();

        if (!Files.isRegularFile(normalizedPath)) {
            throw new IllegalArgumentException(
                    "The selected path is not a regular file: "
                    + normalizedPath
            );
        }

        byte[] data
                = Files.readAllBytes(
                        normalizedPath
                );

        List<String> subtitles
                = decodeSubtitles(data);

        if (restoreSpanishCharacters) {
            List<String> restoredSubtitles
                    = new ArrayList<>(
                            subtitles.size()
                    );

            for (String subtitle : subtitles) {
                restoredSubtitles.add(
                        SpanishTextPatcher
                                .restoreSpanishCharacters(
                                        subtitle
                                )
                );
            }

            subtitles = restoredSubtitles;
        }

        return new GameTextDocument(
                normalizedPath,
                subtitles
        );
    }

    public static String toDisplayText(
            String gameText
    ) {
        if (gameText == null) {
            return "";
        }

        return gameText.replace(
                GAME_NEWLINE,
                "\n"
        );
    }

    public static String fromDisplayText(
            String displayText
    ) {
        if (displayText == null) {
            return "";
        }

        return displayText
                .replace("\r\n", "\n")
                .replace("\r", "\n")
                .replace(
                        "\n",
                        GAME_NEWLINE
                );
    }

    public static List<String> decodeSubtitles(
            byte[] data
    ) {
        validateBasicStructure(data);

        int fileSizeInUnits
                = data.length / 2;

        int subtitleCount
                = readUnsignedShortLittleEndian(
                        data,
                        0
                );

        if (subtitleCount == 0) {
            if (data.length != 2) {
                throw new IllegalArgumentException(
                        "The file declares zero subtitles "
                        + "but contains additional data."
                );
            }

            return new ArrayList<>();
        }

        int headerSizeInUnits
                = subtitleCount + 1;

        if (headerSizeInUnits > fileSizeInUnits) {
            throw new IllegalArgumentException(
                    "The subtitle offset table exceeds the file size."
            );
        }

        int[] offsets
                = readAndValidateOffsets(
                        data,
                        subtitleCount,
                        fileSizeInUnits,
                        headerSizeInUnits
                );

        List<String> subtitles
                = new ArrayList<>(subtitleCount);

        for (int index = 0;
                index < subtitleCount;
                index++) {

            int startUnit
                    = offsets[index];

            int endUnit
                    = index + 1 < subtitleCount
                            ? offsets[index + 1]
                            : fileSizeInUnits;

            String subtitle
                    = decodeSubtitleEntry(
                            data,
                            startUnit,
                            endUnit,
                            index
                    );

            subtitles.add(subtitle);
        }

        return subtitles;
    }

    public static byte[] encode(
            GameTextDocument document
    ) {
        Objects.requireNonNull(
                document,
                "The document cannot be null."
        );

        return encode(
                document.getSubtitles()
        );
    }

    public static byte[] encode(
            List<String> subtitles
    ) {
        Objects.requireNonNull(
                subtitles,
                "The subtitle list cannot be null."
        );

        if (subtitles.size() > MAX_UNSIGNED_SHORT - 1) {
            throw new IllegalArgumentException(
                    "The document contains too many subtitles: "
                    + subtitles.size()
            );
        }

        int subtitleCount
                = subtitles.size();

        List<byte[]> encodedSubtitles
                = new ArrayList<>(subtitleCount);

        int[] offsets
                = new int[subtitleCount];

        /*
         * Una unidad para count y una unidad por offset.
         */
        int currentOffsetInUnits
                = subtitleCount + 1;

        for (int index = 0;
                index < subtitleCount;
                index++) {

            String subtitle
                    = subtitles.get(index);

            if (subtitle == null) {
                subtitle = "";
            }

            /*
 * El contenido puede incluir códigos de control UTF-16,
 * incluyendo U+0000 y U+0001.
 *
 * Solamente añadimos al final el terminador estructural
 * 0000 00FF.
             */
            byte[] textBytes
                    = subtitle.getBytes(
                            StandardCharsets.UTF_16LE
                    );

            if ((textBytes.length & 1) != 0) {
                throw new IllegalStateException(
                        "UTF-16LE generated an invalid odd byte count."
                );
            }

            offsets[index]
                    = currentOffsetInUnits;

            /*
             * Texto +
             * terminador 0000 +
             * separador 00FF.
             */
            int entrySizeInUnits
                    = textBytes.length / 2 + 2;

            currentOffsetInUnits
                    += entrySizeInUnits;

            if (currentOffsetInUnits > MAX_UNSIGNED_SHORT) {
                throw new IllegalArgumentException(
                        "The rebuilt subtitle file exceeds the "
                        + "16-bit offset limit near entry "
                        + index
                        + "."
                );
            }

            encodedSubtitles.add(textBytes);
        }

        ByteArrayOutputStream output
                = new ByteArrayOutputStream(
                        currentOffsetInUnits * 2
                );

        writeUnsignedShortLittleEndian(
                output,
                subtitleCount
        );

        for (int offset : offsets) {
            writeUnsignedShortLittleEndian(
                    output,
                    offset
            );
        }

        for (byte[] textBytes : encodedSubtitles) {
            output.writeBytes(textBytes);

            writeUnsignedShortLittleEndian(
                    output,
                    TERMINATOR
            );

            writeUnsignedShortLittleEndian(
                    output,
                    ENTRY_SEPARATOR
            );
        }

        padTo16ByteAlignment(output);

        return output.toByteArray();
    }

    private static void padTo16ByteAlignment(
            ByteArrayOutputStream output
    ) {
        int remainder
                = output.size() % 16;

        if (remainder == 0) {
            return;
        }

        int paddingBytes
                = 16 - remainder;

        /*
     * El archivo trabaja en unidades UTF-16,
     * por lo que el padding se escribe en pares.
         */
        if ((paddingBytes & 1) != 0) {
            throw new IllegalStateException(
                    "Invalid odd alignment padding: "
                    + paddingBytes
            );
        }

        for (int index = 0;
                index < paddingBytes;
                index += 2) {

            writeUnsignedShortLittleEndian(
                    output,
                    0x0000
            );
        }
    }

    /**
     * Guarda el documento en una ruta nueva o reemplaza un archivo existente.
     *
     * Se escribe primero en un archivo temporal para reducir el riesgo de dejar
     * el archivo incompleto.
     */
    public static void write(
            Path outputPath,
            GameTextDocument document
    ) throws IOException {

        Objects.requireNonNull(
                outputPath,
                "The output path cannot be null."
        );

        Objects.requireNonNull(
                document,
                "The document cannot be null."
        );

        Path normalizedOutput
                = outputPath
                        .toAbsolutePath()
                        .normalize();

        Path parent
                = normalizedOutput.getParent();

        if (parent != null) {
            Files.createDirectories(parent);
        }

        byte[] rebuiltData
                = encode(document);

        String temporaryName
                = normalizedOutput
                        .getFileName()
                        .toString()
                + ".tmp";

        Path temporaryPath
                = parent == null
                        ? Path.of(temporaryName)
                        : parent.resolve(temporaryName);

        int suffix = 2;

        while (Files.exists(temporaryPath)) {
            temporaryName
                    = normalizedOutput
                            .getFileName()
                            .toString()
                    + ".tmp"
                    + suffix;

            temporaryPath
                    = parent == null
                            ? Path.of(temporaryName)
                            : parent.resolve(temporaryName);

            suffix++;
        }

        try {
            Files.write(
                    temporaryPath,
                    rebuiltData,
                    StandardOpenOption.CREATE_NEW,
                    StandardOpenOption.WRITE
            );

            replaceFile(
                    temporaryPath,
                    normalizedOutput
            );

            document.markSaved();

        } catch (Exception exception) {
            Files.deleteIfExists(temporaryPath);

            if (exception instanceof IOException) {
                throw (IOException) exception;
            }

            throw exception;
        }
    }

    private static int[] readAndValidateOffsets(
            byte[] data,
            int subtitleCount,
            int fileSizeInUnits,
            int expectedFirstOffset
    ) {
        int[] offsets
                = new int[subtitleCount];

        int previousOffset = -1;

        for (int index = 0;
                index < subtitleCount;
                index++) {

            int tableBytePosition
                    = 2 + index * 2;

            int currentOffset
                    = readUnsignedShortLittleEndian(
                            data,
                            tableBytePosition
                    );

            if (index == 0
                    && currentOffset
                    != expectedFirstOffset) {

                throw new IllegalArgumentException(
                        "The first subtitle offset is invalid. "
                        + "Expected: "
                        + expectedFirstOffset
                        + ", found: "
                        + currentOffset
                );
            }

            if (currentOffset < expectedFirstOffset
                    || currentOffset > fileSizeInUnits) {

                throw new IllegalArgumentException(
                        "Subtitle offset "
                        + index
                        + " is outside the text region: "
                        + currentOffset
                );
            }

            if (previousOffset >= 0
                    && currentOffset < previousOffset) {

                throw new IllegalArgumentException(
                        "The subtitle offsets are not ordered "
                        + "at entry "
                        + index
                        + "."
                );
            }

            offsets[index]
                    = currentOffset;

            previousOffset
                    = currentOffset;
        }

        return offsets;
    }

    private static String decodeSubtitleEntry(
            byte[] data,
            int startUnit,
            int endUnit,
            int subtitleIndex
    ) {
        if (endUnit < startUnit) {
            throw new IllegalArgumentException(
                    "Subtitle "
                    + subtitleIndex
                    + " has a negative size."
            );
        }

        int startByte
                = startUnit * 2;

        int endByte
                = endUnit * 2;

        if (startByte < 0
                || endByte > data.length) {

            throw new IllegalArgumentException(
                    "Subtitle "
                    + subtitleIndex
                    + " exceeds the file boundaries."
            );
        }

        if (endByte - startByte < 2) {
            throw new IllegalArgumentException(
                    "Subtitle "
                    + subtitleIndex
                    + " is too small to contain its terminator."
            );
        }

        int terminatorByte
                = findEntryTerminatorByte(
                        data,
                        startByte,
                        endByte,
                        subtitleIndex
                );

        /*
     * Todo lo anterior al terminador estructural
     * se conserva como contenido, incluidos comandos.
         */
        return new String(
                data,
                startByte,
                terminatorByte - startByte,
                StandardCharsets.UTF_16LE
        );
    }

    private static int findEntryTerminatorByte(
            byte[] data,
            int startByte,
            int endByte,
            int subtitleIndex
    ) {
        /*
     * Formato normal:
     *
     * contenido
     * 0000
     * 00FF
         */
        for (int position = endByte - 2;
                position >= startByte;
                position -= 2) {

            int value
                    = readUnsignedShortLittleEndian(
                            data,
                            position
                    );

            if (value != ENTRY_SEPARATOR) {
                continue;
            }

            int terminatorByte
                    = position - 2;

            if (terminatorByte < startByte) {
                break;
            }

            int terminator
                    = readUnsignedShortLittleEndian(
                            data,
                            terminatorByte
                    );

            if (terminator == TERMINATOR) {
                return terminatorByte;
            }
        }

        /*
     * Compatibilidad con archivos originales defectuosos
     * que no contienen el 00FF final.
     *
     * La tabla de offsets ya delimita la entrada, por lo que
     * usamos el último 0000 dentro de su rango.
         */
        for (int position = endByte - 2;
                position >= startByte;
                position -= 2) {

            int value
                    = readUnsignedShortLittleEndian(
                            data,
                            position
                    );

            if (value == TERMINATOR) {
                System.out.println(
                        "[GAME TEXT WARNING] Subtitle "
                        + subtitleIndex
                        + " has no final 0x00FF. "
                        + "Using the last 0x0000 as terminator."
                );

                return position;
            }
        }

        throw new IllegalArgumentException(
                "Subtitle "
                + subtitleIndex
                + " contains neither a valid 0x0000 0x00FF trailer "
                + "nor a fallback 0x0000 terminator."
        );
    }

    private static int findFinalSeparator(
            byte[] data,
            int startByte,
            int endByte,
            int subtitleIndex
    ) {
        /*
     * Buscamos hacia atrás el último 00FF dentro
     * del rango delimitado por los offsets.
         */
        for (int position = endByte - 2;
                position >= startByte;
                position -= 2) {

            int value
                    = readUnsignedShortLittleEndian(
                            data,
                            position
                    );

            if (value == ENTRY_SEPARATOR) {
                /*
             * Puede existir padding después del separador.
             * Los offsets ya delimitan la entrada.
                 */
                return position;
            }
        }

        throw new IllegalArgumentException(
                "Subtitle "
                + subtitleIndex
                + " has no final separator 0x00FF."
        );
    }

    private static void validateBasicStructure(
            byte[] data
    ) {
        Objects.requireNonNull(
                data,
                "The input data cannot be null."
        );

        if (data.length < 2) {
            throw new IllegalArgumentException(
                    "The file is too small to contain a subtitle header."
            );
        }

        if ((data.length & 1) != 0) {
            throw new IllegalArgumentException(
                    "The subtitle file has an odd byte count."
            );
        }
    }

    private static int readUnsignedShortLittleEndian(
            byte[] data,
            int offset
    ) {
        if (offset < 0
                || offset + 1 >= data.length) {

            throw new IllegalArgumentException(
                    "Cannot read uint16 at byte offset "
                    + offset
                    + "."
            );
        }

        return (data[offset] & 0xFF)
                | ((data[offset + 1] & 0xFF) << 8);
    }

    private static void writeUnsignedShortLittleEndian(
            ByteArrayOutputStream output,
            int value
    ) {
        if (value < 0
                || value > MAX_UNSIGNED_SHORT) {

            throw new IllegalArgumentException(
                    "Value does not fit in uint16: "
                    + value
            );
        }

        output.write(
                value & 0xFF
        );

        output.write(
                (value >>> 8) & 0xFF
        );
    }

    private static void replaceFile(
            Path temporaryPath,
            Path outputPath
    ) throws IOException {

        try {
            Files.move(
                    temporaryPath,
                    outputPath,
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE
            );

        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(
                    temporaryPath,
                    outputPath,
                    StandardCopyOption.REPLACE_EXISTING
            );
        }
    }
}
