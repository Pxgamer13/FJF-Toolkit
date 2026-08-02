package Utils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;

public final class SpanishTextPatcher {

    /*
     * Carácter español original -> carácter sustituto reconocido
     * por la versión japonesa.
     */
    private static final Map<Character, Character> REPLACEMENTS;
    private static final Map<Character, Character> REVERSE_REPLACEMENTS;

    static {
        Map<Character, Character> replacements
                = new LinkedHashMap<Character, Character>();

        replacements.put('Á', '両'); // U+4E21
        replacements.put('É', '並'); // U+4E26
        replacements.put('Í', '中'); // U+4E2D
        replacements.put('Ó', '丸'); // U+4E38
        replacements.put('Ú', '主'); // U+4E3B

        replacements.put('á', '乃'); // U+4E43
        replacements.put('é', '久'); // U+4E45
        replacements.put('í', '之'); // U+4E4B
        replacements.put('ó', '乗'); // U+4E57
        replacements.put('ú', '乙'); // U+4E59

        replacements.put('ñ', '九'); // U+4E5D
        replacements.put('¿', '也'); // U+4E5F

        replacements.put('Q', '乱'); // U+4E71
        replacements.put('q', '乳'); // U+4E73

        replacements.put('ü', '了'); // U+4E86
        replacements.put('¡', '予'); // U+4E88

        REPLACEMENTS = Collections.unmodifiableMap(
                replacements
        );

        Map<Character, Character> reverseReplacements
                = new LinkedHashMap<Character, Character>();

        for (Map.Entry<Character, Character> entry
                : replacements.entrySet()) {

            Character previous
                    = reverseReplacements.put(
                            entry.getValue(),
                            entry.getKey()
                    );

            if (previous != null) {
                throw new IllegalStateException(
                        "El carácter parcheado "
                        + entry.getValue()
                        + " está asignado a más de un carácter español."
                );
            }
        }

        REVERSE_REPLACEMENTS
                = Collections.unmodifiableMap(
                        reverseReplacements
                );
    }

    /**
     * Convierte los kanjis usados por el parche nuevamente en sus caracteres
     * españoles originales.
     *
     * Este método solamente modifica la representación cargada por el editor.
     * No toca directamente el archivo.
     */
    public static String restoreSpanishCharacters(
            String patchedText
    ) {
        if (patchedText == null
                || patchedText.isEmpty()) {

            return patchedText;
        }

        StringBuilder restoredText
                = new StringBuilder(
                        patchedText.length()
                );

        for (int index = 0;
                index < patchedText.length();
                index++) {

            char currentCharacter
                    = patchedText.charAt(index);

            Character restoredCharacter
                    = REVERSE_REPLACEMENTS.get(
                            currentCharacter
                    );

            restoredText.append(
                    restoredCharacter == null
                            ? currentCharacter
                            : restoredCharacter.charValue()
            );
        }

        return restoredText.toString();
    }

    private SpanishTextPatcher() {
        // Clase de utilidad.
    }

    /**
     * Parchea un archivo en el mismo lugar.
     *
     * Antes de modificarlo crea una copia:
     *
     * archivo.txt.bak
     *
     * @param inputFile archivo que se debe parchear.
     * @return cantidad total de caracteres sustituidos.
     */
    public static int patchFile(Path inputFile)
            throws IOException {

        return patchFile(
                inputFile,
                inputFile,
                true
        );
    }

