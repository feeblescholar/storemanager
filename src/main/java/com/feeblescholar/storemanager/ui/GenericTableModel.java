package com.feeblescholar.storemanager.ui;

import javax.swing.table.AbstractTableModel;
import java.lang.invoke.MethodType;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Displays a list of records, one component per column. <br>
 * Records are immutable, so editing a cell creates a new record with the edited component and hands it to the
 * updater (e.g. a facade's update method). The row is only replaced if the updater succeeds.
 */
public class GenericTableModel<T extends Record> extends AbstractTableModel {
    private final transient List<T> data;
    private final transient RecordComponent[] referenceRecord;
    private final transient List<String> columnNames;
    private final transient Constructor<T> canonicalConstructor;
    private final transient Set<String> editableComponents;
    private final transient Consumer<T> updater;

    /**
     * Creates a read-only table model.
     */
    public GenericTableModel(Class<T> referenceClass, List<T> data, List<String> columnNames) {
        this(referenceClass, data, columnNames, Set.of(), row -> {});
    }

    /**
     * @param editableComponents The names of the record components that can be edited (e.g. <i>"name"</i>).
     * @param updater Called with the edited record. If it throws, the row is left unchanged.
     */
    public GenericTableModel(Class<T> referenceClass, List<T> data, List<String> columnNames,
                             Set<String> editableComponents, Consumer<T> updater) {
        super();
        this.data = new ArrayList<>(data);
        this.referenceRecord = referenceClass.getRecordComponents();
        this.columnNames = columnNames;
        this.editableComponents = editableComponents;
        this.updater = updater;
        if (referenceRecord.length != columnNames.size()) {
            throw new IllegalArgumentException("Column name list length doesn't match the record length.");
        }
        List<String> componentNames = Arrays.stream(referenceRecord).map(RecordComponent::getName).toList();
        if (!new HashSet<>(componentNames).containsAll(editableComponents)) {
            throw new IllegalArgumentException("Unknown editable component(s): " + editableComponents);
        }
        try {
            canonicalConstructor = referenceClass.getDeclaredConstructor(
                    Arrays.stream(referenceRecord).map(RecordComponent::getType).toArray(Class<?>[]::new));
        }
        catch (NoSuchMethodException e) {
            throw new IllegalArgumentException("Record has no canonical constructor: " + referenceClass.getName(), e);
        }
    }

    public T getRow(int rowIndex) {
        return data.get(rowIndex);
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
        }
        catch (IllegalAccessException | InvocationTargetException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Primitives are boxed, as JTable picks its renderers and editors by class (e.g. a checkbox for Boolean).
     */
    @Override
    public Class<?> getColumnClass(int columnIndex) {
        return MethodType.methodType(referenceRecord[columnIndex].getType()).wrap().returnType();
    }

    @Override
    public String getColumnName(int column) {
        return columnNames.get(column);
    }

    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) {
        return editableComponents.contains(referenceRecord[columnIndex].getName());
    }

    @Override
    public void setValueAt(Object aValue, int rowIndex, int columnIndex) {
        if (Objects.equals(getValueAt(rowIndex, columnIndex), aValue)) {
            return;
        }
        Object[] components = new Object[referenceRecord.length];
        for (int i = 0; i < components.length; i++) {
            components[i] = i == columnIndex ? aValue : getValueAt(rowIndex, i);
        }

        T edited;
        try {
            edited = canonicalConstructor.newInstance(components);
        }
        catch (InstantiationException | IllegalAccessException e) {
            throw new RuntimeException(e);
        }
        catch (InvocationTargetException e) {
            // Rethrow what the record's constructor threw, not the reflection wrapper
            if (e.getCause() instanceof RuntimeException cause) {
                throw cause;
            }
            throw new RuntimeException(e.getCause());
        }

        updater.accept(edited);
        data.set(rowIndex, edited);
        fireTableRowsUpdated(rowIndex, rowIndex);
    }
}
