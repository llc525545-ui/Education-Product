package ru.up.pustobaev.model;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.StringProperty;
import javafx.beans.property.SimpleStringProperty;

public final class Model3D {
    private final IntegerProperty modelID = new SimpleIntegerProperty();
    private final StringProperty modelName = new SimpleStringProperty();
    private final IntegerProperty volumeCM3 = new SimpleIntegerProperty();
    private final IntegerProperty weightGrams = new SimpleIntegerProperty();
    private final IntegerProperty categoryID = new SimpleIntegerProperty();
    private final IntegerProperty authorID = new SimpleIntegerProperty();
    private final StringProperty categoryName = new SimpleStringProperty();
    private final StringProperty authorName = new SimpleStringProperty();
    private final StringProperty filePath = new SimpleStringProperty();
    private final StringProperty moderationStatus = new SimpleStringProperty();

    public Model3D() {}
    public Model3D(int modelID, String modelName, int volumeCM3, int weightGrams,
                   int categoryID, int authorID, String categoryName, String authorName) {
        setModelID(modelID); setModelName(modelName); setVolumeCM3(volumeCM3);
        setWeightGrams(weightGrams); setCategoryID(categoryID); setAuthorID(authorID);
        setCategoryName(categoryName); setAuthorName(authorName);
    }

    public int getModelID() { return modelID.get(); }
    public void setModelID(int v) { modelID.set(v); }
    public IntegerProperty modelIDProperty() { return modelID; }

    public String getModelName() { return modelName.get(); }
    public void setModelName(String v) { modelName.set(v); }
    public StringProperty modelNameProperty() { return modelName; }

    public int getVolumeCM3() { return volumeCM3.get(); }
    public void setVolumeCM3(int v) { volumeCM3.set(v); }
    public IntegerProperty volumeCM3Property() { return volumeCM3; }

    public int getWeightGrams() { return weightGrams.get(); }
    public void setWeightGrams(int v) { weightGrams.set(v); }
    public IntegerProperty weightGramsProperty() { return weightGrams; }

    public int getCategoryID() { return categoryID.get(); }
    public void setCategoryID(int v) { categoryID.set(v); }
    public IntegerProperty categoryIDProperty() { return categoryID; }

    public int getAuthorID() { return authorID.get(); }
    public void setAuthorID(int v) { authorID.set(v); }
    public IntegerProperty authorIDProperty() { return authorID; }

    public String getCategoryName() { return categoryName.get(); }
    public void setCategoryName(String v) { categoryName.set(v); }
    public StringProperty categoryNameProperty() { return categoryName; }

    public String getAuthorName() { return authorName.get(); }
    public void setAuthorName(String v) { authorName.set(v); }
    public StringProperty authorNameProperty() { return authorName; }

    public String getFilePath() { return filePath.get(); }
    public void setFilePath(String v) { filePath.set(v); }
    public StringProperty filePathProperty() { return filePath; }

    public String getModerationStatus() { return moderationStatus.get(); }
    public void setModerationStatus(String v) { moderationStatus.set(v); }
    public StringProperty moderationStatusProperty() { return moderationStatus; }
}