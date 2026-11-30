package com.feeblescholar.ui;

import javax.swing.table.AbstractTableModel;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.RecordComponent;
import java.util.List;

public class GenericTableModel<T extends Record> extends AbstractTableModel {
    private final transient List<T> data;
    private final transient RecordComponent[] referenceRecord;
    private final transient List<String> columnNames;

    public GenericTableModel(Class<T> referenceClass, List<T> data, List<String> columnNames) {
        super();
        this.data = data;
        this.referenceRecord = referenceClass.getRecordComponents();
        this.columnNames = columnNames;
        if (referenceRecord.length != columnNames.size()) {
            throw new IllegalArgumentException("Column name list length doesn't match the record length.");
        }
    }

    @Override
    public int getRowCount() {
        return data.size();
    }

    @Override
    public int getColumnCount() {
        return referenceRecord.length;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        try {
            return referenceRecord[columnIndex].getAccessor().invoke(data.get(rowIndex));
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        return referenceRecord[columnIndex].getClass();
    }

    @Override
    public String getColumnName(int column) {
        return columnNames.get(column);
    }
}
