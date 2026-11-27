package ru.up.pustobaev.model;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.StringProperty;
import javafx.beans.property.SimpleStringProperty;

public final class PrinterSpec {
    private final IntegerProperty specID = new SimpleIntegerProperty();
    private final StringProperty brand = new SimpleStringProperty();
    private final StringProperty modelName = new SimpleStringProperty();
    private final IntegerProperty printSpeedMax = new SimpleIntegerProperty();

    public PrinterSpec() {}
    public PrinterSpec(int specID, String brand, String modelName, int printSpeedMax) {
        setSpecID(specID); setBrand(brand); setModelName(modelName); setPrintSpeedMax(printSpeedMax);
    }

    public int getSpecID() { return specID.get(); }
    public void setSpecID(int v) { specID.set(v); }
    public IntegerProperty specIDProperty() { return specID; }

    public String getBrand() { return brand.get(); }
    public void setBrand(String v) { brand.set(v); }
    public StringProperty brandProperty() { return brand; }

    public String getModelName() { return modelName.get(); }
    public void setModelName(String v) { modelName.set(v); }
    public StringProperty modelNameProperty() { return modelName; }

    public int getPrintSpeedMax() { return printSpeedMax.get(); }
    public void setPrintSpeedMax(int v) { printSpeedMax.set(v); }
    public IntegerProperty printSpeedMaxProperty() { return printSpeedMax; }
}
