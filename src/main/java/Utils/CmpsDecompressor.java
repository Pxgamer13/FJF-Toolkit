/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package Utils;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;

public final class CmpsDecompressor {

    private static final int HEADER_SIZE = 0x10;
    private static final int WINDOW_SIZE = 4096;
    private static final int LOOKAHEAD_SIZE = 18;
    private static final int WINDOW_MASK = WINDOW_SIZE - 1; // 0xFFF

    private CmpsDecompressor() {
        // Clase de utilidad
    }

    /**
     * Descomprime un archivo CMPS de Saint Seiya Sanctuary para PS2.
     *
     * @param compressedData archivo CMPS completo, incluyendo su cabecera.
     * @return contenido descomprimido.
     * @throws IllegalArgumentException si el archivo no es válido o está
     * truncado.
     */
    public static byte[] decompress(byte[] compressedData) {
        validateHeader(compressedData);

        int version = readIntLittleEndian(compressedData, 0x04);
        int decompressedSize = readIntLittleEndian(compressedData, 0x08);

        if (version != 1) {
            throw new IllegalArgumentException(
                    "Versión CMPS no soportada: " + version
            );
        }

        if (decompressedSize < 0) {
            throw new IllegalArgumentException(
                    "El tamaño descomprimido de la cabecera no es válido."
            );
        }

        byte[] output = new byte[decompressedSize];

        /*
         * El diccionario inicia completamente lleno de 0x00,
         * igual que byte[] en Java.
         */
        byte[] dictionary = new byte[WINDOW_SIZE];

        int sourcePosition = HEADER_SIZE;
        int outputPosition = 0;

        /*
         * Posición inicial del diccionario:
         * 4096 - 18 = 4078 = 0xFEE.
         */
        int dictionaryPosition = WINDOW_SIZE - LOOKAHEAD_SIZE;

        while (outputPosition < decompressedSize) {
            ensureAvailable(
                    compressedData,
                    sourcePosition,
                    1,
                    "No se pudo leer el byte de flags"
            );

            /*
             * Convertimos a entero sin signo porque byte en Java
             * tiene valores entre -128 y 127.
             */
            int flags = compressedData[sourcePosition++] & 0xFF;

            /*
             * Los bits se procesan desde el menos significativo:
             * bit 0, bit 1, ..., bit 7.
             */
            for (int bit = 0; bit < 8 && outputPosition < decompressedSize; bit++) {
                boolean isLiteral = (flags & (1 << bit)) != 0;

                if (isLiteral) {
                    ensureAvailable(
                            compressedData,
                            sourcePosition,
                            1,
                            "Literal incompleto"
                    );

                    byte value = compressedData[sourcePosition++];

                    output[outputPosition++] = value;
                    dictionary[dictionaryPosition] = value;

                    dictionaryPosition
                            = (dictionaryPosition + 1) & WINDOW_MASK;

                } else {
                    ensureAvailable(
                            compressedData,
                            sourcePosition,
                            2,
                            "Referencia LZSS incompleta"
                    );

                    int firstByte
                            = compressedData[sourcePosition++] & 0xFF;

                    int secondByte
                            = compressedData[sourcePosition++] & 0xFF;

                    /*
                     * Offset de 12 bits:
                     *
                     * firstByte contiene los 8 bits inferiores.
                     * El nibble superior de secondByte contiene
                     * los 4 bits superiores.
                     */
                    int referencePosition
                            = firstByte | ((secondByte & 0xF0) << 4);

                    /*
                     * El nibble inferior almacena longitud - 3.
                     * Por eso las longitudes posibles son de 3 a 18.
                     */
                    int length = (secondByte & 0x0F) + 3;

                    for (int i = 0;
                            i < length && outputPosition < decompressedSize;
                            i++) {

                        byte value = dictionary[referencePosition];

                        referencePosition
                                = (referencePosition + 1) & WINDOW_MASK;

                        output[outputPosition++] = value;
                        dictionary[dictionaryPosition] = value;

                        dictionaryPosition
                                = (dictionaryPosition + 1) & WINDOW_MASK;
                    }
                }
            }
        }

        return output;
    }

    private static void validateHeader(byte[] data) {
        if (data == null) {
            throw new IllegalArgumentException(
                    "El array comprimido no puede ser null."
            );
        }

        if (data.length < HEADER_SIZE) {
            throw new IllegalArgumentException(
                    "El archivo es demasiado pequeño para contener una cabecera CMPS."
            );
        }

        if (data[0] != 'C'
                || data[1] != 'M'
                || data[2] != 'P'
                || data[3] != 'S') {

            throw new IllegalArgumentException(
                    "El archivo no tiene una cabecera CMPS válida."
            );
        }
    }

    private static int readIntLittleEndian(byte[] data, int offset) {
        return ByteBuffer
                .wrap(data, offset, Integer.BYTES)
                .order(ByteOrder.LITTLE_ENDIAN)
                .getInt();
    }

    private static void ensureAvailable(
            byte[] data,
            int position,
            int requiredBytes,
            String message
    ) {
        if (position < 0
                || requiredBytes < 0
                || position > data.length - requiredBytes) {

            throw new IllegalArgumentException(
                    message + " en la posición 0x"
                    + Integer.toHexString(position).toUpperCase()
                    + ". El archivo parece truncado o corrupto."
            );
        }
    }
}
