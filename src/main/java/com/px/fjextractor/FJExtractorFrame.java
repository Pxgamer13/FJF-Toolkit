package com.px.fjextractor;

import Utils.AppIcons;
import Utils.CmpsCodec;
import Utils.CmpsDecompressor;
import Utils.FileProcessor;
import Utils.FjfExtractor;
import Utils.FjfRebuilder;
import Utils.SmartFileProcessor;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.datatransfer.DataFlavor;
import java.awt.dnd.DnDConstants;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.prefs.Preferences;
import javax.swing.JCheckBox;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.TransferHandler;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import Utils.GameElfBufferPatcher;
import Utils.GameTextCodec;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;

public final class FJExtractorFrame extends JFrame {

    private static final String APP_VERSION = "1.1";

    private static final String APP_AUTHOR = "Pxgamer13";

    private static final String APP_SPECIAL_THANKS = "HiroTex";

    private static final String WINDOW_TITLE
            = "FJF Toolkit";

    private static final String LAST_DIRECTORY_KEY
            = "lastDirectory";

    private static final Preferences PREFERENCES
            = Preferences.userNodeForPackage(
                    FJExtractorFrame.class
            );

    private static final DateTimeFormatter TIME_FORMAT
            = DateTimeFormatter.ofPattern("HH:mm:ss");

    private static final DecimalFormat SIZE_FORMAT
            = new DecimalFormat("#,##0");

    private final Color backgroundColor
            = new Color(244, 246, 250);

    private final Color cardColor
            = Color.WHITE;

    private final Color primaryColor
            = new Color(55, 91, 210);

    private final Color primaryHoverColor
            = new Color(43, 73, 177);

    private final Color textColor
            = new Color(36, 41, 50);

    private final Color secondaryTextColor
            = new Color(105, 113, 128);

    private final Color borderColor
            = new Color(216, 221, 230);

    private final Color successColor
            = new Color(31, 145, 83);

    private JButton compressButton;
    private JButton decompressButton;
    private JButton extractButton;
    private JButton rebuildButton;
    private JButton gameTextEditorButton;
    private JButton gameElfBufferPatchButton;
    private JCheckBox applySpanishPatchCheckBox;

    private JLabel dropTitleLabel;
    private JLabel dropDescriptionLabel;
    private JPanel dropPanel;

    private JTextArea activityArea;
    private JProgressBar progressBar;
    private JLabel statusLabel;

    private boolean busy;

    public FJExtractorFrame() {
        configureWindow();
        createMenuBar();
        createInterface();
        configureDragAndDrop();
        AppIcons.apply(this);
    }

    private void createMenuBar() {

        JMenuBar menuBar = new JMenuBar();

        JMenu helpMenu = new JMenu("Help");

        JMenuItem aboutItem = new JMenuItem("About...");

        aboutItem.addActionListener(
                event -> showAboutDialog()
        );

        helpMenu.add(aboutItem);

        menuBar.add(helpMenu);

        setJMenuBar(menuBar);
    }

