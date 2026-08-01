package com.px.fjextractor;

import java.awt.Component;
import java.awt.FontMetrics;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import javax.swing.AbstractAction;
import javax.swing.AbstractCellEditor;
import javax.swing.BorderFactory;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;

/**
 * Renderer y editor multilínea para la columna de subtítulos.
 *
 * Enter:
 *     inserta un salto de línea.
 *
 * Ctrl + Enter:
 *     confirma la edición.
 *
 * Escape:
 *     cancela la edición.
 */
public final class MultiLineSubtitleCell
        extends AbstractCellEditor
        implements TableCellRenderer, TableCellEditor {

    private static final int MINIMUM_ROW_HEIGHT = 32;
    private static final int VERTICAL_PADDING = 12;

    private final JTextArea rendererArea;
    private final JTextArea editorArea;

    private JTable editingTable;
    private int editingRow = -1;

    public MultiLineSubtitleCell() {
        rendererArea = createTextArea();
        editorArea = createTextArea();

        configureEditorKeys();
        configureEditorHeightUpdates();
    }

    private JTextArea createTextArea() {
        JTextArea textArea
                = new JTextArea();

        /*
         * No activamos el ajuste automático de línea.
         *
         * Solamente se mostrarán los saltos que realmente
         * existen en el texto del juego.
         */
        textArea.setLineWrap(false);
        textArea.setWrapStyleWord(false);

        textArea.setOpaque(true);

        textArea.setMargin(
                new Insets(
                        6,
                        8,
                        6,
                        8
                )
        );

        return textArea;
    }

    private void configureEditorKeys() {
        /*
         * Ctrl + Enter confirma la edición.
         *
         * Enter permanece libre para insertar saltos
         * de línea normales en el JTextArea.
         */
        editorArea
                .getInputMap()
                .put(
                        KeyStroke.getKeyStroke(
                                KeyEvent.VK_ENTER,
                                InputEvent.CTRL_DOWN_MASK
                        ),
                        "commitSubtitle"
                );

        editorArea
                .getActionMap()
                .put(
                        "commitSubtitle",
                        new AbstractAction() {

                    @Override
                    public void actionPerformed(
                            ActionEvent event
                    ) {
                        stopCellEditing();
                    }
                }
                );

        /*
         * Escape descarta la modificación actual.
         */
        editorArea
                .getInputMap()
                .put(
                        KeyStroke.getKeyStroke(
                                KeyEvent.VK_ESCAPE,
                                0
                        ),
                        "cancelSubtitle"
                );

        editorArea
                .getActionMap()
                .put(
                        "cancelSubtitle",
                        new AbstractAction() {

                    @Override
                    public void actionPerformed(
                            ActionEvent event
                    ) {
                        cancelCellEditing();
                    }
                }
                );
    }

    private void configureEditorHeightUpdates() {
        editorArea
                .getDocument()
                .addDocumentListener(
                        new DocumentListener() {

                    @Override
                    public void insertUpdate(
                            DocumentEvent event
                    ) {
                        updateEditingRowHeight();
                    }

                    @Override
                    public void removeUpdate(
                            DocumentEvent event
                    ) {
                        updateEditingRowHeight();
                    }

                    @Override
                    public void changedUpdate(
                            DocumentEvent event
                    ) {
                        updateEditingRowHeight();
                    }
                }
                );
    }

    @Override
    public Component getTableCellRendererComponent(
            JTable table,
            Object value,
            boolean isSelected,
            boolean hasFocus,
            int row,
            int column
    ) {
        configureAreaForTable(
                rendererArea,
                table
        );

        rendererArea.setText(
                value == null
                        ? ""
                        : value.toString()
        );

        if (isSelected) {
            rendererArea.setForeground(
                    table.getSelectionForeground()
            );

            rendererArea.setBackground(
                    table.getSelectionBackground()
            );

        } else {
            rendererArea.setForeground(
                    table.getForeground()
            );

            rendererArea.setBackground(
                    table.getBackground()
            );
        }

        if (hasFocus) {
            rendererArea.setBorder(
                    BorderFactory.createCompoundBorder(
                            BorderFactory.createLineBorder(
                                    table.getSelectionBackground()
                            ),
                            BorderFactory.createEmptyBorder(
                                    5,
                                    7,
                                    5,
                                    7
                            )
                    )
            );

        } else {
            rendererArea.setBorder(
                    BorderFactory.createEmptyBorder(
                            6,
                            8,
                            6,
                            8
                    )
            );
        }

        updateRowHeight(
                table,
                row,
                rendererArea
        );

        return rendererArea;
    }

    @Override
    public Component getTableCellEditorComponent(
            JTable table,
            Object value,
            boolean isSelected,
            int row,
            int column
    ) {
        editingTable = table;
        editingRow = row;

        configureAreaForTable(
                editorArea,
                table
        );

        editorArea.setForeground(
                table.getSelectionForeground()
        );

        editorArea.setBackground(
                table.getSelectionBackground()
        );

        editorArea.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(
                                table.getSelectionBackground()
                        ),
                        BorderFactory.createEmptyBorder(
                                5,
                                7,
                                5,
                                7
                        )
                )
        );

        editorArea.setText(
                value == null
                        ? ""
                        : value.toString()
        );

        updateRowHeight(
                table,
                row,
                editorArea
        );

        SwingUtilities.invokeLater(
                () -> {
                    editorArea.requestFocusInWindow();
                    editorArea.setCaretPosition(
                            editorArea.getText().length()
                    );
                }
        );

        return editorArea;
    }

    @Override
    public Object getCellEditorValue() {
        return editorArea.getText();
    }

    @Override
    public boolean stopCellEditing() {
        boolean stopped
                = super.stopCellEditing();

        clearEditingInformation();

        return stopped;
    }

    @Override
    public void cancelCellEditing() {
        super.cancelCellEditing();
        clearEditingInformation();
    }

    private void configureAreaForTable(
            JTextArea textArea,
            JTable table
    ) {
        textArea.setFont(
                table.getFont()
        );

        textArea.setEnabled(
                table.isEnabled()
        );
    }

    private void updateEditingRowHeight() {
        if (editingTable == null
                || editingRow < 0
                || editingRow >= editingTable.getRowCount()) {

            return;
        }

        SwingUtilities.invokeLater(
                () -> {
                    if (editingTable != null
                            && editingRow >= 0
                            && editingRow
                            < editingTable.getRowCount()) {

                        updateRowHeight(
                                editingTable,
                                editingRow,
                                editorArea
                        );
                    }
                }
        );
    }

    private void updateRowHeight(
            JTable table,
            int row,
            JTextArea textArea
    ) {
        if (row < 0
                || row >= table.getRowCount()) {

            return;
        }

        FontMetrics metrics
                = textArea.getFontMetrics(
                        textArea.getFont()
                );

        int lineCount
                = Math.max(
                        1,
                        textArea.getLineCount()
                );

        int desiredHeight
                = Math.max(
                        MINIMUM_ROW_HEIGHT,
                        lineCount
                        * metrics.getHeight()
                        + VERTICAL_PADDING
                );

        if (table.getRowHeight(row)
                != desiredHeight) {

            table.setRowHeight(
                    row,
                    desiredHeight
            );
        }
    }

    private void clearEditingInformation() {
        editingTable = null;
        editingRow = -1;
    }
}