    /**
     * Parchea un archivo y escribe el resultado en otra ruta.
     *
     * El procesamiento se realiza directamente sobre unidades UTF-16LE, sin
     * decodificar ni reconstruir el archivo completo.
     *
     * @param inputFile archivo de entrada.
     * @param outputFile archivo de salida.
     * @param createBackup crea .bak si entrada y salida son iguales.
     * @return cantidad total de sustituciones.
     */
    public static int patchFile(
            Path inputFile,
            Path outputFile,
            boolean createBackup
    ) throws IOException {

        validateInputFile(inputFile);

        if (outputFile == null) {
            throw new IllegalArgumentException(
                    "La ruta de salida no puede ser null."
            );
        }

        Path normalizedInput
                = inputFile.toAbsolutePath().normalize();

        Path normalizedOutput
                = outputFile.toAbsolutePath().normalize();

        byte[] data
                = Files.readAllBytes(normalizedInput);

        if ((data.length & 1) != 0) {
            throw new IllegalArgumentException(
                    "El archivo tiene un tamaño impar y no parece "
                    + "estar compuesto completamente por "
                    + "unidades UTF-16LE: "
                    + normalizedInput
            );
        }

        int replacementCount;

        try {
            replacementCount
                    = patchTextEntries(
                            data
                    );

        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                    "Error processing file:\n"
                    + normalizedInput
                    + "\n\n"
                    + ex.getMessage(),
                    ex
            );
        }

        if (normalizedInput.equals(normalizedOutput)
                && createBackup) {

            Path backupPath
                    = normalizedInput.resolveSibling(
                            normalizedInput
                                    .getFileName()
                                    .toString()
                            + ".bak"
                    );

            /*
             * No sobrescribe un respaldo previo.
             */
            if (!Files.exists(backupPath)) {
                Files.copy(
                        normalizedInput,
                        backupPath,
                        StandardCopyOption.COPY_ATTRIBUTES
                );
            }
        }

        Path outputParent
                = normalizedOutput.getParent();

        if (outputParent != null) {
            Files.createDirectories(outputParent);
        }

        Files.write(
                normalizedOutput,
                data,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE
        );

