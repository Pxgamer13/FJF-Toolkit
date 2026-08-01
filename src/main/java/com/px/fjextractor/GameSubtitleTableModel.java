package com.px.fjextractor;

import Utils.GameTextCodec;
import Utils.GameTextDocument;

import java.util.Objects;
import javax.swing.table.AbstractTableModel;

/**
 * Modelo de tabla para mostrar y editar los subtítulos de un GameTextDocument.
 */
public final class GameSubtitleTableModel
        extends AbstractTableModel {

    private static final String[] COLUMN_NAMES = {
        "#",
        "Subtitle"
    };

    private final GameTextDocument document;

    public GameSubtitleTableModel(
            GameTextDocument document
    ) {
        this.document = Objects.requireNonNull(
                document,
                "The document cannot be null."
        );
    }

    @Override
    public int getRowCount() {
        return document.getSubtitleCount();
    }

    @Override
    public int getColumnCount() {
        return COLUMN_NAMES.length;
    }

    @Override
    public String getColumnName(
            int column
    ) {
        return COLUMN_NAMES[column];
    }

    @Override
    public Class<?> getColumnClass(
            int columnIndex
    ) {
        if (columnIndex == 0) {
            return Integer.class;
        }

        return String.class;
    }

    @Override
    public boolean isCellEditable(
            int rowIndex,
            int columnIndex
    ) {
        /*
         * La numeración no se edita.
         * Solamente el texto.
         */
        return columnIndex == 1;
    }

    @Override
    public Object getValueAt(
            int rowIndex,
            int columnIndex
    ) {
        if (columnIndex == 0) {
            return rowIndex;
        }

        String gameText
                = document.getSubtitle(
                        rowIndex
                );

        return GameTextCodec.toDisplayText(
                gameText
        );
    }

    @Override
    public void setValueAt(
            Object value,
            int rowIndex,
            int columnIndex
    ) {
        if (columnIndex != 1) {
            return;
        }

        String displayText
                = value == null
                        ? ""
                        : value.toString();

        String gameText
                = GameTextCodec.fromDisplayText(
                        displayText
                );

        document.setSubtitle(
                rowIndex,
                gameText
        );

        fireTableCellUpdated(
                rowIndex,
                columnIndex
        );
    }

    public GameTextDocument getDocument() {
        return document;
    }

    public void insertSubtitle(
            int index,
            String subtitle
    ) {
        document.insertSubtitle(
                index,
                subtitle
        );

        fireTableRowsInserted(
                index,
                index
        );

        /*
         * Actualiza la numeración de las filas siguientes.
         */
        if (index + 1 < getRowCount()) {
            fireTableRowsUpdated(
                    index + 1,
                    getRowCount() - 1
            );
        }
    }

    public void addSubtitle(
            String subtitle
    ) {
        int newIndex
                = document.getSubtitleCount();

        document.addSubtitle(subtitle);

        fireTableRowsInserted(
                newIndex,
                newIndex
        );
    }

    public void removeSubtitle(
            int index
    ) {
        document.removeSubtitle(index);

        fireTableRowsDeleted(
                index,
                index
        );

        if (index < getRowCount()) {
            fireTableRowsUpdated(
                    index,
                    getRowCount() - 1
            );
        }
    }

    public void moveSubtitle(
            int fromIndex,
            int toIndex
    ) {
        if (fromIndex == toIndex) {
            return;
        }

        document.moveSubtitle(
                fromIndex,
                toIndex
        );

        int firstChanged
                = Math.min(
                        fromIndex,
                        toIndex
                );

        int lastChanged
                = Math.max(
                        fromIndex,
                        toIndex
                );

        fireTableRowsUpdated(
                firstChanged,
                lastChanged
        );
    }

    public void refreshAll() {
        fireTableDataChanged();
    }
}
