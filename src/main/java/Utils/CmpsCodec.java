/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package Utils;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public final class CmpsCodec {

    private static final int HEADER_SIZE = 0x10;
    private static final int WINDOW_SIZE = 4096;
    private static final int LOOKAHEAD_SIZE = 18;
    private static final int MIN_MATCH_SIZE = 3;
    private static final int WINDOW_MASK = WINDOW_SIZE - 1; // 0xFFF

    private CmpsCodec() {
        // Clase de utilidad
    }

    /**
     * Comprime datos utilizando el formato CMPS/LZSS de Saint Seiya Sanctuary
     * para PS2.
     *
     * @param decompressedData bytes originales sin comprimir.
     * @return archivo CMPS completo, incluyendo la cabecera.
     */
    public static byte[] compress(byte[] decompressedData) {
        if (decompressedData == null) {
            throw new IllegalArgumentException(
                    "El array de entrada no puede ser null."
            );
        }

        ByteArrayOutputStream compressedStream
                = new ByteArrayOutputStream();

        /*
         * Diccionario inicializado completamente con 0x00.
         */
        byte[] dictionary = new byte[WINDOW_SIZE];

        /*
         * Misma posición inicial utilizada por el descompresor.
         */
        int dictionaryWritePosition
                = WINDOW_SIZE - LOOKAHEAD_SIZE; // 0xFEE

        int inputPosition = 0;

        while (inputPosition < decompressedData.length) {
            /*
             * Cada grupo empieza con un byte de flags.
             *
             * Como todavía no conocemos los bits, primero comprimimos
             * los ocho elementos en un bloque temporal.
             */
            ByteArrayOutputStream groupStream
                    = new ByteArrayOutputStream();

            int flags = 0;

            for (int bit = 0;
                    bit < 8 && inputPosition < decompressedData.length;
                    bit++) {

                Match match = findBestMatch(
                        decompressedData,
                        inputPosition,
                        dictionary,
                        dictionaryWritePosition
                );

                if (match.length >= MIN_MATCH_SIZE) {
                    /*
                     * Bit 0: referencia LZSS.
                     *
                     * El offset tiene 12 bits:
                     *
                     * byte 1:
                     *   bits 0-7 del offset.
                     *
                     * byte 2:
                     *   nibble superior = bits 8-11 del offset.
                     *   nibble inferior = longitud - 3.
                     */
                    int firstByte = match.offset & 0xFF;

                    int secondByte
                            = ((match.offset >> 4) & 0xF0)
                            | ((match.length - 3) & 0x0F);

                    groupStream.write(firstByte);
                    groupStream.write(secondByte);

                    /*
                     * Actualizamos el diccionario exactamente como lo
                     * hará el descompresor al producir los bytes.
                     */
                    for (int i = 0; i < match.length; i++) {
                        byte value
                                = decompressedData[inputPosition + i];

                        dictionary[dictionaryWritePosition] = value;

                        dictionaryWritePosition
                                = (dictionaryWritePosition + 1)
                                & WINDOW_MASK;
                    }

                    inputPosition += match.length;

                } else {
                    /*
                     * Bit 1: byte literal.
                     */
                    flags |= 1 << bit;

                    byte value = decompressedData[inputPosition];

                    groupStream.write(value & 0xFF);

                    dictionary[dictionaryWritePosition] = value;

                    dictionaryWritePosition
                            = (dictionaryWritePosition + 1)
                            & WINDOW_MASK;

                    inputPosition++;
                }
            }

            compressedStream.write(flags);
            compressedStream.writeBytes(groupStream.toByteArray());
        }

        byte[] compressedBody = compressedStream.toByteArray();

        /*
         * Cabecera CMPS:
         *
         * 0x00: "CMPS"
         * 0x04: versión 1
         * 0x08: tamaño descomprimido
         * 0x0C: reservado
         */
        ByteBuffer header = ByteBuffer
                .allocate(HEADER_SIZE)
                .order(ByteOrder.LITTLE_ENDIAN);

        header.put((byte) 'C');
        header.put((byte) 'M');
        header.put((byte) 'P');
        header.put((byte) 'S');

        header.putInt(1);
        header.putInt(decompressedData.length);
        header.putInt(0);

        byte[] result
                = new byte[HEADER_SIZE + compressedBody.length];

        System.arraycopy(
                header.array(),
                0,
                result,
                0,
                HEADER_SIZE
        );

        System.arraycopy(
                compressedBody,
                0,
                result,
                HEADER_SIZE,
                compressedBody.length
        );

        return alignTo16Bytes(result);
    }

    /**
     * Busca la coincidencia más larga dentro del diccionario LZSS.
     *
     * También considera referencias solapadas, donde el descompresor puede leer
     * bytes que acaba de escribir durante la misma copia.
     */
    private static Match findBestMatch(
            byte[] input,
            int inputPosition,
            byte[] dictionary,
            int dictionaryWritePosition
    ) {
        int maximumLength = Math.min(
                LOOKAHEAD_SIZE,
                input.length - inputPosition
        );

        if (maximumLength < MIN_MATCH_SIZE) {
            return Match.NONE;
        }

        int bestOffset = 0;
        int bestLength = 0;

        /*
         * Evaluamos las 4096 posiciones posibles del diccionario.
         */
        for (int candidateOffset = 0;
                candidateOffset < WINDOW_SIZE;
                candidateOffset++) {

            int length = calculateMatchLength(
                    input,
                    inputPosition,
                    maximumLength,
                    dictionary,
                    dictionaryWritePosition,
                    candidateOffset
            );

            if (length > bestLength) {
                bestLength = length;
                bestOffset = candidateOffset;

                /*
                 * No puede existir una coincidencia mejor que la
                 * longitud máxima permitida.
                 */
                if (bestLength == maximumLength) {
                    break;
                }
            }
        }

        if (bestLength < MIN_MATCH_SIZE) {
            return Match.NONE;
        }

        return new Match(bestOffset, bestLength);
    }

    /**
     * Calcula cuántos bytes coincidirían al utilizar una referencia desde
     * candidateOffset.
     *
     * Se simula el comportamiento del descompresor para soportar referencias
     * que se solapan con la zona que se está escribiendo.
     */
    private static int calculateMatchLength(
            byte[] input,
            int inputPosition,
            int maximumLength,
            byte[] dictionary,
            int dictionaryWritePosition,
            int candidateOffset
    ) {
        int length = 0;

        while (length < maximumLength) {
            int readPosition
                    = (candidateOffset + length) & WINDOW_MASK;

            byte candidateValue = readSimulatedDictionaryByte(
                    input,
                    inputPosition,
                    dictionary,
                    dictionaryWritePosition,
                    readPosition,
                    length
            );

            byte expectedValue
                    = input[inputPosition + length];

            if (candidateValue != expectedValue) {
                break;
            }

            length++;
        }

        return length;
    }

    /**
     * Lee un byte del diccionario teniendo en cuenta los bytes que habrían sido
     * escritos previamente durante la referencia actual.
     */
    private static byte readSimulatedDictionaryByte(
            byte[] input,
            int inputPosition,
            byte[] dictionary,
            int dictionaryWritePosition,
            int readPosition,
            int bytesAlreadyCopied
    ) {
        /*
         * Durante una copia, el descompresor escribe:
         *
         * dictionaryWritePosition
         * dictionaryWritePosition + 1
         * dictionaryWritePosition + 2
         * ...
         *
         * Si la posición que se va a leer ya fue sobrescrita dentro
         * de esta misma referencia, debemos devolver el byte nuevo.
         */
        for (int copiedIndex = bytesAlreadyCopied - 1;
                copiedIndex >= 0;
                copiedIndex--) {

            int writtenPosition
                    = (dictionaryWritePosition + copiedIndex)
                    & WINDOW_MASK;

            if (writtenPosition == readPosition) {
                return input[inputPosition + copiedIndex];
            }
        }

        return dictionary[readPosition];
    }

    private static final class Match {

        private static final Match NONE = new Match(0, 0);

        private final int offset;
        private final int length;

        private Match(int offset, int length) {
            this.offset = offset;
            this.length = length;
        }
    }

    private static byte[] alignTo16Bytes(byte[] data) {
        int alignedSize = (data.length + 15) & ~15;

        if (alignedSize == data.length) {
            return data;
        }

        return java.util.Arrays.copyOf(data, alignedSize);
    }
}