        return replacementCount;
    }

    private static int patchTextEntries(
            byte[] data
    ) {
        /*
     * También valida el encabezado y la tabla.
         */
        findTextStartOffset(data);

        int entryCount
                = readUnsignedShortLittleEndian(
                        data,
                        0
                );

        int fileSizeInUnits
                = data.length / 2;

        int replacementCount = 0;

        for (int entryIndex = 0;
                entryIndex < entryCount;
                entryIndex++) {

            int startUnit
                    = readUnsignedShortLittleEndian(
                            data,
                            2 + entryIndex * 2
                    );

            int endUnit;

            if (entryIndex + 1 < entryCount) {
                endUnit
                        = readUnsignedShortLittleEndian(
                                data,
                                2 + (entryIndex + 1) * 2
                        );
            } else {
                endUnit = fileSizeInUnits;
            }

            int startByte
                    = startUnit * 2;

            int endByte
                    = endUnit * 2;

            int terminatorByte
                    = findEntryTerminatorByte(
                            data,
                            startByte,
                            endByte,
                            entryIndex
                    );

            /*
         * Parcheamos solamente el contenido anterior
         * al terminador estructural final.
         *
         * No se toca:
         *
         * 0000 00FF
         * ni el padding posterior.
             */
            replacementCount
                    += patchEntryPayload(
                            data,
                            startByte,
                            terminatorByte
                    );
        }

        return replacementCount;
    }

    private static int findEntryTerminatorByte(
            byte[] data,
            int startByte,
            int endByte,
            int entryIndex
    ) {
        /*
     * Formato normal:
     *
     * ... texto ...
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

            if (value != 0x00FF) {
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

            if (terminator == 0x0000) {
                return terminatorByte;
            }
        }

        /*
     * Algunos archivos originales tienen entradas defectuosas
     * sin el separador 0x00FF.
     *
     * Como la tabla de offsets ya delimita la entrada,
     * usamos como respaldo el último 0x0000 encontrado.
         */
        for (int position = endByte - 2;
                position >= startByte;
                position -= 2) {

            int value
                    = readUnsignedShortLittleEndian(
                            data,
                            position
                    );

            if (value == 0x0000) {
                System.out.println(
                        "[SPANISH PATCH WARNING] Entry "
                        + entryIndex
                        + " has no final 0x00FF. "
                        + "Using the last 0x0000 as terminator."
                );

                return position;
            }
        }

        throw new IllegalArgumentException(
                "La entrada "
                + entryIndex
                + " no contiene ni separador 0x00FF "
                + "ni terminador final 0x0000."
        );
    }

    private static int findLastEntrySeparator(
            byte[] data,
            int startByte,
            int endByte,
            int entryIndex
    ) {
        for (int position = endByte - 2;
                position >= startByte;
                position -= 2) {

            int value
                    = readUnsignedShortLittleEndian(
                            data,
                            position
                    );

            if (value == 0x00FF) {
                return position;
            }
        }

        throw new IllegalArgumentException(
                "La entrada "
                + entryIndex
                + " no contiene un separador final 0x00FF."
        );
    }

    private static int patchEntryPayload(
            byte[] data,
            int entryStartByte,
            int entryEndByte
    ) {
        int textStartByte
                = findPatchableTextStart(
                        data,
                        entryStartByte,
                        entryEndByte
                );

        /*
     * Puede tratarse de una entrada sin texto visible.
         */
        if (textStartByte < 0) {
            return 0;
        }

        int textEndByte
                = findPatchableTextEnd(
                        data,
                        textStartByte,
                        entryEndByte
                );

        int replacementCount = 0;

        for (int offset = textStartByte;
                offset + 1 < textEndByte;
                offset += 2) {

            char currentCharacter
                    = readUtf16LeCharacter(
                            data,
                            offset
                    );

            Character replacement
                    = REPLACEMENTS.get(
                            currentCharacter
                    );

            if (replacement == null) {
                continue;
            }

            writeUtf16LeCharacter(
                    data,
                    offset,
                    replacement.charValue()
            );

            replacementCount++;

            System.out.printf(
                    "[SPANISH PATCH] Offset 0x%08X: U+%04X -> U+%04X%n",
                    offset,
                    (int) currentCharacter,
                    (int) replacement.charValue()
            );
        }

        return replacementCount;
    }

    private static int findPatchableTextStart(
            byte[] data,
            int entryStartByte,
            int entryEndByte
    ) {
        /*
     * Las entradas de diálogo normalmente usan 0x000B
     * como comando inmediatamente anterior al texto.
     *
     * Todo lo anterior se conserva como información
     * estructural de la entrada.
         */
        for (int offset = entryStartByte;
                offset + 1 < entryEndByte;
                offset += 2) {

            int value
                    = readUnsignedShortLittleEndian(
                            data,
                            offset
                    );

            if (value == 0x000B) {
                return offset + 2;
            }
        }

        /*
     * Algunas entradas, como menús y descripciones,
     * no usan 0x000B. En esos casos buscamos el primer
     * tramo reconocible de texto.
         */
        return findLikelyTextRun(
                data,
                entryStartByte,
                entryEndByte
        );
    }

    private static int findLikelyTextRun(
            byte[] data,
            int startByte,
            int endByte
    ) {
        int offset = startByte;

        while (offset + 1 < endByte) {

            char currentCharacter
                    = readUtf16LeCharacter(
                            data,
                            offset
                    );

            if (!isLikelyTextCharacter(
                    currentCharacter
            )) {
                offset += 2;
                continue;
            }

            int runStartByte = offset;
            int textCharacterCount = 0;

            while (offset + 1 < endByte) {

                char runCharacter
                        = readUtf16LeCharacter(
                                data,
                                offset
                        );

                if (!isLikelyTextCharacter(
                        runCharacter
                )) {
                    break;
                }

                /*
             * Los espacios y signos ayudan a formar el tramo,
             * pero exigimos al menos dos letras o números
             * para considerarlo texto real.
                 */
                if (Character.isLetterOrDigit(
                        runCharacter
                )) {
                    textCharacterCount++;
                }

                offset += 2;
            }

            if (textCharacterCount >= 2) {
                return runStartByte;
            }

            /*
         * Evita quedar detenido en el mismo carácter
         * cuando el tramo fue demasiado corto.
             */
            if (offset == runStartByte) {
                offset += 2;
            }
        }

        return -1;
    }

    private static boolean isLikelyTextCharacter(
            char character
    ) {
        if (Character.isLetterOrDigit(
                character
        )) {
            return true;
        }

        if (character == ' '
                || character == '\t') {

            return true;
        }

        switch (character) {
            case '.':
            case ',':
            case ';':
            case ':':
            case '!':
            case '?':
            case '¡':
            case '¿':
            case '\'':
            case '"':
            case '-':
            case '(':
            case ')':
            case '[':
            case ']':
            case '/':
            case '%':
            case '+':
            case '*':
            case '=':
            case '<':
            case '>':
                return true;

            default:
                return false;
        }
    }

    private static int findPatchableTextEnd(
            byte[] data,
            int textStartByte,
            int entryEndByte
    ) {
        /*
     * En las entradas de diálogo, 0x0004 suele marcar
     * el final del bloque textual.
         */
        for (int offset = textStartByte;
                offset + 1 < entryEndByte;
                offset += 2) {

            int value
                    = readUnsignedShortLittleEndian(
                            data,
                            offset
                    );

            if (value == 0x0004) {
                return offset;
            }
        }

        /*
     * Las entradas simples de menú no siempre incluyen
     * 0x0004. En ese caso usamos el límite que ya calculó
     * patchTextEntries(), justo antes del terminador final.
         */
        return entryEndByte;
    }

    /**
     * Parchea todos los .txt de una carpeta.
     *
     * @param inputDirectory carpeta de entrada.
     * @param recursive true para incluir subcarpetas.
     * @return resultado general del parcheado.
     */
    public static DirectoryPatchResult patchDirectory(
            Path inputDirectory,
            boolean recursive
    ) throws IOException {

        return patchDirectory(
                inputDirectory,
                recursive,
                true
        );
    }

    private static char readUtf16LeCharacter(
            byte[] data,
            int offset
    ) {
        int lowByte
                = data[offset] & 0xFF;

        int highByte
                = data[offset + 1] & 0xFF;

        return (char) (lowByte
                | (highByte << 8));
    }

    private static void writeUtf16LeCharacter(
            byte[] data,
            int offset,
            char character
    ) {
        data[offset]
                = (byte) (character & 0xFF);

        data[offset + 1]
                = (byte) ((character >>> 8)
                & 0xFF);
    }

    private static boolean isTextFile(
            Path path
    ) {
        if (path == null
                || path.getFileName() == null) {
            return false;
        }

        return path
                .getFileName()
                .toString()
                .toLowerCase()
                .endsWith(".txt");
    }

    private static void validateInputFile(
            Path inputFile
    ) {
        if (inputFile == null) {
            throw new IllegalArgumentException(
                    "La ruta de entrada no puede ser null."
            );
        }

        if (!Files.isRegularFile(inputFile)) {
            throw new IllegalArgumentException(
                    "El archivo no existe: "
                    + inputFile
            );
        }
    }

    public static final class DirectoryPatchResult {

        private final int patchedFiles;
        private final int unchangedFiles;
        private final int totalReplacements;

        private DirectoryPatchResult(
                int patchedFiles,
                int unchangedFiles,
                int totalReplacements
        ) {
            this.patchedFiles = patchedFiles;
            this.unchangedFiles = unchangedFiles;
            this.totalReplacements
                    = totalReplacements;
        }

        public int getPatchedFiles() {
            return patchedFiles;
        }

        public int getUnchangedFiles() {
            return unchangedFiles;
        }

        public int getTotalReplacements() {
            return totalReplacements;
        }
    }

    public static DirectoryPatchResult patchDirectory(
            Path inputDirectory,
            boolean recursive,
            boolean createBackup
    ) throws IOException {

        if (inputDirectory == null
                || !Files.isDirectory(inputDirectory)) {

            throw new IllegalArgumentException(
                    "La ruta no es una carpeta válida: "
                    + inputDirectory
            );
        }

        int patchedFiles = 0;
        int unchangedFiles = 0;
        int totalReplacements = 0;

        int maximumDepth
                = recursive
                        ? Integer.MAX_VALUE
                        : 1;

        try (Stream<Path> paths
                = Files.walk(
                        inputDirectory,
                        maximumDepth
                )) {

                    Path[] textFiles
                            = paths
                                    .filter(Files::isRegularFile)
                                    .filter(
                                            SpanishTextPatcher::isTextFile
                                    )
                                    .toArray(Path[]::new);

                    for (Path textFile : textFiles) {

                        System.out.println(
                                "[SPANISH PATCH] Processing: "
                                + textFile
                        );
                        int replacements
                                = patchFile(
                                        textFile,
                                        textFile,
                                        createBackup
                                );

                        if (replacements > 0) {
                            patchedFiles++;
                            totalReplacements += replacements;

                            System.out.println(
                                    "[TXT PARCHEADO] "
                                    + textFile
                                    + " | reemplazos: "
                                    + replacements
                            );
                        } else {
                            unchangedFiles++;
                        }
                    }
                }

                return new DirectoryPatchResult(
                        patchedFiles,
                        unchangedFiles,
                        totalReplacements
                );
    }

    /**
     * Parchea todos los archivos .bin de una carpeta.
     *
     * Este método existe únicamente para el proceso especial de archivos de
     * texto almacenados con extensión .bin.
     *
     * No modifica el comportamiento normal de patchDirectory(), que sigue
     * procesando exclusivamente archivos .txt.
     *
     * @param inputDirectory carpeta que contiene los .bin.
     * @param recursive true para incluir subcarpetas.
     * @param createBackup true para crear .bak antes de modificar.
     * @return resumen del parcheado.
     */
    public static DirectoryPatchResult patchBinDirectory(
            Path inputDirectory,
            boolean recursive,
            boolean createBackup
    ) throws IOException {

        return patchDirectoryByExtension(
                inputDirectory,
                recursive,
                createBackup,
                ".bin",
                "BIN"
        );
    }

    /**
     * Sobrecarga cómoda: parchea .bin recursivamente y crea respaldos.
     */
    public static DirectoryPatchResult patchBinDirectory(
            Path inputDirectory
    ) throws IOException {

        return patchBinDirectory(
                inputDirectory,
                true,
                true
        );
    }

    private static DirectoryPatchResult patchDirectoryByExtension(
            Path inputDirectory,
            boolean recursive,
            boolean createBackup,
            String extension,
            String fileTypeLabel
    ) throws IOException {

        if (inputDirectory == null
                || !Files.isDirectory(inputDirectory)) {

            throw new IllegalArgumentException(
                    "La ruta no es una carpeta válida: "
                    + inputDirectory
            );
        }

        if (extension == null
                || extension.isBlank()) {

            throw new IllegalArgumentException(
                    "La extensión no puede estar vacía."
            );
        }

        String normalizedExtension
                = extension.startsWith(".")
                ? extension.toLowerCase()
                : "." + extension.toLowerCase();

        int patchedFiles = 0;
        int unchangedFiles = 0;
        int totalReplacements = 0;

        int maximumDepth
                = recursive
                        ? Integer.MAX_VALUE
                        : 1;

        try (Stream<Path> paths
                = Files.walk(
                        inputDirectory,
                        maximumDepth
                )) {

                    Path[] matchingFiles
                            = paths
                                    .filter(Files::isRegularFile)
                                    .filter(path
                                            -> hasExtension(
                                            path,
                                            normalizedExtension
                                    )
                                    )
                                    .toArray(Path[]::new);

                    for (Path matchingFile : matchingFiles) {
                        System.out.println(
                                "[SPANISH PATCH] Processing: "
                                + matchingFile
                        );
                        int replacements
                                = patchFile(
                                        matchingFile,
                                        matchingFile,
                                        createBackup
                                );

                        if (replacements > 0) {
                            patchedFiles++;
                            totalReplacements += replacements;

                            System.out.println(
                                    "["
                                    + fileTypeLabel
                                    + " PARCHEADO] "
                                    + matchingFile
                                    + " | reemplazos: "
                                    + replacements
                            );
                        } else {
                            unchangedFiles++;

                            System.out.println(
                                    "["
                                    + fileTypeLabel
                                    + " SIN CAMBIOS] "
                                    + matchingFile
                            );
                        }
                    }
                }

                return new DirectoryPatchResult(
                        patchedFiles,
                        unchangedFiles,
                        totalReplacements
                );
    }

    private static boolean hasExtension(
            Path path,
            String extension
    ) {
        if (path == null
                || path.getFileName() == null) {
            return false;
        }

        return path
                .getFileName()
                .toString()
                .toLowerCase()
                .endsWith(extension);
    }

    /**
     * Detecta el inicio del bloque de texto.
     *
     * Formato:
     *
     * uint16 count uint16 offsets[count] UTF-16LE text data
     *
     * Los offsets están expresados en unidades de 16 bits.
     */
    private static int findTextStartOffset(
            byte[] data
    ) {
        if (data == null
                || data.length < 4
                || (data.length & 1) != 0) {

            throw new IllegalArgumentException(
                    "El archivo no tiene una estructura UTF-16LE válida."
            );
        }

        int fileSizeInUnits
                = data.length / 2;

        int entryCount
                = readUnsignedShortLittleEndian(
                        data,
                        0
                );

        if (entryCount <= 0) {
            throw new IllegalArgumentException(
                    "La tabla de offsets indica cero entradas."
            );
        }

        /*
     * Deben existir:
     *
     * 1 uint16 para count
     * entryCount uint16 para los offsets
         */
        int headerSizeInUnits
                = entryCount + 1;

        if (headerSizeInUnits > fileSizeInUnits) {
            throw new IllegalArgumentException(
                    "La tabla de offsets se sale del archivo."
            );
        }

        int firstTextOffsetInUnits
                = readUnsignedShortLittleEndian(
                        data,
                        2
                );

        /*
     * En los archivos analizados el primer offset coincide
     * exactamente con count + 1.
         */
        if (firstTextOffsetInUnits
                != headerSizeInUnits) {

            throw new IllegalArgumentException(
                    "El primer offset no coincide con el final "
                    + "de la tabla. Esperado: "
                    + headerSizeInUnits
                    + ", encontrado: "
                    + firstTextOffsetInUnits
            );
        }

        validateOffsetTable(
                data,
                entryCount,
                fileSizeInUnits
        );

        return firstTextOffsetInUnits * 2;
    }

    private static void validateOffsetTable(
            byte[] data,
            int entryCount,
            int fileSizeInUnits
    ) {
        int previousOffset = -1;

        for (int index = 0;
                index < entryCount;
                index++) {

            /*
         * La tabla empieza en el byte 2,
         * inmediatamente después del count.
             */
            int position
                    = 2 + index * 2;

            int currentOffset
                    = readUnsignedShortLittleEndian(
                            data,
                            position
                    );

            if (currentOffset < 0
                    || currentOffset >= fileSizeInUnits) {

                throw new IllegalArgumentException(
                        "Offset inválido en la posición "
                        + index
                        + ": 0x"
                        + String.format(
                                "%04X",
                                currentOffset
                        )
                );
            }

            if (previousOffset >= 0
                    && currentOffset
                    <= previousOffset) {

                throw new IllegalArgumentException(
                        "La tabla de offsets no está ordenada. "
                        + "Entrada "
                        + index
                        + ": 0x"
                        + String.format(
                                "%04X",
                                currentOffset
                        )
                );
            }

            previousOffset = currentOffset;
        }
    }

    private static int readUnsignedShortLittleEndian(
            byte[] data,
            int offset
    ) {
        if (offset < 0
                || offset + 1 >= data.length) {

            throw new IllegalArgumentException(
                    "No se puede leer un uint16 en el offset: "
                    + offset
            );
        }

        return (data[offset] & 0xFF)
                | ((data[offset + 1] & 0xFF) << 8);
    }
}
