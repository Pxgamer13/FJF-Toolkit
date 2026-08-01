package Utils;

public final class FileTypeDetector {

    private static final int MIN_GAME_TEXT_SIZE = 8;
    private static final int MAX_REASONABLE_STRING_COUNT = 4096;

    private FileTypeDetector() {
        // Clase de utilidad.
    }

    /**
     * Detecta el tipo de archivo según su firma o estructura.
     */
    public static FileType detect(byte[] data) {
        if (data == null || data.length == 0) {
            return FileType.BIN;
        }

        /*
         * Primero se revisan formatos con firma inequívoca.
         */
        if (startsWith(data, 'F', 'J', 'F', 0x00)) {
            return FileType.FJF;
        }

        if (startsWith(data, 'C', 'M', 'P', 'S')) {
            return FileType.CMPS;
        }

        if (startsWith(data, 'T', 'I', 'M', '2')) {
            return FileType.TIM2;
        }

        if (startsWith(data, 'T', 'I', 'M', '3')) {
            return FileType.TIM3;
        }

        /*
         * Tabla de textos propia del juego.
         */
        if (isGameTextTable(data)) {
            return FileType.TEXT;
        }

        /*
         * Texto plano convencional, por si aparece más adelante.
         */
        if (looksLikePlainText(data)) {
            return FileType.TEXT;
        }

        return FileType.BIN;
    }

    /**
     * Detecta las tablas de texto usadas por el juego.
     *
     * Estructura observada:
     *
     * ushort cantidadTextos ushort offsetTexto0 ushort offsetTexto1 ... texto
     * UTF-16LE
     *
     * Los offsets están expresados en unidades de 16 bits, no en bytes.
     */
    private static boolean isGameTextTable(byte[] data) {
        if (data.length < MIN_GAME_TEXT_SIZE) {
            return false;
        }

        if ((data.length & 1) != 0) {
            return false;
        }

        int stringCount
                = readUnsignedShortLittleEndian(data, 0);

        if (stringCount <= 0
                || stringCount > MAX_REASONABLE_STRING_COUNT) {
            return false;
        }

        int headerSizeBytes
                = (stringCount + 1) * 2;

        if (headerSizeBytes > data.length) {
            return false;
        }

        int totalWordCount = data.length / 2;
        int previousOffset = -1;

        for (int i = 0; i < stringCount; i++) {
            int offsetPosition = 2 + i * 2;

            int textOffsetWords
                    = readUnsignedShortLittleEndian(
                            data,
                            offsetPosition
                    );

            /*
         * No puede apuntar dentro de la tabla.
             */
            if (textOffsetWords < stringCount + 1) {
                return false;
            }

            /*
         * No puede apuntar fuera del archivo.
             */
            if (textOffsetWords >= totalWordCount) {
                return false;
            }

            /*
         * Los offsets deben estar ordenados.
             */
            if (previousOffset >= 0
                    && textOffsetWords <= previousOffset) {
                return false;
            }

            previousOffset = textOffsetWords;
        }

        /*
     * En este formato, el primer texto empieza inmediatamente
     * después de la cantidad y la tabla de offsets.
         */
        int firstTextOffsetWords
                = readUnsignedShortLittleEndian(data, 2);

        if (firstTextOffsetWords != stringCount + 1) {
            return false;
        }

        /*
     * La estructura de la tabla ya es una señal muy fuerte.
     * Ahora revisamos globalmente que el contenido incluya
     * una cantidad razonable de caracteres visibles.
         */
        int payloadStartByte
                = firstTextOffsetWords * 2;

        return looksLikeGameTextPayload(
                data,
                payloadStartByte
        );
    }

