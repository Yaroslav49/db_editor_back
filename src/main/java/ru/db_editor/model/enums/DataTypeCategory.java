package ru.db_editor.model.enums;

public enum DataTypeCategory {
    NUMERIC(1),
    STRING(2),
    DATE(3),
    BOOLEAN(4);

    private final int id;

    DataTypeCategory(int id) {
        this.id = id;
    }

    public int getId() {
        return id;
    }

    public static DataTypeCategory fromId(int id) {
        for (DataTypeCategory category : values()) {
            if (category.id == id) {
                return category;
            }
        }
        throw new IllegalArgumentException("Unknown data type category id: " + id);
    }
}
