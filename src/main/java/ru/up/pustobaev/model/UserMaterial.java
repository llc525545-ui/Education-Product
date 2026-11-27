package ru.up.pustobaev.model;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.StringProperty;
import javafx.beans.property.SimpleStringProperty;

public final class UserMaterial {
    private final IntegerProperty materialID = new SimpleIntegerProperty();
    private final IntegerProperty ownerID = new SimpleIntegerProperty();
    private final StringProperty materialType = new SimpleStringProperty();
    private final StringProperty color = new SimpleStringProperty();
    private final IntegerProperty remainingGrams = new SimpleIntegerProperty();
    private final StringProperty ownerName = new SimpleStringProperty();

    public UserMaterial() {}
    public UserMaterial(int materialID, int ownerID, String materialType,
                        String color, int remainingGrams, String ownerName) {
        setMaterialID(materialID); setOwnerID(ownerID); setMaterialType(materialType);
        setColor(color); setRemainingGrams(remainingGrams); setOwnerName(ownerName);
    }

    public int getMaterialID() { return materialID.get(); }
    public void setMaterialID(int v) { materialID.set(v); }
    public IntegerProperty materialIDProperty() { return materialID; }

    public int getOwnerID() { return ownerID.get(); }
    public void setOwnerID(int v) { ownerID.set(v); }
    public IntegerProperty ownerIDProperty() { return ownerID; }

    public String getMaterialType() { return materialType.get(); }
    public void setMaterialType(String v) { materialType.set(v); }
    public StringProperty materialTypeProperty() { return materialType; }

    public String getColor() { return color.get(); }
    public void setColor(String v) { color.set(v); }
    public StringProperty colorProperty() { return color; }

    public int getRemainingGrams() { return remainingGrams.get(); }
    public void setRemainingGrams(int v) { remainingGrams.set(v); }
    public IntegerProperty remainingGramsProperty() { return remainingGrams; }

    public String getOwnerName() { return ownerName.get(); }
    public void setOwnerName(String v) { ownerName.set(v); }
    public StringProperty ownerNameProperty() { return ownerName; }
}