    private static boolean looksLikeGameTextPayload(
            byte[] data,
            int startByte
    ) {
        int visibleCharacters = 0;
        int japaneseCharacters = 0;
        int latinCharacters = 0;
        int knownControlCodes = 0;
        int unknownValues = 0;

        for (int position = startByte;
                position + 1 < data.length;
                position += 2) {

            int codeUnit
                    = readUnsignedShortLittleEndian(
                            data,
                            position
                    );

            if (isKnownGameControlCode(codeUnit)) {
                knownControlCodes++;
                continue;
            }

            if (isJapaneseCharacter(codeUnit)) {
                japaneseCharacters++;
                visibleCharacters++;
                continue;
            }

            if (isLatinOrGeneralTextCharacter(codeUnit)) {
                latinCharacters++;
                visibleCharacters++;
                continue;
            }

            unknownValues++;
        }

        /*
     * Debe haber contenido textual real.
     *
     * Para archivos pequeños bastan cuatro caracteres.
     * Los archivos japoneses encontrados contienen muchos más.
         */
        if (visibleCharacters < 4) {
            return false;
        }

        /*
     * Si se detecta japonés inequívoco, se acepta.
         */
        if (japaneseCharacters >= 3) {
            return true;
        }

        /*
     * Para idiomas occidentales exigimos varios caracteres.
         */
        if (latinCharacters >= 6) {
            return true;
        }

        /*
     * Regla de respaldo para otros alfabetos:
     * debe haber más texto que valores desconocidos.
         */
        return visibleCharacters > unknownValues;
    }

    private static boolean isKnownGameControlCode(
            int codeUnit
    ) {
        /*
     * Terminadores y padding.
         */
        if (codeUnit == 0x0000
                || codeUnit == 0x00FF
                || codeUnit == 0xFFFF) {
            return true;
        }

        /*
     * Separadores comunes.
         */
        if (codeUnit == 0x0009
                || codeUnit == 0x000A
                || codeUnit == 0x000D) {
            return true;
        }

        /*
     * Controles pequeños utilizados por el juego.
         */
        if (codeUnit >= 0x0001
                && codeUnit <= 0x001F) {
            return true;
        }

        /*
     * Códigos observados en estas tablas, por ejemplo:
     *
     * C8 01 -> 0x01C8
     * 16 01 -> 0x0116
     *
     * No son texto, pero forman parte de las instrucciones
     * de visualización del juego.
         */
        if (codeUnit >= 0x0100
                && codeUnit <= 0x01FF) {
            return true;
        }

        return false;
    }

    private static boolean isJapaneseCharacter(
            int codeUnit
    ) {
        /*
     * Hiragana.
         */
        if (codeUnit >= 0x3040
                && codeUnit <= 0x309F) {
            return true;
        }

        /*
     * Katakana.
         */
        if (codeUnit >= 0x30A0
                && codeUnit <= 0x30FF) {
            return true;
        }

        /*
     * Extensiones fonéticas katakana.
         */
        if (codeUnit >= 0x31F0
                && codeUnit <= 0x31FF) {
            return true;
        }

        /*
     * Kanji.
         */
        if (codeUnit >= 0x3400
                && codeUnit <= 0x9FFF) {
            return true;
        }

        /*
     * Katakana de ancho medio y símbolos relacionados.
         */
        return codeUnit >= 0xFF61
                && codeUnit <= 0xFF9F;
    }

    private static boolean isLatinOrGeneralTextCharacter(
            int codeUnit
    ) {
        /*
     * ASCII visible.
         */
        if (codeUnit >= 0x0020
                && codeUnit <= 0x007E) {
            return true;
        }

        /*
     * Latín básico, acentos y extensiones.
         */
        if (codeUnit >= 0x00A0
                && codeUnit <= 0x024F) {
            return true;
        }

        /*
     * Puntuación general.
         */
        if (codeUnit >= 0x2000
                && codeUnit <= 0x206F) {
            return true;
        }

        /*
     * Flechas, operadores y símbolos.
         */
        if (codeUnit >= 0x2190
                && codeUnit <= 0x2BFF) {
            return true;
        }

        /*
     * Espacio ideográfico japonés.
         */
        if (codeUnit == 0x3000) {
            return true;
        }

        /*
     * Signos japoneses:
     * 、 。 「 」 〒 々, etc.
         */
        if (codeUnit >= 0x3001
                && codeUnit <= 0x303F) {
            return true;
        }

        /*
     * Letras, números y signos de ancho completo.
         */
        return codeUnit >= 0xFF01
                && codeUnit <= 0xFF60;
    }

