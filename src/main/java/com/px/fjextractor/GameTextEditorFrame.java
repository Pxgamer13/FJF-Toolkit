package com.px.fjextractor;

import Utils.AppIcons;
import Utils.GameTextCodec;
import Utils.GameTextDocument;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.datatransfer.DataFlavor;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.prefs.Preferences;
import javax.swing.BorderFactory;
import javax.swing.DropMode;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.TransferHandler;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.table.TableColumnModel;
import javax.swing.JCheckBox;
import java.awt.Component;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JTextArea;
import Utils.SpanishTextPatcher;

public final class GameTextEditorFrame
        extends JFrame {

    private static final String WINDOW_TITLE
            = "Game Subtitle Editor";

    private static final String LAST_DIRECTORY_KEY
            = "gameTextEditorLastDirectory";

    private static final Preferences PREFERENCES
            = Preferences.userNodeForPackage(
                    GameTextEditorFrame.class
            );

    private final Color backgroundColor
            = new Color(244, 246, 250);

    private final Color cardColor
            = Color.WHITE;

    private final Color primaryColor
            = new Color(55, 91, 210);

    private final Color primaryHoverColor
            = new Color(43, 73, 177);

    private final Color dangerColor
            = new Color(194, 57, 52);

    private final Color textColor
            = new Color(36, 41, 50);

    private final Color secondaryTextColor
            = new Color(105, 113, 128);

    private final Color borderColor
            = new Color(216, 221, 230);

    private final GameTextDocument document;
    private final GameSubtitleTableModel tableModel;

    private final boolean restoreSpanishCharacters;

    private Path currentPath;

    private JTable subtitleTable;

    private JLabel fileNameLabel;
    private JLabel subtitleCountLabel;
    private JLabel statusLabel;

    private JButton addBeforeButton;
    private JButton addAfterButton;
    private JButton deleteButton;
    private JButton moveUpButton;
    private JButton moveDownButton;
    private JButton saveAsButton;
    private JButton replaceButton;
    private JCheckBox applySpanishPatchOnSaveCheckBox;

    public GameTextEditorFrame(
            Frame owner,
            Path inputPath
    ) throws IOException {

        this(
                owner,
                inputPath,
                false
        );
    }

    public GameTextEditorFrame(
            Frame owner,
            Path inputPath,
            boolean restoreSpanishCharacters
    ) throws IOException {

        Objects.requireNonNull(
                inputPath,
                "The input path cannot be null."
        );

        this.restoreSpanishCharacters
                = restoreSpanishCharacters;

        document
                = GameTextCodec.read(
                        inputPath,
                        restoreSpanishCharacters
                );

        tableModel
                = new GameSubtitleTableModel(
                        document
                );

        currentPath
                = inputPath
                        .toAbsolutePath()
                        .normalize();

        configureWindow(owner);
        createInterface();
        configureClosingBehavior();
        configureFileDrop();

        updateDocumentInformation();

        if (restoreSpanishCharacters) {
            setStatus(
                    "Spanish patch characters restored for editing."
            );
        }

        AppIcons.apply(this);

    }

    public static void open(
            Frame owner,
            Path inputPath
    ) {
        open(
                owner,
                inputPath,
                false
        );
    }

    public static void open(
            Frame owner,
            Path inputPath,
            boolean restoreSpanishCharacters
    ) {
        try {
            GameTextEditorFrame editor
                    = new GameTextEditorFrame(
                            owner,
                            inputPath,
                            restoreSpanishCharacters
                    );

            editor.setVisible(true);

        } catch (Exception exception) {
            JOptionPane.showMessageDialog(
                    owner,
                    "The game text file could not be opened."
                    + "\n\n"
                    + safeMessage(exception),
                    "Open Failed",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void configureWindow(
            Frame owner
    ) {
        setTitle(
                WINDOW_TITLE
                + " - "
                + currentPath.getFileName()
        );

        setDefaultCloseOperation(
                JFrame.DO_NOTHING_ON_CLOSE
        );

        setMinimumSize(
                new Dimension(
                        840,
                        620
                )
        );

        setPreferredSize(
                new Dimension(
                        980,
                        720
                )
        );

        pack();
        setLocationRelativeTo(owner);
    }

    private void createInterface() {
        JPanel rootPanel
                = new JPanel(
                        new BorderLayout(
                                0,
                                18
                        )
                );

        rootPanel.setBackground(
                backgroundColor
        );

        rootPanel.setBorder(
                new EmptyBorder(
                        22,
                        24,
                        20,
                        24
                )
        );

        rootPanel.add(
                createHeaderPanel(),
                BorderLayout.NORTH
        );

        rootPanel.add(
                createEditorPanel(),
                BorderLayout.CENTER
        );

        rootPanel.add(
                createFooterPanel(),
                BorderLayout.SOUTH
        );

        setContentPane(rootPanel);

        pack();
    }

    private JPanel createHeaderPanel() {
        JPanel panel
                = new JPanel(
                        new BorderLayout(
                                12,
                                0
                        )
                );

        panel.setOpaque(false);

        JPanel titlePanel
                = new JPanel(
                        new BorderLayout(
                                0,
                                5
                        )
                );

        titlePanel.setOpaque(false);

        JLabel titleLabel
                = new JLabel(
                        "Game Subtitle Editor"
                );

        titleLabel.setFont(
                new Font(
                        Font.SANS_SERIF,
                        Font.BOLD,
                        26
                )
        );

        titleLabel.setForeground(textColor);

        fileNameLabel
                = new JLabel();

        fileNameLabel.setFont(
                new Font(
                        Font.SANS_SERIF,
                        Font.PLAIN,
                        13
                )
        );

        fileNameLabel.setForeground(
                secondaryTextColor
        );

        titlePanel.add(
                titleLabel,
                BorderLayout.NORTH
        );

        titlePanel.add(
                fileNameLabel,
                BorderLayout.SOUTH
        );

        subtitleCountLabel
                = new JLabel(
                        "",
                        SwingConstants.CENTER
                );

        subtitleCountLabel.setFont(
                new Font(
                        Font.SANS_SERIF,
                        Font.BOLD,
                        14
                )
        );

        subtitleCountLabel.setForeground(
                primaryColor
        );

        subtitleCountLabel.setOpaque(true);

        subtitleCountLabel.setBackground(
                new Color(
                        237,
                        241,
                        255
                )
        );

        subtitleCountLabel.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(
                                new Color(
                                        198,
                                        208,
                                        245
                                ),
                                1,
                                true
                        ),
                        new EmptyBorder(
                                9,
                                14,
                                9,
                                14
                        )
                )
        );

        panel.add(
                titlePanel,
                BorderLayout.CENTER
        );

        panel.add(
                subtitleCountLabel,
                BorderLayout.EAST
        );

        return panel;
    }

    private JPanel createEditorPanel() {
        JPanel panel
                = new JPanel(
                        new BorderLayout(
                                0,
                                12
                        )
                );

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

        panel.add(
                createToolbarPanel(),
                BorderLayout.NORTH
        );

        panel.add(
                createSubtitleTable(),
                BorderLayout.CENTER
        );

        return panel;
    }

    private JPanel createToolbarPanel() {
        JPanel panel
                = new JPanel(
                        new BorderLayout(
                                14,
                                0
                        )
                );

        panel.setOpaque(false);

        JPanel editingButtons
                = new JPanel(
                        new FlowLayout(
                                FlowLayout.LEFT,
                                7,
                                0
                        )
                );

        editingButtons.setOpaque(false);

        addBeforeButton
                = createToolbarButton(
                        "Add Before"
                );

        addBeforeButton.addActionListener(
                event -> addSubtitleBefore()
        );

        addAfterButton
                = createToolbarButton(
                        "Add After"
                );

        addAfterButton.addActionListener(
                event -> addSubtitleAfter()
        );

        deleteButton
                = createDangerButton(
                        "Delete"
                );

        deleteButton.addActionListener(
                event -> deleteSelectedSubtitle()
        );

        moveUpButton
                = createToolbarButton(
                        "Move Up"
                );

        moveUpButton.addActionListener(
                event -> moveSelectedSubtitleUp()
        );

        moveDownButton
                = createToolbarButton(
                        "Move Down"
                );

        moveDownButton.addActionListener(
                event -> moveSelectedSubtitleDown()
        );

        editingButtons.add(addBeforeButton);
        editingButtons.add(addAfterButton);
        editingButtons.add(deleteButton);
        editingButtons.add(moveUpButton);
        editingButtons.add(moveDownButton);

        JLabel helpLabel
                = new JLabel(
                        "Enter: new line · Ctrl+Enter: finish · Drag: reorder"
                );
        helpLabel.setFont(
                new Font(
                        Font.SANS_SERIF,
                        Font.PLAIN,
                        11
                )
        );

        helpLabel.setForeground(
                secondaryTextColor
        );

        panel.add(
                editingButtons,
                BorderLayout.CENTER
        );

        panel.add(
                helpLabel,
                BorderLayout.EAST
        );

        return panel;
    }

    private JScrollPane createSubtitleTable() {
        subtitleTable
                = new JTable(
                        tableModel
                );

        subtitleTable.putClientProperty(
                "terminateEditOnFocusLost",
                Boolean.TRUE
        );

        subtitleTable.setRowHeight(32);

        subtitleTable.setFont(
                new Font(
                        Font.SANS_SERIF,
                        Font.PLAIN,
                        13
                )
        );

        subtitleTable.setForeground(textColor);

        subtitleTable.setBackground(
                Color.WHITE
        );

        subtitleTable.setGridColor(
                new Color(
                        231,
                        234,
                        240
                )
        );

        subtitleTable.setShowVerticalLines(false);
        subtitleTable.setShowHorizontalLines(true);

        subtitleTable.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION
        );

        /*
 * Mantiene la selección de fila para mover y eliminar,
 * pero evita el azul oscuro que oculta el texto.
         */
        subtitleTable.setSelectionBackground(
                new Color(
                        226,
                        234,
                        250
                )
        );

        subtitleTable.setSelectionForeground(
                textColor
        );

        subtitleTable.setRowSelectionAllowed(true);
        subtitleTable.setColumnSelectionAllowed(false);
        subtitleTable.setCellSelectionEnabled(false);

        subtitleTable.setFillsViewportHeight(true);

        subtitleTable.getTableHeader().setReorderingAllowed(
                false
        );

        subtitleTable.getTableHeader().setFont(
                new Font(
                        Font.SANS_SERIF,
                        Font.BOLD,
                        12
                )
        );

        subtitleTable.getTableHeader().setPreferredSize(
                new Dimension(
                        100,
                        34
                )
        );

        configureTableColumns();
        configureRowDragAndDrop();
        configureSingleClickTextEditing();

        subtitleTable
                .getSelectionModel()
                .addListSelectionListener(
                        event -> updateButtonStates()
                );

        tableModel.addTableModelListener(
                event -> {
                    updateDocumentInformation();
                    updateButtonStates();
                }
        );

        JScrollPane scrollPane
                = new JScrollPane(
                        subtitleTable
                );

        scrollPane.setBorder(
                BorderFactory.createLineBorder(
                        borderColor
                )
        );

        scrollPane.getViewport().setBackground(
                Color.WHITE
        );

        return scrollPane;
    }

    private void configureTableColumns() {
        TableColumnModel columnModel
                = subtitleTable.getColumnModel();

        TableColumn indexColumn
                = columnModel.getColumn(0);

        indexColumn.setMinWidth(58);
        indexColumn.setMaxWidth(58);
        indexColumn.setPreferredWidth(58);

        DefaultTableCellRenderer indexRenderer
                = new DefaultTableCellRenderer();

        indexRenderer.setHorizontalAlignment(
                SwingConstants.CENTER
        );

        indexRenderer.setForeground(
                secondaryTextColor
        );

        indexRenderer.setBackground(
                new Color(
                        248,
                        249,
                        252
                )
        );

        indexColumn.setCellRenderer(
                indexRenderer
        );

        TableColumn subtitleColumn
                = columnModel.getColumn(1);

        subtitleColumn.setPreferredWidth(760);

        MultiLineSubtitleCell multiLineSubtitleCell
                = new MultiLineSubtitleCell();

        subtitleColumn.setCellRenderer(
                multiLineSubtitleCell
        );

        subtitleColumn.setCellEditor(
                multiLineSubtitleCell
        );
    }

    private void configureSingleClickTextEditing() {
        subtitleTable.addMouseListener(
                new MouseAdapter() {

            @Override
            public void mouseClicked(
                    MouseEvent event
            ) {
                if (!SwingUtilities.isLeftMouseButton(event)
                        || event.getClickCount() != 1) {

                    return;
                }

                Point tablePoint
                        = event.getPoint();

                int row
                        = subtitleTable.rowAtPoint(
                                tablePoint
                        );

                int column
                        = subtitleTable.columnAtPoint(
                                tablePoint
                        );

                if (row < 0
                        || column != 1) {

                    return;
                }

                subtitleTable.setRowSelectionInterval(
                        row,
                        row
                );

                boolean editingStarted
                        = subtitleTable.editCellAt(
                                row,
                                column
                        );

                if (!editingStarted) {
                    return;
                }

                Component editorComponent
                        = subtitleTable.getEditorComponent();

                JTextArea textArea
                        = findTextArea(
                                editorComponent
                        );

                if (textArea == null) {
                    if (editorComponent != null) {
                        editorComponent.requestFocusInWindow();
                    }

                    return;
                }

                configureEditingTextArea(
                        textArea
                );

                SwingUtilities.invokeLater(
                        () -> {
                            textArea.requestFocusInWindow();

                            Point textAreaPoint
                            = SwingUtilities.convertPoint(
                                    subtitleTable,
                                    tablePoint,
                                    textArea
                            );

                            int caretPosition
                            = textArea.viewToModel2D(
                                    textAreaPoint
                            );

                            if (caretPosition < 0) {
                                caretPosition
                                = textArea
                                        .getDocument()
                                        .getLength();
                            }

                            int documentLength
                            = textArea
                                    .getDocument()
                                    .getLength();

                            caretPosition
                            = Math.min(
                                    caretPosition,
                                    documentLength
                            );

                            textArea.setCaretPosition(
                                    caretPosition
                            );
                        }
                );
            }
        }
        );
    }

    private JTextArea findTextArea(
            Component component
    ) {
        if (component == null) {
            return null;
        }

        if (component instanceof JTextArea) {
            return (JTextArea) component;
        }

        if (component instanceof java.awt.Container) {
            java.awt.Container container
                    = (java.awt.Container) component;

            for (Component child
                    : container.getComponents()) {

                JTextArea result
                        = findTextArea(child);

                if (result != null) {
                    return result;
                }
            }
        }

        return null;
    }

    private void configureEditingTextArea(
            JTextArea textArea
    ) {
        textArea.setBackground(
                Color.WHITE
        );

        textArea.setForeground(
                textColor
        );

        textArea.setCaretColor(
                new Color(
                        25,
                        25,
                        25
                )
        );

        /*
     * Este color se usará únicamente para los caracteres
     * que el usuario seleccione dentro del texto.
         */
        textArea.setSelectionColor(
                new Color(
                        177,
                        201,
                        239
                )
        );

        textArea.setSelectedTextColor(
                new Color(
                        20,
                        25,
                        35
                )
        );
    }

    private void configureRowDragAndDrop() {
        subtitleTable.setDragEnabled(true);

        subtitleTable.setDropMode(
                DropMode.INSERT_ROWS
        );

        subtitleTable.setTransferHandler(
                new SubtitleRowTransferHandler(
                        subtitleTable,
                        tableModel
                )
        );
    }

    private JPanel createFooterPanel() {
        JPanel panel
                = new JPanel(
                        new BorderLayout(
                                14,
                                0
                        )
                );

        panel.setOpaque(false);

        statusLabel
                = new JLabel(
                        "Ready"
                );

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

        JPanel rightPanel
                = new JPanel(
                        new BorderLayout(
                                14,
                                0
                        )
                );

        rightPanel.setOpaque(false);

        applySpanishPatchOnSaveCheckBox
                = new JCheckBox(
                        "Apply Spanish patch on save / replace"
                );

        applySpanishPatchOnSaveCheckBox.setOpaque(false);

        applySpanishPatchOnSaveCheckBox.setFont(
                new Font(
                        Font.SANS_SERIF,
                        Font.PLAIN,
                        12
                )
        );

        applySpanishPatchOnSaveCheckBox.setForeground(
                textColor
        );

        applySpanishPatchOnSaveCheckBox.setToolTipText(
                "Applies the Spanish character compatibility patch "
                + "to the saved file without requiring a rebuild."
        );

        /*
     * Si el archivo fue abierto restaurando los kanjis
     * a caracteres españoles, activamos esta opción
     * automáticamente para que al guardarlo vuelva
     * a quedar parcheado.
         */
        applySpanishPatchOnSaveCheckBox.setSelected(
                restoreSpanishCharacters
        );

        JPanel saveButtons
                = new JPanel(
                        new FlowLayout(
                                FlowLayout.RIGHT,
                                8,
                                0
                        )
                );

        saveButtons.setOpaque(false);

        saveAsButton
                = createSecondaryButton(
                        "Save As..."
                );

        saveAsButton.addActionListener(
                event -> saveAs()
        );

        replaceButton
                = createSecondaryButton(
                        "Replace Current File"
                );

        replaceButton.addActionListener(
                event -> replaceCurrentFile()
        );

        saveButtons.add(saveAsButton);
        saveButtons.add(replaceButton);

        rightPanel.add(
                applySpanishPatchOnSaveCheckBox,
                BorderLayout.WEST
        );

        rightPanel.add(
                saveButtons,
                BorderLayout.EAST
        );

        panel.add(
                statusLabel,
                BorderLayout.CENTER
        );

        panel.add(
                rightPanel,
                BorderLayout.EAST
        );

        return panel;
    }

    private JButton createToolbarButton(
            String text
    ) {
        JButton button
                = new JButton(text);

        configureBasicButton(button);

        button.setBackground(
                new Color(
                        248,
                        249,
                        252
                )
        );

        button.setForeground(textColor);

        button.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(
                                borderColor,
                                1,
                                true
                        ),
                        new EmptyBorder(
                                7,
                                11,
                                7,
                                11
                        )
                )
        );

        return button;
    }

    private JButton createDangerButton(
            String text
    ) {
        JButton button
                = createToolbarButton(text);

        button.setForeground(dangerColor);

        return button;
    }

    private JButton createSecondaryButton(
            String text
    ) {
        JButton button
                = new JButton(text);

        configureBasicButton(button);

        button.setBackground(Color.WHITE);
        button.setForeground(textColor);

        button.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(
                                borderColor,
                                1,
                                true
                        ),
                        new EmptyBorder(
                                9,
                                15,
                                9,
                                15
                        )
                )
        );

        return button;
    }

    private JButton createPrimaryButton(
            String text
    ) {
        JButton button
                = new JButton(text);

        configureBasicButton(button);

        button.setBackground(primaryColor);
        button.setForeground(Color.WHITE);

        button.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(
                                primaryColor,
                                1,
                                true
                        ),
                        new EmptyBorder(
                                9,
                                16,
                                9,
                                16
                        )
                )
        );

        return button;
    }

    private void configureBasicButton(
            JButton button
    ) {
        button.setFont(
                new Font(
                        Font.SANS_SERIF,
                        Font.BOLD,
                        12
                )
        );

        button.setFocusPainted(false);

        button.setOpaque(true);
        button.setContentAreaFilled(true);

        button.setCursor(
                Cursor.getPredefinedCursor(
                        Cursor.HAND_CURSOR
                )
        );

        button.setMargin(
                new Insets(
                        6,
                        10,
                        6,
                        10
                )
        );
    }

    private void addSubtitleBefore() {
        stopCellEditing();

        int selectedRow
                = subtitleTable.getSelectedRow();

        int insertionIndex
                = selectedRow < 0
                        ? 0
                        : selectedRow;

        tableModel.insertSubtitle(
                insertionIndex,
                ""
        );

        selectAndEditRow(
                insertionIndex
        );

        setStatus(
                "New subtitle inserted at position "
                + insertionIndex
                + "."
        );
    }

    private void addSubtitleAfter() {
        stopCellEditing();

        int selectedRow
                = subtitleTable.getSelectedRow();

        int insertionIndex;

        if (selectedRow < 0) {
            insertionIndex
                    = tableModel.getRowCount();
        } else {
            insertionIndex
                    = selectedRow + 1;
        }

        tableModel.insertSubtitle(
                insertionIndex,
                ""
        );

        selectAndEditRow(
                insertionIndex
        );

        setStatus(
                "New subtitle inserted at position "
                + insertionIndex
                + "."
        );
    }

    private void deleteSelectedSubtitle() {
        stopCellEditing();

        int selectedRow
                = subtitleTable.getSelectedRow();

        if (selectedRow < 0) {
            showWarning(
                    "Select a subtitle to delete."
            );

            return;
        }

        String subtitle
                = GameTextCodec.toDisplayText(
                        document.getSubtitle(
                                selectedRow
                        )
                );

        String preview
                = subtitle.isBlank()
                ? "(empty subtitle)"
                : subtitle;

        if (preview.length() > 100) {
            preview
                    = preview.substring(
                            0,
                            100
                    )
                    + "...";
        }

        int answer
                = JOptionPane.showConfirmDialog(
                        this,
                        "Delete subtitle "
                        + selectedRow
                        + "?\n\n"
                        + preview,
                        "Delete Subtitle",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE
                );

        if (answer
                != JOptionPane.YES_OPTION) {

            return;
        }

        tableModel.removeSubtitle(
                selectedRow
        );

        int remainingRows
                = tableModel.getRowCount();

        if (remainingRows > 0) {
            int newSelection
                    = Math.min(
                            selectedRow,
                            remainingRows - 1
                    );

            subtitleTable.setRowSelectionInterval(
                    newSelection,
                    newSelection
            );
        }

        setStatus(
                "Subtitle "
                + selectedRow
                + " deleted."
        );
    }

    private void moveSelectedSubtitleUp() {
        stopCellEditing();

        int selectedRow
                = subtitleTable.getSelectedRow();

        if (selectedRow <= 0) {
            return;
        }

        int destinationRow
                = selectedRow - 1;

        tableModel.moveSubtitle(
                selectedRow,
                destinationRow
        );

        subtitleTable.setRowSelectionInterval(
                destinationRow,
                destinationRow
        );

        setStatus(
                "Subtitle moved to position "
                + destinationRow
                + "."
        );
    }

    private void moveSelectedSubtitleDown() {
        stopCellEditing();

        int selectedRow
                = subtitleTable.getSelectedRow();

        if (selectedRow < 0
                || selectedRow
                >= tableModel.getRowCount() - 1) {

            return;
        }

        int destinationRow
                = selectedRow + 1;

        tableModel.moveSubtitle(
                selectedRow,
                destinationRow
        );

        subtitleTable.setRowSelectionInterval(
                destinationRow,
                destinationRow
        );

        setStatus(
                "Subtitle moved to position "
                + destinationRow
                + "."
        );
    }

    private void selectAndEditRow(
            int row
    ) {
        subtitleTable.setRowSelectionInterval(
                row,
                row
        );

        subtitleTable.scrollRectToVisible(
                subtitleTable.getCellRect(
                        row,
                        1,
                        true
                )
        );

        SwingUtilities.invokeLater(
                () -> {
                    subtitleTable.editCellAt(
                            row,
                            1
                    );

                    if (subtitleTable.getEditorComponent()
                    != null) {

                        subtitleTable
                                .getEditorComponent()
                                .requestFocusInWindow();
                    }
                }
        );
    }

    private int writeGameTextFile(
            Path outputPath
    ) throws IOException {

        GameTextCodec.write(
                outputPath,
                document
        );

        if (!applySpanishPatchOnSaveCheckBox.isSelected()) {
            return 0;
        }

        /*
     * Parchea directamente el archivo recién guardado.
     *
     * Entrada y salida son la misma ruta.
     * false evita crear un respaldo .bak.
         */
        return SpanishTextPatcher.patchFile(
                outputPath,
                outputPath,
                false
        );
    }

    private void saveAs() {
        stopCellEditing();

        JFileChooser chooser
                = createSaveFileChooser();

        chooser.setDialogTitle(
                "Save modified game text"
        );

        chooser.setSelectedFile(
                currentPath
                        .getFileName()
                        .toFile()
        );

        if (chooser.showSaveDialog(this)
                != JFileChooser.APPROVE_OPTION) {

            return;
        }

        Path selectedPath
                = chooser
                        .getSelectedFile()
                        .toPath();

        selectedPath
                = ensureSupportedExtension(
                        selectedPath
                );

        if (Files.exists(selectedPath)) {
            int answer
                    = JOptionPane.showConfirmDialog(
                            this,
                            "The selected file already exists."
                            + "\n\nReplace it?",
                            "Replace File",
                            JOptionPane.YES_NO_OPTION,
                            JOptionPane.WARNING_MESSAGE
                    );

            if (answer
                    != JOptionPane.YES_OPTION) {

                return;
            }
        }

        try {
            int replacements
                    = writeGameTextFile(
                            selectedPath
                    );

            currentPath
                    = selectedPath
                            .toAbsolutePath()
                            .normalize();

            rememberDirectory(currentPath);
            updateDocumentInformation();

            String patchStatus;

            if (applySpanishPatchOnSaveCheckBox.isSelected()) {
                patchStatus
                        = "\n\nSpanish patch applied."
                        + "\nCharacter replacements: "
                        + replacements;
            } else {
                patchStatus
                        = "\n\nSpanish patch not applied.";
            }

            setStatus(
                    "Saved as "
                    + currentPath.getFileName()
                    + "."
            );

            JOptionPane.showMessageDialog(
                    this,
                    "The subtitle file was saved successfully."
                    + "\n\n"
                    + currentPath
                    + patchStatus,
                    "File Saved",
                    JOptionPane.INFORMATION_MESSAGE
            );

        } catch (Exception exception) {
            showError(
                    "The subtitle file could not be saved.",
                    exception
            );
        }
    }

    private void replaceCurrentFile() {
        stopCellEditing();

        int answer
                = JOptionPane.showConfirmDialog(
                        this,
                        "Replace the currently opened file?"
                        + "\n\n"
                        + currentPath,
                        "Replace Current File",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE
                );

        if (answer
                != JOptionPane.YES_OPTION) {

            return;
        }

        try {
            int replacements
                    = writeGameTextFile(
                            currentPath
                    );

            updateDocumentInformation();

            String patchStatus;

            if (applySpanishPatchOnSaveCheckBox.isSelected()) {
                patchStatus
                        = "\n\nSpanish patch applied."
                        + "\nCharacter replacements: "
                        + replacements;
            } else {
                patchStatus
                        = "\n\nSpanish patch not applied.";
            }

            setStatus(
                    "Current file replaced successfully."
            );

            JOptionPane.showMessageDialog(
                    this,
                    "The current file was replaced successfully."
                    + "\n\n"
                    + currentPath
                    + patchStatus,
                    "File Replaced",
                    JOptionPane.INFORMATION_MESSAGE
            );

        } catch (Exception exception) {
            showError(
                    "The current file could not be replaced.",
                    exception
            );
        }
    }

    private void createBackup(
            Path sourcePath
    ) throws IOException {

        if (!Files.exists(sourcePath)) {
            return;
        }

        Path backupPath
                = sourcePath.resolveSibling(
                        sourcePath
                                .getFileName()
                                .toString()
                        + ".bak"
                );

        Files.copy(
                sourcePath,
                backupPath,
                StandardCopyOption.REPLACE_EXISTING
        );
    }

    private JFileChooser createSaveFileChooser() {
        JFileChooser chooser
                = new JFileChooser();

        chooser.setFileSelectionMode(
                JFileChooser.FILES_ONLY
        );

        chooser.setMultiSelectionEnabled(false);

        chooser.setFileFilter(
                new FileNameExtensionFilter(
                        "Game text files (*.txt, *.bin)",
                        "txt",
                        "bin"
                )
        );

        Path lastDirectory
                = getLastDirectory();

        if (lastDirectory == null) {
            lastDirectory
                    = currentPath.getParent();
        }

        if (lastDirectory != null
                && Files.isDirectory(lastDirectory)) {

            chooser.setCurrentDirectory(
                    lastDirectory.toFile()
            );
        }

        return chooser;
    }

    private Path ensureSupportedExtension(
            Path path
    ) {
        String fileName
                = path
                        .getFileName()
                        .toString()
                        .toLowerCase();

        if (fileName.endsWith(".txt")
                || fileName.endsWith(".bin")) {

            return path;
        }

        return path.resolveSibling(
                path.getFileName()
                        .toString()
                + ".txt"
        );
    }

    private void updateDocumentInformation() {
        String currentFileName
                = currentPath.getFileName()
                        .toString();

        fileNameLabel.setText(
                currentPath.toString()
        );

        subtitleCountLabel.setText(
                document.getSubtitleCount()
                + (document.getSubtitleCount() == 1
                ? " subtitle"
                : " subtitles")
        );

        String modificationMarker
                = document.isModified()
                ? " *"
                : "";

        setTitle(
                WINDOW_TITLE
                + " - "
                + currentFileName
                + modificationMarker
        );
    }

    private void updateButtonStates() {
        int selectedRow
                = subtitleTable.getSelectedRow();

        int rowCount
                = tableModel.getRowCount();

        boolean hasSelection
                = selectedRow >= 0;

        deleteButton.setEnabled(hasSelection);

        moveUpButton.setEnabled(
                hasSelection
                && selectedRow > 0
        );

        moveDownButton.setEnabled(
                hasSelection
                && selectedRow < rowCount - 1
        );
    }

    private void stopCellEditing() {
        if (subtitleTable.isEditing()) {
            subtitleTable
                    .getCellEditor()
                    .stopCellEditing();
        }
    }

    private void configureClosingBehavior() {
        addWindowListener(
                new WindowAdapter() {

            @Override
            public void windowClosing(
                    WindowEvent event
            ) {
                attemptToClose();
            }
        }
        );
    }

    private void attemptToClose() {
        stopCellEditing();

        if (!document.isModified()) {
            dispose();
            return;
        }

        Object[] options = {
            "Save",
            "Discard",
            "Cancel"
        };

        int answer
                = JOptionPane.showOptionDialog(
                        this,
                        "There are unsaved changes.",
                        "Unsaved Changes",
                        JOptionPane.DEFAULT_OPTION,
                        JOptionPane.WARNING_MESSAGE,
                        null,
                        options,
                        options[0]
                );

        if (answer == 0) {
            replaceCurrentFile();

            if (!document.isModified()) {
                dispose();
            }

        } else if (answer == 1) {
            dispose();
        }
    }

    /**
     * Permite soltar otro .txt o .bin en la ventana. Si hay cambios pendientes,
     * pide confirmación.
     */
    private void configureFileDrop() {
        TransferHandler fileTransferHandler
                = new TransferHandler() {

            @Override
            public boolean canImport(
                    TransferSupport support
            ) {
                /*
                 * La tabla tiene su propio TransferHandler para filas.
                 * Este solamente se instala sobre el root pane.
                 */
                return support.isDataFlavorSupported(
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

                    Path droppedPath
                            = files
                                    .get(0)
                                    .toPath();

                    if (!isSupportedGameTextFile(
                            droppedPath
                    )) {
                        showWarning(
                                "Only .txt and .bin game text files "
                                + "can be opened here."
                        );

                        return false;
                    }

                    if (document.isModified()) {
                        int answer
                                = JOptionPane.showConfirmDialog(
                                        GameTextEditorFrame.this,
                                        "Discard the current unsaved changes "
                                        + "and open the dropped file?",
                                        "Open Another File",
                                        JOptionPane.YES_NO_OPTION,
                                        JOptionPane.WARNING_MESSAGE
                                );

                        if (answer
                                != JOptionPane.YES_OPTION) {

                            return false;
                        }
                    }

                    GameTextEditorFrame.open(
                            GameTextEditorFrame.this,
                            droppedPath,
                            restoreSpanishCharacters
                    );

                    dispose();

                    return true;

                } catch (Exception exception) {
                    showError(
                            "The dropped file could not be opened.",
                            exception
                    );

                    return false;
                }
            }
        };

        getRootPane().setTransferHandler(
                fileTransferHandler
        );
    }

    private boolean isSupportedGameTextFile(
            Path path
    ) {
        if (path == null
                || !Files.isRegularFile(path)
                || path.getFileName() == null) {

            return false;
        }

        String fileName
                = path
                        .getFileName()
                        .toString()
                        .toLowerCase();

        return fileName.endsWith(".txt")
                || fileName.endsWith(".bin");
    }

    private void rememberDirectory(
            Path selectedPath
    ) {
        if (selectedPath == null) {
            return;
        }

        Path normalizedPath
                = selectedPath
                        .toAbsolutePath()
                        .normalize();

        Path directory
                = Files.isDirectory(normalizedPath)
                ? normalizedPath
                : normalizedPath.getParent();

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
            return Path.of(storedDirectory);

        } catch (Exception exception) {
            return null;
        }
    }

    private void setStatus(
            String status
    ) {
        statusLabel.setText(status);
        updateDocumentInformation();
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
        JOptionPane.showMessageDialog(
                this,
                message
                + "\n\n"
                + safeMessage(exception),
                "Operation Failed",
                JOptionPane.ERROR_MESSAGE
        );
    }

    private static String safeMessage(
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
}
