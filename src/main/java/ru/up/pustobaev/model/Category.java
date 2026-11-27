package ru.up.pustobaev.model;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.StringProperty;
import javafx.beans.property.SimpleStringProperty;

public final class Category {
    private final IntegerProperty categoryID = new SimpleIntegerProperty();
    private final StringProperty categoryName = new SimpleStringProperty();

    public Category() {}
    public Category(int categoryID, String categoryName) {
        setCategoryID(categoryID); setCategoryName(categoryName);
    }

    public int getCategoryID() { return categoryID.get(); }
    public void setCategoryID(int v) { categoryID.set(v); }
    public IntegerProperty categoryIDProperty() { return categoryID; }

    public String getCategoryName() { return categoryName.get(); }
    public void setCategoryName(String v) { categoryName.set(v); }
    public StringProperty categoryNameProperty() { return categoryName; }

    @Override
    public String toString() { return categoryName.get(); }
}