    private void showAboutDialog() {

        String message
                = "<html>"
                + "<div style='width:340px;'>"
                + "<h2>FJF Toolkit</h2>"
                + "<b>Version:</b> "
                + APP_VERSION
                + "<br><br>"
                + "Developed by <b>"
                + APP_AUTHOR
                + "</b>"
                + "<br><br>"
                + "<b>Special thanks</b><br>"
                + APP_SPECIAL_THANKS
                + "<br><br><hr>"
                + "<center>"
                + "Saint Seiya Sanctuary Modding Toolkit"
                + "</center>"
                + "</div>"
                + "</html>";

        JOptionPane.showMessageDialog(
                this,
                message,
                "About FJF Toolkit",
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    private void configureWindow() {
        setTitle(WINDOW_TITLE);

        setDefaultCloseOperation(
                JFrame.EXIT_ON_CLOSE
        );

        setMinimumSize(
                new Dimension(
                        760,
                        700
                )
        );

        /*
 * No fijamos aquí un preferred size rígido.
 * pack() calculará el tamaño usando todos los paneles,
 * incluyendo la altura solicitada por Activity.
         */
        setLocationByPlatform(true);
    }

    private void createInterface() {
        JPanel rootPanel
                = new JPanel(new BorderLayout(0, 20));

        rootPanel.setBackground(backgroundColor);

        rootPanel.setBorder(
                new EmptyBorder(
                        24,
                        28,
                        24,
                        28
                )
        );

        rootPanel.add(
                createHeaderPanel(),
                BorderLayout.NORTH
        );

        rootPanel.add(
                createMainPanel(),
                BorderLayout.CENTER
        );

        rootPanel.add(
                createFooterPanel(),
                BorderLayout.SOUTH
        );

        setContentPane(rootPanel);

        pack();

        int calculatedHeight
                = Math.max(
                        getHeight(),
                        735
                );

        setSize(
                820,
                calculatedHeight
        );

        setLocationRelativeTo(null);
    }

    private JPanel createHeaderPanel() {
        JPanel panel
                = new JPanel(new BorderLayout(0, 6));

        panel.setOpaque(false);

        JLabel titleLabel
                = new JLabel("FJF Toolkit");

        titleLabel.setFont(
                new Font(
                        Font.SANS_SERIF,
                        Font.BOLD,
                        28
                )
        );

        titleLabel.setForeground(textColor);

        JLabel subtitleLabel
                = new JLabel(
                        "Compress, decompress, extract and rebuild game files."
                );

        subtitleLabel.setFont(
                new Font(
                        Font.SANS_SERIF,
                        Font.PLAIN,
                        14
                )
        );

        subtitleLabel.setForeground(
                secondaryTextColor
        );

        panel.add(
                titleLabel,
                BorderLayout.NORTH
        );

        panel.add(
                subtitleLabel,
                BorderLayout.CENTER
        );

        return panel;
    }

    private JPanel createMainPanel() {
        JPanel mainPanel
                = new JPanel(new BorderLayout(0, 18));

        mainPanel.setOpaque(false);

        mainPanel.add(
                createActionsSection(),
                BorderLayout.NORTH
        );

        mainPanel.add(
                createDropAndLogPanel(),
                BorderLayout.CENTER
        );

        return mainPanel;
    }

    private JPanel createActionsSection() {
        JPanel section
                = new JPanel(new BorderLayout(0, 10));

        section.setOpaque(false);

        section.add(
                createActionCards(),
                BorderLayout.CENTER
        );

        section.add(
                createRebuildOptionsPanel(),
                BorderLayout.SOUTH
        );

        return section;
    }

    private JPanel createRebuildOptionsPanel() {
        JPanel panel
                = new JPanel(new FlowLayout(
                        FlowLayout.LEFT,
                        0,
                        0
                ));

        panel.setOpaque(false);

        applySpanishPatchCheckBox
                = new JCheckBox(
                        "Apply Spanish character patch before rebuild"
                );

        applySpanishPatchCheckBox.setOpaque(false);

        applySpanishPatchCheckBox.setFont(
                new Font(
                        Font.SANS_SERIF,
                        Font.PLAIN,
                        12
                )
        );

        applySpanishPatchCheckBox.setForeground(
                textColor
        );

        applySpanishPatchCheckBox.setToolTipText(
                "Replaces accented Spanish characters, Q and q "
                + "with the Japanese placeholder characters "
                + "used by the patched FONT."
        );

        panel.add(
                applySpanishPatchCheckBox
        );

        return panel;
    }

    private JPanel createActionCards() {
        JPanel actionsPanel
                = new JPanel(new GridLayout(0, 2, 14, 14));

        actionsPanel.setOpaque(false);

        compressButton
                = createActionButton(
                        "Compress File",
                        "Create a CMPS-compressed version of any file."
                );

        compressButton.addActionListener(
                event -> chooseFileForCompression()
        );

        decompressButton
                = createActionButton(
                        "Decompress File",
                        "Decompress a .bin, .tpl or .cmps file."
                );

        decompressButton.addActionListener(
                event -> chooseFileForDecompression()
        );

        extractButton
                = createActionButton(
                        "Extract FJF File",
                        "Extract a .bin, .fjf or .fje container."
                );

        extractButton.addActionListener(
                event -> chooseFileForExtraction()
        );

        rebuildButton
                = createActionButton(
                        "Rebuild File",
                        "Select type.hep and rebuild the complete structure."
                );

        rebuildButton.addActionListener(
                event -> chooseMetadataForRebuild()
        );

        gameTextEditorButton
                = createActionButton(
                        "Open Game Text",
                        "Open and edit a structured .txt or .bin subtitle file."
                );

        gameTextEditorButton.addActionListener(
                event -> chooseGameTextFile()
        );

        gameElfBufferPatchButton
                = createActionButton(
                        "Patch Game ELF Buffer",
                        "Update the ELF buffer table using AFSDATA.AFS."
                );

        gameElfBufferPatchButton.addActionListener(
                event -> chooseElfForBufferPatch()
        );

        actionsPanel.add(compressButton);
        actionsPanel.add(decompressButton);
        actionsPanel.add(extractButton);
        actionsPanel.add(rebuildButton);
        actionsPanel.add(gameTextEditorButton);
        actionsPanel.add(gameElfBufferPatchButton);

        return actionsPanel;
    }

    private void chooseElfForBufferPatch() {
        JFileChooser chooser
                = createFileChooser(
                        "Select the game ELF to patch"
                );

        chooser.setAcceptAllFileFilterUsed(true);

        if (chooser.showOpenDialog(this)
                != JFileChooser.APPROVE_OPTION) {

            return;
        }

        Path elfPath
                = chooser
                        .getSelectedFile()
                        .toPath()
                        .toAbsolutePath()
                        .normalize();

        rememberDirectory(elfPath);

        Path afsPath
                = locateAfsDataAutomatically(
                        elfPath
                );

        if (afsPath == null) {
            afsPath
                    = chooseAfsDataManually(
                            elfPath
                    );

            if (afsPath == null) {
                return;
            }
        }

        patchGameElfBuffers(
                elfPath,
                afsPath
        );
    }

    private void patchGameElfBuffers(
            Path elfPath,
            Path afsPath
    ) {
        runBackgroundTask(
                "Patching ELF buffer table",
                () -> {
                    GameElfBufferPatcher.PatchResult result
                    = GameElfBufferPatcher.patch(
                            elfPath,
                            afsPath
                    );

                    String details
                    = "ELF patched in place: "
                    + result.getOutputPath()
                    + "\n"
                    + "AFS: "
                    + afsPath
                    + "\n"
                    + "AFS files: "
                    + result.getFileCount()
                    + "\n"
                    + "Buffer entries changed: "
                    + result.getChangedEntries()
                    + "\n"
                    + "Buffer entries unchanged: "
                    + result.getUnchangedEntries()
                    + "\n"
                    + "Largest buffer: "
                    + result.getMaximumSectorCount()
                    + " sectors ("
                    + formatBytes(
                            (long) result
                                    .getMaximumSectorCount()
                            * 2048L
                    )
                    + ")"
                    + "\n"
                    + "Total reserved AFS space: "
                    + formatBytes(
                            result.getTotalReservedBytes()
                    );

                    return OperationResult.success(
                            "The original game ELF was patched successfully.",
                            result.getOutputPath(),
                            details
                    );
                }
        );
    }

    private Path locateAfsDataAutomatically(
            Path elfPath
    ) {
        Path elfDirectory
                = elfPath.getParent();

        if (elfDirectory == null) {
            return null;
        }

        /*
     * Ubicación esperada:
     *
     * <directorio del ELF>/DATA/AFSDATA.AFS
         */
        Path expectedPath
                = elfDirectory
                        .resolve("DATA")
                        .resolve("AFSDATA.AFS");

        if (Files.isRegularFile(expectedPath)) {
            appendActivity(
                    "AFSDATA.AFS found automatically: "
                    + expectedPath
            );

            return expectedPath;
        }

        /*
     * Compatibilidad con sistemas case-sensitive:
     * busca DATA y AFSDATA.AFS ignorando mayúsculas.
         */
        Path dataDirectory
                = findChildIgnoringCase(
                        elfDirectory,
                        "DATA",
                        true
                );

        if (dataDirectory == null) {
            return null;
        }

        return findChildIgnoringCase(
                dataDirectory,
                "AFSDATA.AFS",
                false
        );
    }

    private Path findChildIgnoringCase(
            Path parent,
            String expectedName,
            boolean directory
    ) {
        if (parent == null
                || !Files.isDirectory(parent)) {

            return null;
        }

        try (java.util.stream.Stream<Path> stream
                = Files.list(parent)) {

            return stream
                    .filter(path -> path
                    .getFileName()
                    .toString()
                    .equalsIgnoreCase(
                            expectedName
                    ))
                    .filter(path -> directory
                    ? Files.isDirectory(path)
                    : Files.isRegularFile(path))
                    .findFirst()
                    .orElse(null);

        } catch (IOException exception) {
            appendActivity(
                    "Automatic AFS lookup failed: "
                    + safeMessage(exception)
            );

            return null;
        }
    }

    private Path chooseAfsDataManually(
            Path elfPath
    ) {
        int selection
                = JOptionPane.showConfirmDialog(
                        this,
                        "AFSDATA.AFS was not found automatically in:\n\n"
                        + elfPath.getParent()
                        + File.separator
                        + "DATA"
                        + File.separator
                        + "AFSDATA.AFS"
                        + "\n\nWould you like to locate it manually?",
                        "AFSDATA.AFS Not Found",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE
                );

        if (selection != JOptionPane.YES_OPTION) {
            return null;
        }

        JFileChooser chooser
                = createFileChooser(
                        "Select AFSDATA.AFS"
                );

        chooser.setFileFilter(
                new FileNameExtensionFilter(
                        "AFS containers (*.afs)",
                        "afs"
                )
        );

        Path elfDirectory
                = elfPath.getParent();

        if (elfDirectory != null) {
            Path dataDirectory
                    = elfDirectory.resolve("DATA");

            if (Files.isDirectory(dataDirectory)) {
                chooser.setCurrentDirectory(
                        dataDirectory.toFile()
                );
            } else {
                chooser.setCurrentDirectory(
                        elfDirectory.toFile()
                );
            }
        }

        if (chooser.showOpenDialog(this)
                != JFileChooser.APPROVE_OPTION) {

            return null;
        }

        Path afsPath
                = chooser
                        .getSelectedFile()
                        .toPath()
                        .toAbsolutePath()
                        .normalize();

        rememberDirectory(afsPath);

        return afsPath;
    }

    private void chooseGameTextFile() {
        JFileChooser chooser
                = createFileChooser(
                        "Select a game text file"
                );

        chooser.setFileFilter(
                new FileNameExtensionFilter(
                        "Game text files (*.txt, *.bin)",
                        "txt",
                        "bin"
                )
        );

        if (chooser.showOpenDialog(this)
                != JFileChooser.APPROVE_OPTION) {

            return;
        }

        Path inputPath
                = chooser
                        .getSelectedFile()
                        .toPath();

        rememberDirectory(inputPath);

        GameTextEditorFrame.open(
                this,
                inputPath,
                applySpanishPatchCheckBox.isSelected()
        );
    }

    private JButton createActionButton(
            String title,
            String description
    ) {
        JButton button
                = new JButton(
                        "<html>"
                        + "<div style='text-align:left;'>"
                        + "<b style='font-size:13px;'>"
                        + escapeHtml(title)
                        + "</b>"
                        + "<br>"
                        + "<span style='font-size:10px;color:#687080;'>"
                        + escapeHtml(description)
                        + "</span>"
                        + "</div>"
                        + "</html>"
                );

        button.setHorizontalAlignment(
                SwingConstants.LEFT
        );

        button.setVerticalAlignment(
                SwingConstants.CENTER
        );

        button.setFont(
                new Font(
                        Font.SANS_SERIF,
                        Font.PLAIN,
                        13
                )
        );

        button.setBackground(cardColor);
        button.setForeground(textColor);
        button.setFocusPainted(false);
        button.setCursor(
                Cursor.getPredefinedCursor(
                        Cursor.HAND_CURSOR
                )
        );

        button.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(
                                borderColor,
                                1,
                                true
                        ),
                        new EmptyBorder(
                                15,
                                18,
                                15,
                                18
                        )
                )
        );

        button.setMargin(
                new Insets(8, 12, 8, 12)
        );

        return button;
    }