    /**
     * Comprueba que un rango contenga texto UTF-16LE reconocible.
     *
     * Tolera:
     *
     * - terminadores 00 00; - separadores FF 00; - relleno final; - caracteres
     * latinos; - japonés; - símbolos comunes.
     */
    private static boolean isPlausibleTextCharacter(
            int codeUnit
    ) {
        /*
         * Espacios, letras, números y signos ASCII.
         */
        if (codeUnit >= 0x0020
                && codeUnit <= 0x007E) {
            return true;
        }

        /*
         * Caracteres latinos acentuados.
         */
        if (codeUnit >= 0x00A0
                && codeUnit <= 0x024F) {
            return true;
        }

        /*
         * Símbolos y puntuación general.
         */
        if (codeUnit >= 0x2000
                && codeUnit <= 0x206F) {
            return true;
        }

        /*
         * Símbolos técnicos y flechas.
         */
        if (codeUnit >= 0x2190
                && codeUnit <= 0x2BFF) {
            return true;
        }

        /*
         * Hiragana.
         */
        if (codeUnit >= 0x3040
                && codeUnit <= 0x309F) {
            return true;
        }

        /*
         * Katakana.
         */
        if (codeUnit >= 0x30A0
                && codeUnit <= 0x30FF) {
            return true;
        }

        /*
         * Caracteres CJK.
         */
        if (codeUnit >= 0x3400
                && codeUnit <= 0x9FFF) {
            return true;
        }

        /*
         * Caracteres de ancho completo.
         */
        return codeUnit >= 0xFF00
                && codeUnit <= 0xFFEF;
    }

    /**
     * Detector conservador para texto ASCII o UTF-8 plano.
     */
    private static boolean looksLikePlainText(byte[] data) {
        if (data.length < 8) {
            return false;
        }

        int analysisLength
                = Math.min(data.length, 2048);

        int printableCount = 0;
        int whitespaceCount = 0;
        int nullCount = 0;
        int invalidControlCount = 0;

        for (int i = 0; i < analysisLength; i++) {
            int value = data[i] & 0xFF;

            if (value == 0) {
                nullCount++;
                continue;
            }

            if (value == '\r'
                    || value == '\n'
                    || value == '\t') {
                whitespaceCount++;
                continue;
            }

            if (value >= 0x20 && value <= 0x7E) {
                printableCount++;
                continue;
            }

            if (value < 0x20) {
                invalidControlCount++;
            }
        }

        /*
         * El texto UTF-16 contiene demasiados ceros, así que no debe
         * entrar por esta regla.
         */
        if (nullCount > analysisLength * 0.05) {
            return false;
        }

        int validCount
                = printableCount + whitespaceCount;

        double validRatio
                = (double) validCount / analysisLength;

        double invalidRatio
                = (double) invalidControlCount
                / analysisLength;

        return validRatio >= 0.80
                && invalidRatio <= 0.02;
    }

    private static int readUnsignedShortLittleEndian(
            byte[] data,
            int offset
    ) {
        return (data[offset] & 0xFF)
                | ((data[offset + 1] & 0xFF) << 8);
    }

    private static boolean startsWith(
            byte[] data,
            int first,
            int second,
            int third,
            int fourth
    ) {
        return data.length >= 4
                && (data[0] & 0xFF) == first
                && (data[1] & 0xFF) == second
                && (data[2] & 0xFF) == third
                && (data[3] & 0xFF) == fourth;
    }
}
