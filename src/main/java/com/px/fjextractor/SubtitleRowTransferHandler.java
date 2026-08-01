package com.px.fjextractor;

import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import javax.swing.JComponent;
import javax.swing.JTable;
import javax.swing.TransferHandler;

/**
 * Permite reordenar subtítulos arrastrando filas
 * dentro de la misma JTable.
 */
public final class SubtitleRowTransferHandler
        extends TransferHandler {

    private static final DataFlavor ROW_FLAVOR
            = new DataFlavor(
                    Integer.class,
                    "Subtitle row"
            );

    private final JTable table;
    private final GameSubtitleTableModel model;

    private int sourceRow = -1;

    public SubtitleRowTransferHandler(
            JTable table,
            GameSubtitleTableModel model
    ) {
        this.table = table;
        this.model = model;
    }

    @Override
    protected Transferable createTransferable(
            JComponent component
    ) {
        sourceRow
                = table.getSelectedRow();

        if (sourceRow < 0) {
            return null;
        }

        return new RowTransferable(
                sourceRow
        );
    }

    @Override
    public int getSourceActions(
            JComponent component
    ) {
        return MOVE;
    }

    @Override
    public boolean canImport(
            TransferSupport support
    ) {
        if (!support.isDrop()) {
            return false;
        }

        if (!support.isDataFlavorSupported(
                ROW_FLAVOR
        )) {
            return false;
        }

        return support.getComponent() == table;
    }

    @Override
    public boolean importData(
            TransferSupport support
    ) {
        if (!canImport(support)) {
            return false;
        }

        try {
            JTable.DropLocation dropLocation
                    = (JTable.DropLocation)
                    support.getDropLocation();

            int targetRow
                    = dropLocation.getRow();

            int rowCount
                    = model.getRowCount();

            if (rowCount == 0
                    || sourceRow < 0) {

                return false;
            }

            /*
             * JTable puede indicar rowCount cuando se suelta
             * debajo de la última fila.
             */
            if (targetRow >= rowCount) {
                targetRow = rowCount - 1;
            }

            if (targetRow < 0) {
                targetRow = 0;
            }

            if (targetRow == sourceRow) {
                return false;
            }

            model.moveSubtitle(
                    sourceRow,
                    targetRow
            );

            table.setRowSelectionInterval(
                    targetRow,
                    targetRow
            );

            table.scrollRectToVisible(
                    table.getCellRect(
                            targetRow,
                            0,
                            true
                    )
            );

            sourceRow = targetRow;

            return true;

        } catch (Exception exception) {
            return false;
        }
    }

    @Override
    protected void exportDone(
            JComponent source,
            Transferable data,
            int action
    ) {
        sourceRow = -1;
    }

    private static final class RowTransferable
            implements Transferable {

        private final Integer row;

        private RowTransferable(
                Integer row
        ) {
            this.row = row;
        }

        @Override
        public DataFlavor[] getTransferDataFlavors() {
            return new DataFlavor[]{
                ROW_FLAVOR
            };
        }

        @Override
        public boolean isDataFlavorSupported(
                DataFlavor flavor
        ) {
            return ROW_FLAVOR.equals(flavor);
        }

        @Override
        public Object getTransferData(
                DataFlavor flavor
        ) {
            if (!isDataFlavorSupported(flavor)) {
                throw new IllegalArgumentException(
                        "Unsupported data flavor."
                );
            }

            return row;
        }
    }
}