    private JPanel createDropAndLogPanel() {
        JPanel panel
                = new JPanel(new BorderLayout(0, 16));

        panel.setOpaque(false);

        panel.add(
                createDropPanel(),
                BorderLayout.NORTH
        );

        panel.add(
                createActivityPanel(),
                BorderLayout.CENTER
        );

        return panel;
    }

    private JPanel createDropPanel() {
        dropPanel
                = new JPanel(new BorderLayout(0, 8));

        dropPanel.setBackground(
                new Color(237, 241, 255)
        );

        dropPanel.setPreferredSize(
                new Dimension(100, 145)
        );

        dropPanel.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createDashedBorder(
                                primaryColor,
                                1.5f,
                                7.0f,
                                5.0f,
                                true
                        ),
                        new EmptyBorder(
                                25,
                                25,
                                25,
                                25
                        )
                )
        );

        dropTitleLabel
                = new JLabel(
                        "Drag File Here",
                        SwingConstants.CENTER
                );

        dropTitleLabel.setFont(
                new Font(
                        Font.SANS_SERIF,
                        Font.BOLD,
                        18
                )
        );

        dropTitleLabel.setForeground(
                primaryColor
        );

        dropDescriptionLabel
                = new JLabel(
                        "Drop any supported file and the correct operation will be selected automatically.",
                        SwingConstants.CENTER
                );

        dropDescriptionLabel.setFont(
                new Font(
                        Font.SANS_SERIF,
                        Font.PLAIN,
                        12
                )
        );

        dropDescriptionLabel.setForeground(
                secondaryTextColor
        );

        dropPanel.add(
                dropTitleLabel,
                BorderLayout.CENTER
        );

        dropPanel.add(
                dropDescriptionLabel,
                BorderLayout.SOUTH
        );

        dropPanel.setCursor(
                Cursor.getPredefinedCursor(
                        Cursor.HAND_CURSOR
                )
        );

        /*
         * También permite hacer clic en la zona y elegir
         * un archivo para el procesamiento inteligente.
         */
        dropPanel.addMouseListener(
                new java.awt.event.MouseAdapter() {

            @Override
            public void mouseClicked(
                    java.awt.event.MouseEvent event
            ) {
                if (!busy) {
                    chooseFileForSmartProcessing();
                }
            }
        }
        );

        return dropPanel;
    }

    private JPanel createActivityPanel() {
        JPanel panel
                = new JPanel(new BorderLayout(0, 8));

        panel.setBackground(cardColor);

        panel.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(
                                borderColor,
                                1,
                                true
                        ),
                        new EmptyBorder(
                                14,
                                14,
                                14,
                                14
                        )
                )
        );

        JLabel titleLabel
                = new JLabel("Activity");

        titleLabel.setFont(
                new Font(
                        Font.SANS_SERIF,
                        Font.BOLD,
                        14
                )
        );

        titleLabel.setForeground(textColor);

        activityArea
                = new JTextArea();

        activityArea.setEditable(false);
        activityArea.setLineWrap(true);
        activityArea.setWrapStyleWord(true);
        activityArea.setFont(
                new Font(
                        Font.MONOSPACED,
                        Font.PLAIN,
                        12
                )
        );

        activityArea.setBackground(
                new Color(249, 250, 252)
        );

        activityArea.setForeground(textColor);

        activityArea.setBorder(
                new EmptyBorder(
                        10,
                        10,
                        10,
                        10
                )
        );

        activityArea.setText(
                "Ready. Select an action or drag a file into the window.\n"
        );

        JScrollPane scrollPane
                = new JScrollPane(
                        activityArea
                );

        scrollPane.setBorder(
                BorderFactory.createLineBorder(
                        borderColor
                )
        );

        /*
 * Evita que el área de actividad se comprima
 * al abrir la ventana por primera vez.
         */
        scrollPane.setPreferredSize(
                new Dimension(
                        100,
                        115
                )
        );

        scrollPane.setMinimumSize(
                new Dimension(
                        100,
                        75
                )
        );
        panel.add(
                titleLabel,
                BorderLayout.NORTH
        );

        panel.add(
                scrollPane,
                BorderLayout.CENTER
        );

        return panel;
    }

    private JPanel createFooterPanel() {
        JPanel panel
                = new JPanel(new BorderLayout(12, 0));

        panel.setOpaque(false);

        statusLabel
                = new JLabel("Ready");

        statusLabel.setFont(
                new Font(
                        Font.SANS_SERIF,
                        Font.PLAIN,
                        12
                )
        );

        statusLabel.setForeground(
                secondaryTextColor
        );

        progressBar
                = new JProgressBar();

        progressBar.setPreferredSize(
                new Dimension(180, 8)
        );

        progressBar.setVisible(false);
        progressBar.setIndeterminate(false);

        panel.add(
                statusLabel,
                BorderLayout.CENTER
        );

        panel.add(
                progressBar,
                BorderLayout.EAST
        );

        return panel;
    }

    private void configureDragAndDrop() {
        TransferHandler transferHandler
                = new TransferHandler() {

            @Override
            public boolean canImport(
                    TransferSupport support
            ) {
                return !busy
                        && support.isDataFlavorSupported(
                                DataFlavor.javaFileListFlavor
                        );
            }

            @Override
            @SuppressWarnings("unchecked")
            public boolean importData(
                    TransferSupport support
            ) {
                if (!canImport(support)) {
                    return false;
                }

                try {
                    support.setDropAction(
                            DnDConstants.ACTION_COPY
                    );

                    List<File> files
                            = (List<File>) support
                                    .getTransferable()
                                    .getTransferData(
                                            DataFlavor.javaFileListFlavor
                                    );

                    if (files == null
                            || files.isEmpty()) {

                        return false;
                    }

                    File selectedFile
                            = files.get(0);

                    if (!selectedFile.isFile()) {
                        showWarning(
                                "Please drop a regular file."
                        );

                        return false;
                    }

                    Path inputPath
                            = selectedFile
                                    .toPath()
                                    .toAbsolutePath()
                                    .normalize();

                    rememberDirectory(inputPath);

                    processDroppedFile(inputPath);

                    return true;

                } catch (Exception exception) {
                    showError(
                            "The dropped file could not be processed.",
                            exception
                    );

                    return false;
                }
            }
        };

        dropPanel.setTransferHandler(
                transferHandler
        );

        getRootPane().setTransferHandler(
                transferHandler
        );
    }

    private void processDroppedFile(
            Path inputPath
    ) {
        if (inputPath == null
                || !Files.isRegularFile(inputPath)) {

            showWarning(
                    "Please drop a valid regular file."
            );

            return;
        }

        /*
     * Los archivos .txt se consideran siempre archivos
     * de texto estructurado del juego.
         */
        if (hasExtension(
                inputPath,
                "txt"
        )) {
            openGameTextEditor(inputPath);
            return;
        }

        /*
     * Un .bin puede ser:
     *
     * - texto estructurado;
     * - FJF;
     * - CMPS;
     * - otro formato.
     *
     * Por eso primero intentamos validar su estructura
     * como archivo de texto. Si falla, seguimos con el
     * procesador inteligente habitual.
         */
        if (hasExtension(
                inputPath,
                "bin"
        )
                && isValidGameTextFile(
                        inputPath
                )) {

            openGameTextEditor(inputPath);
            return;
        }

        processSmartFile(inputPath);
    }

    private boolean isValidGameTextFile(
            Path inputPath
    ) {
        try {
            /*
         * GameTextCodec.read valida:
         *
         * - cantidad de entradas;
         * - tabla de offsets;
         * - límites del archivo;
         * - terminadores 0000 00FF;
         * - estructura UTF-16LE.
         *
         * Si logra leerlo, lo consideramos texto del juego.
             */
            GameTextCodec.read(inputPath);

            return true;

        } catch (Exception exception) {
            /*
         * No mostramos error porque un .bin que no sea texto
         * puede ser perfectamente un CMPS o un FJF válido.
             */
            return false;
        }
    }

    private void openGameTextEditor(
            Path inputPath
    ) {
        boolean restoreSpanishCharacters
                = applySpanishPatchCheckBox
                        .isSelected();

        appendActivity(
                "Opening game text: "
                + inputPath.getFileName()
        );

        if (restoreSpanishCharacters) {
            appendActivity(
                    "Spanish patch characters restored for editing."
            );
        }

        statusLabel.setText(
                "Opening game text editor"
        );

        GameTextEditorFrame.open(
                this,
                inputPath,
                restoreSpanishCharacters
        );

        statusLabel.setText(
                "Ready"
        );
    }

    private boolean hasExtension(
            Path path,
            String expectedExtension
    ) {
        if (path == null
                || path.getFileName() == null
                || expectedExtension == null) {

            return false;
        }

        String fileName
                = path
                        .getFileName()
                        .toString();

        int lastDot
                = fileName.lastIndexOf('.');

        if (lastDot < 0
                || lastDot
                == fileName.length() - 1) {

            return false;
        }

        String extension
                = fileName.substring(
                        lastDot + 1
                );

        return extension.equalsIgnoreCase(
                expectedExtension
        );
    }

    private void chooseFileForCompression() {
        JFileChooser chooser
                = createFileChooser(
                        "Select a file to compress"
                );

        chooser.setAcceptAllFileFilterUsed(true);

        if (chooser.showOpenDialog(this)
                != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Path inputPath
                = chooser
                        .getSelectedFile()
                        .toPath();

        rememberDirectory(inputPath);

        compressFile(inputPath);
    }

    private void chooseFileForDecompression() {
        JFileChooser chooser
                = createFileChooser(
                        "Select a CMPS file to decompress"
                );

        chooser.setFileFilter(
                new FileNameExtensionFilter(
                        "CMPS or BIN files (*.cmps, *.bin, *.tpl)",
                        "cmps",
                        "bin",
                        "tpl"
                )
        );

        if (chooser.showOpenDialog(this)
                != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Path inputPath
                = chooser
                        .getSelectedFile()
                        .toPath();

        rememberDirectory(inputPath);

        decompressFile(inputPath);
    }

    private void chooseFileForExtraction() {
        JFileChooser chooser
                = createFileChooser(
                        "Select an FJF container to extract"
                );

        chooser.setFileFilter(
                new FileNameExtensionFilter(
                        "FJF containers (*.fjf, *.fje, *.bin)",
                        "fjf",
                        "fje",
                        "bin"
                )
        );

        if (chooser.showOpenDialog(this)
                != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Path inputPath
                = chooser
                        .getSelectedFile()
                        .toPath();

        rememberDirectory(inputPath);

        extractFile(inputPath);
    }

    private void chooseMetadataForRebuild() {
        JFileChooser chooser
                = createFileChooser(
                        "Select type.hep to rebuild"
                );

        chooser.setFileFilter(
                new FileNameExtensionFilter(
                        "HEP metadata (*.hep)",
                        "hep"
                )
        );

        if (chooser.showOpenDialog(this)
                != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Path metadataPath
                = chooser
                        .getSelectedFile()
                        .toPath();

        rememberDirectory(metadataPath);

        rebuildFile(metadataPath);
    }

    private void chooseFileForSmartProcessing() {
        JFileChooser chooser
                = createFileChooser(
                        "Select a file to process automatically"
                );

        chooser.setAcceptAllFileFilterUsed(true);

        if (chooser.showOpenDialog(this)
                != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Path inputPath
                = chooser
                        .getSelectedFile()
                        .toPath();

        rememberDirectory(inputPath);

        processSmartFile(inputPath);
    }

    private JFileChooser createFileChooser(
            String title
    ) {
        JFileChooser chooser
                = new JFileChooser();

        chooser.setDialogTitle(title);
        chooser.setFileSelectionMode(
                JFileChooser.FILES_ONLY
        );

        chooser.setMultiSelectionEnabled(false);

        Path lastDirectory
                = getLastDirectory();

        if (lastDirectory != null
                && Files.isDirectory(lastDirectory)) {

            chooser.setCurrentDirectory(
                    lastDirectory.toFile()
            );
        }

        return chooser;
    }

    private void compressFile(
            Path inputPath
    ) {
        runBackgroundTask(
                "Compressing " + inputPath.getFileName(),
                () -> {
                    byte[] originalData
                    = Files.readAllBytes(inputPath);

                    byte[] compressedData
                    = CmpsCodec.compress(
                            originalData
                    );

                    Path outputPath
                    = createUniqueSiblingPath(
                            inputPath,
                            "_compressed"
                    );

                    Files.write(
                            outputPath,
                            compressedData,
                            StandardOpenOption.CREATE_NEW,
                            StandardOpenOption.WRITE
                    );

                    return OperationResult.success(
                            "Compression completed successfully.",
                            outputPath,
                            "Original size: "
                            + formatBytes(
                                    originalData.length
                            )
                            + "\n"
                            + "Compressed size: "
                            + formatBytes(
                                    compressedData.length
                            )
                    );
                }
        );
    }

    private void decompressFile(
            Path inputPath
    ) {
        runBackgroundTask(
                "Decompressing " + inputPath.getFileName(),
                () -> {
                    byte[] compressedData
                    = Files.readAllBytes(inputPath);

                    byte[] decompressedData
                    = CmpsDecompressor.decompress(
                            compressedData
                    );

                    Path outputPath
                    = createUniqueSiblingPath(
                            inputPath,
                            "_decompressed"
                    );

                    Files.write(
                            outputPath,
                            decompressedData,
                            StandardOpenOption.CREATE_NEW,
                            StandardOpenOption.WRITE
                    );

                    return OperationResult.success(
                            "Decompression completed successfully.",
                            outputPath,
                            "Compressed size: "
                            + formatBytes(
                                    compressedData.length
                            )
                            + "\n"
                            + "Decompressed size: "
                            + formatBytes(
                                    decompressedData.length
                            )
                    );
                }
        );
    }

    private void extractFile(
            Path inputPath
    ) {
        runBackgroundTask(
                "Extracting " + inputPath.getFileName(),
                () -> {
                    FileProcessor.ProcessingResult result
                    = FileProcessor.process(
                            inputPath
                    );

                    return describeExtractionResult(
                            result
                    );
                }
        );
    }

    private void rebuildFile(
            Path metadataPath
    ) {
        /*
     * Se captura el valor antes de entrar al SwingWorker.
         */
        boolean applySpanishPatch
                = applySpanishPatchCheckBox.isSelected();

        runBackgroundTask(
                "Rebuilding from "
                + metadataPath.getFileName(),
                () -> {
                    FjfRebuilder.RebuildResult result
                    = FjfRebuilder.rebuild(
                            metadataPath,
                            applySpanishPatch
                    );

                    return describeRebuildResult(
                            result
                    );
                }
        );
    }

    private void processSmartFile(
            Path inputPath
    ) {
        boolean applySpanishPatch
                = applySpanishPatchCheckBox.isSelected();

        runBackgroundTask(
                "Processing " + inputPath.getFileName(),
                () -> {
                    /*
                 * Si es type.hep, usamos directamente el rebuild
                 * con la opción seleccionada en la interfaz.
                     */
                    if (isTypeHep(inputPath)) {
                        FjfRebuilder.RebuildResult result
                        = FjfRebuilder.rebuild(
                                inputPath,
                                applySpanishPatch
                        );

                        return describeRebuildResult(
                                result
                        );
                    }

                    SmartFileProcessor.SmartProcessingResult result
                    = SmartFileProcessor.process(
                            inputPath
                    );

                    switch (result.getOperationType()) {

                        case EXTRACTION:
                            return describeExtractionResult(
                                    result.getExtractionResult()
                            );

                        case REBUILD:
                            return describeRebuildResult(
                                    result.getRebuildResult()
                            );

                        default:
                            throw new IllegalStateException(
                                    "Unknown operation type."
                            );
                    }
                }
        );
    }

    private boolean isTypeHep(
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
                        "type.hep"
                );
    }

    private OperationResult describeExtractionResult(
            FileProcessor.ProcessingResult result
    ) {
        if (result == null) {
            throw new IllegalStateException(
                    "The extraction result is null."
            );
        }

        switch (result.getProcessingType()) {

            case FJF_EXTRACTED:
                FjfExtractor.ExtractionResult extraction
                        = result.getExtractionResult();

                String extractionDetails
                        = "Files extracted: "
                        + extraction.getFileCount()
                        + "\n"
                        + "CMPS decompression used: "
                        + result.isDecompressionUsed()
                        + "\n"
                        + "Metadata file: "
                        + extraction.getMetadataPath();

                return OperationResult.success(
                        "FJF extraction completed successfully.",
                        extraction.getOutputDirectory(),
                        extractionDetails
                );

            case FILE_DECOMPRESSED:
                return OperationResult.success(
                        "CMPS decompression completed successfully.",
                        result.getOutputPath(),
                        "Detected internal type: "
                        + result.getDetectedType()
                );

            case UNSUPPORTED:
                throw new IllegalArgumentException(
                        "The selected file is not a supported CMPS or FJF file. "
                        + "Detected type: "
                        + result.getDetectedType()
                );

            default:
                throw new IllegalStateException(
                        "Unknown extraction result."
                );
        }
    }

    private OperationResult describeRebuildResult(
            FjfRebuilder.RebuildResult result
    ) {
        if (result == null) {
            throw new IllegalStateException(
                    "The rebuild result is null."
            );
        }

        StringBuilder details
                = new StringBuilder();

        details.append(
                "Files included: "
        );
        details.append(
                result.getFileCount()
        );

        details.append(
                "\nType table flag 0x40: "
        );
        details.append(
                result.hasFileTypes()
        );

        details.append(
                "\nCMPS compression used: "
        );
        details.append(
                result.isCompressionUsed()
        );

        details.append(
                "\nSpanish text patch applied: "
        );
        details.append(
                result.isTextPatchApplied()
        );

        if (result.isTextPatchApplied()) {
            details.append(
                    "\nTXT files patched: "
            );
            details.append(
                    result.getPatchedTextFiles()
            );

            details.append(
                    "\nCharacter replacements: "
            );
            details.append(
                    result.getTextReplacements()
            );
        }

        details.append(
                "\nUncompressed FJF size: "
        );
        details.append(
                formatBytes(
                        result.getUncompressedSize()
                )
        );

        details.append(
                "\nFinal size: "
        );
        details.append(
                formatBytes(
                        result.getFinalSize()
                )
        );

        return OperationResult.success(
                "File rebuild completed successfully.",
                result.getOutputPath(),
                details.toString()
        );
    }

    private void runBackgroundTask(
            String description,
            Callable<OperationResult> operation
    ) {
        if (busy) {
            showWarning(
                    "Another operation is currently running."
            );

            return;
        }

        setBusyState(
                true,
                description
        );

        appendActivity(
                "Started: " + description
        );

        SwingWorker<OperationResult, Void> worker
                = new SwingWorker<>() {

            @Override
            protected OperationResult doInBackground()
                    throws Exception {

                return operation.call();
            }

            @Override
            protected void done() {
                try {
                    OperationResult result
                            = get();

                    appendActivity(
                            result.message
                    );

                    if (result.outputPath != null) {
                        appendActivity(
                                "Output: "
                                + result.outputPath
                        );
                    }

                    if (result.details != null
                            && !result.details.isBlank()) {

                        appendActivity(
                                result.details
                                        .replace(
                                                "\n",
                                                " | "
                                        )
                        );
                    }

                    setBusyState(
                            false,
                            "Completed successfully"
                    );

                    showSuccessDialog(result);

                } catch (Exception exception) {
                    Throwable cause
                            = unwrapException(
                                    exception
                            );

                    String errorMessage
                            = safeMessage(
                                    cause
                            );

                    appendActivity(
                            "Error:\n"
                            + errorMessage
                    );

                    setBusyState(
                            false,
                            "Operation failed"
                    );

                    showError(
                            "The operation could not be completed.",
                            cause
                    );
                }
            }
        };

        worker.execute();
    }

    private void showSuccessDialog(
            OperationResult result
    ) {
        StringBuilder message
                = new StringBuilder();

        message.append(result.message);

        if (result.outputPath != null) {
            message.append("\n\nOutput:\n");
            message.append(result.outputPath);
        }

        if (result.details != null
                && !result.details.isBlank()) {

            message.append("\n\n");
            message.append(result.details);
        }

        Object[] options;

        if (result.outputPath != null
                && Desktop.isDesktopSupported()) {

            options
                    = new Object[]{
                        "OK",
                        "Open Location"
                    };

        } else {
            options
                    = new Object[]{
                        "OK"
                    };
        }

        int selectedOption
                = JOptionPane.showOptionDialog(
                        this,
                        message.toString(),
                        "Operation Completed",
                        JOptionPane.DEFAULT_OPTION,
                        JOptionPane.INFORMATION_MESSAGE,
                        null,
                        options,
                        options[0]
                );

        if (selectedOption == 1
                && result.outputPath != null) {

            openOutputLocation(
                    result.outputPath
            );
        }
    }

    private void openOutputLocation(
            Path outputPath
    ) {
        try {
            Path location
                    = Files.isDirectory(outputPath)
                    ? outputPath
                    : outputPath.getParent();

            if (location == null) {
                return;
            }

            Desktop
                    .getDesktop()
                    .open(
                            location.toFile()
                    );

        } catch (Exception exception) {
            showError(
                    "The output location could not be opened.",
                    exception
            );
        }
    }

    private void setBusyState(
            boolean busy,
            String status
    ) {
        this.busy = busy;

        compressButton.setEnabled(!busy);
        decompressButton.setEnabled(!busy);
        extractButton.setEnabled(!busy);
        rebuildButton.setEnabled(!busy);
        gameTextEditorButton.setEnabled(!busy);
        gameElfBufferPatchButton.setEnabled(!busy);
        applySpanishPatchCheckBox.setEnabled(!busy);

        dropPanel.setEnabled(!busy);

        progressBar.setVisible(busy);
        progressBar.setIndeterminate(busy);

        statusLabel.setText(status);

        if (busy) {
            dropTitleLabel.setText(
                    "Processing File..."
            );

            dropDescriptionLabel.setText(
                    "Please wait until the current operation is complete."
            );

        } else {
            dropTitleLabel.setText(
                    "Drag File Here"
            );

            dropDescriptionLabel.setText(
                    "Drop any supported file and the correct operation will be selected automatically."
            );
        }
    }

    private void appendActivity(
            String message
    ) {
        String time
                = LocalDateTime
                        .now()
                        .format(
                                TIME_FORMAT
                        );

        activityArea.append(
                "["
                + time
                + "] "
                + message
                + System.lineSeparator()
        );

        activityArea.setCaretPosition(
                activityArea
                        .getDocument()
                        .getLength()
        );
    }

    private Path createUniqueSiblingPath(
            Path inputPath,
            String suffix
    ) {
        Path absolutePath
                = inputPath
                        .toAbsolutePath()
                        .normalize();

        Path parent
                = absolutePath.getParent();

        String fileName
                = absolutePath
                        .getFileName()
                        .toString();

        String baseName
                = removeLastExtension(
                        fileName
                );

        String extension
                = getExtensionIncludingDot(
                        fileName
                );

        String outputFileName
                = baseName
                + suffix
                + extension;

        Path candidate
                = parent == null
                        ? Path.of(outputFileName)
                        : parent.resolve(outputFileName);

        int number = 2;

        while (Files.exists(candidate)) {
            outputFileName
                    = baseName
                    + suffix
                    + "_"
                    + number
                    + extension;

            candidate
                    = parent == null
                            ? Path.of(outputFileName)
                            : parent.resolve(outputFileName);

            number++;
        }

        return candidate;
    }

    private String removeLastExtension(
            String fileName
    ) {
        int lastDot
                = fileName.lastIndexOf('.');

        if (lastDot <= 0) {
            return fileName;
        }

        return fileName.substring(
                0,
                lastDot
        );
    }

    private String getExtensionIncludingDot(
            String fileName
    ) {
        int lastDot
                = fileName.lastIndexOf('.');

        if (lastDot <= 0
                || lastDot
                == fileName.length() - 1) {

            return "";
        }

        return fileName.substring(
                lastDot
        );
    }

    private void rememberDirectory(
            Path selectedPath
    ) {
        if (selectedPath == null) {
            return;
        }

        Path normalized
                = selectedPath
                        .toAbsolutePath()
                        .normalize();

        Path directory
                = Files.isDirectory(normalized)
                ? normalized
                : normalized.getParent();

        if (directory != null
                && Files.isDirectory(directory)) {

            PREFERENCES.put(
                    LAST_DIRECTORY_KEY,
                    directory.toString()
            );
        }
    }

    private Path getLastDirectory() {
        String storedDirectory
                = PREFERENCES.get(
                        LAST_DIRECTORY_KEY,
                        null
                );

        if (storedDirectory == null
                || storedDirectory.isBlank()) {
            return null;
        }

        try {
            return Path.of(
                    storedDirectory
            );
        } catch (Exception exception) {
            return null;
        }
    }

    private String formatBytes(
            long size
    ) {
        return SIZE_FORMAT.format(size)
                + " bytes";
    }

    private Throwable unwrapException(
            Throwable exception
    ) {
        if (exception == null) {
            return null;
        }

        Throwable current
                = exception;

        /*
     * Solo desenvolvemos excepciones técnicas creadas
     * por SwingWorker y tareas en segundo plano.
     *
     * No recorremos todas las causas, porque perderíamos
     * los mensajes contextuales añadidos por las clases
     * de procesamiento, como la ruta del archivo que falló.
         */
        while ((current instanceof java.util.concurrent.ExecutionException
                || current instanceof java.util.concurrent.CompletionException)
                && current.getCause() != null
                && current.getCause() != current) {

            current
                    = current.getCause();
        }

        return current;
    }

    private String safeMessage(
            Throwable exception
    ) {
        if (exception == null) {
            return "Unknown error.";
        }

        String message
                = exception.getMessage();

        if (message == null
                || message.isBlank()) {

            return exception
                    .getClass()
                    .getSimpleName();
        }

        return message;
    }

    private void showWarning(
            String message
    ) {
        JOptionPane.showMessageDialog(
                this,
                message,
                "Warning",
                JOptionPane.WARNING_MESSAGE
        );
    }

    private void showError(
            String message,
            Throwable exception
    ) {
        String detail
                = safeMessage(exception);

        JOptionPane.showMessageDialog(
                this,
                message
                + "\n\n"
                + detail,
                "Operation Failed",
                JOptionPane.ERROR_MESSAGE
        );
    }

    private String escapeHtml(
            String text
    ) {
        if (text == null) {
            return "";
        }

        return text
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    private static final class OperationResult {

        private final String message;
        private final Path outputPath;
        private final String details;

        private OperationResult(
                String message,
                Path outputPath,
                String details
        ) {
            this.message = message;
            this.outputPath = outputPath;
            this.details = details;
        }

        private static OperationResult success(
                String message,
                Path outputPath,
                String details
        ) {
            return new OperationResult(
                    message,
                    outputPath,
                    details
            );
        }
    }

    public static void applyLookAndFeel() {
        try {
            for (UIManager.LookAndFeelInfo info
                    : UIManager.getInstalledLookAndFeels()) {

                if ("Nimbus".equals(
                        info.getName()
                )) {
                    UIManager.setLookAndFeel(
                            info.getClassName()
                    );

                    break;
                }
            }

            UIManager.put(
                    "FileChooser.readOnly",
                    Boolean.FALSE
            );

        } catch (Exception exception) {
            System.err.println(
                    "The Nimbus look and feel could not be loaded."
            );
        }
    }
}
