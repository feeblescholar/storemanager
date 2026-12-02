package com.feeblescholar.storemanager.ui;

import javax.swing.DefaultCellEditor;
import javax.swing.JComponent;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.LineBorder;
import java.awt.Color;
import java.awt.Component;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * JTable has no default editor for {@link LocalDate}. Accepts <i>yyyy-mm-dd</i>, an empty cell means null.
 */
public class LocalDateCellEditor extends DefaultCellEditor {
    public LocalDateCellEditor() {
        super(new JTextField());
    }

    @Override
    public Object getCellEditorValue() {
        String text = ((JTextField) getComponent()).getText().strip();
        return text.isEmpty() ? null : LocalDate.parse(text);
    }

    @Override
    public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
        JTextField field = (JTextField) super.getTableCellEditorComponent(table, value, isSelected, row, column);
        field.setBorder(new LineBorder(Color.BLACK));
        field.setText(value == null ? "" : value.toString());
        return field;
    }

    /**
     * Keeps the editor open with a red border on an invalid date, like JTable does with numbers.
     */
    @Override
    public boolean stopCellEditing() {
        try {
            getCellEditorValue();
        }
        catch (DateTimeParseException e) {
            ((JComponent) getComponent()).setBorder(new LineBorder(Color.RED));
            return false;
        }
        return super.stopCellEditing();
    }
}
