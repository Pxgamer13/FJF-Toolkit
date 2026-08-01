/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */
package com.px.fjextractor;

import Utils.CmpsCodec;
import Utils.CmpsDecompressor;
import Utils.FileProcessor;
import Utils.FjfExtractor;
import Utils.FjfRebuilder;
import Utils.GameTextCodec;
import Utils.GameTextDocument;
import Utils.SmartFileProcessor;
import Utils.SpanishTextPatcher;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;

/**
 *
 * @author Usuario
 */
public class FJExtractor {

    public static void main(String[] args) throws IOException {

        /*
        Path inputPath = Path.of("D:\\SAINTSEIYAUNDUB\\Nueva carpeta\\title_a_sp_recompressed.tpl");
        Path outputPath = Path.of("D:\\SAINTSEIYAUNDUB\\Nueva carpeta\\title_a_sp_redecompressed.tpl");

        byte[] compressedData = Files.readAllBytes(inputPath);

        byte[] decompressedData
                = CmpsDecompressor.decompress(compressedData);

        Files.write(outputPath, decompressedData);

        System.out.println(
                "Archivo descomprimido: "
                + decompressedData.length
                + " bytes"
        );
         
        
         */
        //comprimir
        /*
        Path inputPath = Path.of("D:\\SAINTSEIYAUNDUB\\Nueva carpeta\\title_a_sp_redecompressed.tpl");
        Path outputPath = Path.of("D:\\SAINTSEIYAUNDUB\\Nueva carpeta\\title_a_sp_insert.tpl");

        byte[] decompressedData
                = Files.readAllBytes(inputPath);

        byte[] compressedData
                = CmpsCodec.compress(decompressedData);

        Files.write(outputPath, compressedData);

        System.out.println(
                "Tamaño original: "
                + decompressedData.length
                + " bytes"
        );

        System.out.println(
                "Tamaño comprimido: "
                + compressedData.length
                + " bytes"
        );

         */
        //extractor
        /*
        try {
            Path inputPath
                    = Path.of("D:\\SAINTSEIYAUNDUB\\Nueva carpeta\\storymode.bin");

            FileProcessor.ProcessingResult result
                    = FileProcessor.process(inputPath);

            switch (result.getProcessingType()) {

                case FJF_EXTRACTED:
                    showExtractionResult(result);
                    break;

                case FILE_DECOMPRESSED:
                    showDecompressionResult(result);
                    break;

                case UNSUPPORTED:
                    showUnsupportedResult(result);
                    break;

                default:
                    throw new IllegalStateException(
                            "Resultado de procesamiento desconocido."
                    );
            }

        } catch (Exception exception) {
            System.err.println(
                    "Error procesando el archivo:"
            );

            System.err.println(
                    exception.getMessage()
            );

            exception.printStackTrace();
        }*/
 /*
        
        try {
       

            Path metadataPath
                    = Path.of("D:\\SAINTSEIYAUNDUB\\Nueva carpeta\\storymode\\type.hep");

            FjfRebuilder.RebuildResult result
                    = FjfRebuilder.rebuild(metadataPath);

            System.out.println(
                    "Reconstrucción completada."
            );

            System.out.println(
                    "Archivo generado: "
                    + result.getOutputPath()
            );

            System.out.println(
                    "Cantidad de archivos: "
                    + result.getFileCount()
            );

            System.out.println(
                    "Flag de tipos 0x40: "
                    + result.hasFileTypes()
            );

            System.out.println(
                    "Compresión CMPS aplicada: "
                    + result.isCompressionUsed()
            );

            System.out.println(
                    "Tamaño FJF: "
                    + result.getUncompressedSize()
            );

            System.out.println(
                    "Tamaño final: "
                    + result.getFinalSize()
            );

        } catch (Exception exception) {
            System.err.println(
                    "Error reconstruyendo el archivo:"
            );

            exception.printStackTrace();
        }
         */
        //Generico
        /*
        try {
            Path inputPath
                    = Path.of("D:\\SAINTSEIYAUNDUB\\Nueva carpeta\\skilllist00\\type.hep");

            SmartFileProcessor.SmartProcessingResult result
                    = SmartFileProcessor.process(inputPath);

            switch (result.getOperationType()) {

                case EXTRACTION:
                    showExtractionResult(
                            result.getExtractionResult()
                    );
                    break;

                case REBUILD:
                    showRebuildResult(
                            result.getRebuildResult()
                    );
                    break;

                default:
                    throw new IllegalStateException(
                            "Operación desconocida."
                    );
            }

        } catch (Exception exception) {
            System.err.println(
                    "Error procesando el archivo:"
            );

            System.err.println(
                    exception.getMessage()
            );

            exception.printStackTrace();
        }¨*/
        //PATCH DIRECTORY
        /*
        SpanishTextPatcher.DirectoryPatchResult result
                = SpanishTextPatcher.patchBinDirectory(
                        Path.of(
                                "D:\\SAINTSEIYAUNDUB\\LOCALIZAR\\PARCHEAR"
                        ),
                        true,
                        false
                );

        System.exit(0);
         */
        FJExtractorFrame.applyLookAndFeel();

        try {
            UIManager.setLookAndFeel(
                    UIManager.getSystemLookAndFeelClassName()
            );
        } catch (ClassNotFoundException ex) {
            System.getLogger(FJExtractor.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
        } catch (InstantiationException ex) {
            System.getLogger(FJExtractor.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
        } catch (IllegalAccessException ex) {
            System.getLogger(FJExtractor.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
        } catch (UnsupportedLookAndFeelException ex) {
            System.getLogger(FJExtractor.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
        }

        SwingUtilities.invokeLater(
                () -> {
                    FJExtractorFrame frame
                    = new FJExtractorFrame();

                    frame.setVisible(true);
                }
        );

    }

    private static void showRebuildResult(
            FjfRebuilder.RebuildResult result
    ) {
        System.out.println(
                "Reconstrucción completada."
        );

        System.out.println(
                "Archivo generado: "
                + result.getOutputPath()
        );

        System.out.println(
                "Cantidad de archivos: "
                + result.getFileCount()
        );

        System.out.println(
                "Flag 0x40 utilizada: "
                + result.hasFileTypes()
        );

        System.out.println(
                "Compresión CMPS aplicada: "
                + result.isCompressionUsed()
        );

        System.out.println(
                "Tamaño FJF: "
                + result.getUncompressedSize()
        );

        System.out.println(
                "Tamaño final: "
                + result.getFinalSize()
        );
    }

    private static void showExtractionResult(
            FileProcessor.ProcessingResult result
    ) {
        FjfExtractor.ExtractionResult extraction
                = result.getExtractionResult();

        System.out.println(
                "FJF extraído correctamente."
        );

        System.out.println(
                "Descompresión utilizada: "
                + result.isDecompressionUsed()
        );

        System.out.println(
                "Carpeta de salida: "
                + extraction.getOutputDirectory()
        );

        System.out.println(
                "Cantidad de archivos: "
                + extraction.getFileCount()
        );

        System.out.println(
                "Archivo HEP: "
                + extraction.getMetadataPath()
        );
    }

    private static void showDecompressionResult(
            FileProcessor.ProcessingResult result
    ) {
        System.out.println(
                "CMPS descomprimido correctamente."
        );

        System.out.println(
                "Tipo interno detectado: "
                + result.getDetectedType()
        );

        System.out.println(
                "Archivo generado: "
                + result.getOutputPath()
        );
    }

    private static void showUnsupportedResult(
            FileProcessor.ProcessingResult result
    ) {
        System.out.println(
                "El archivo no es CMPS ni FJF."
        );

        System.out.println(
                "Tipo detectado: "
                + result.getDetectedType()
        );

        System.out.println(
                "No se realizó ninguna extracción."
        );
    }
}
