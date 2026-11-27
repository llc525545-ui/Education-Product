package ru.up.pustobaev.model;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.StringProperty;
import javafx.beans.property.SimpleStringProperty;

public final class UserPrinter {
    private final IntegerProperty printSpeedMax = new SimpleIntegerProperty();
    private final IntegerProperty printerID = new SimpleIntegerProperty();
    private final IntegerProperty specID = new SimpleIntegerProperty();
    private final IntegerProperty ownerID = new SimpleIntegerProperty();
    private final StringProperty printerStatus = new SimpleStringProperty();
    private final StringProperty specName = new SimpleStringProperty();
    private final StringProperty ownerName = new SimpleStringProperty();

    public UserPrinter() {}
    public UserPrinter(int printerID, int specID, int ownerID, String printerStatus,
                       String specName, String ownerName) {
        setPrinterID(printerID); setSpecID(specID); setOwnerID(ownerID);
        setPrinterStatus(printerStatus); setSpecName(specName); setOwnerName(ownerName);
    }

    public int getPrinterID() { return printerID.get(); }
    public void setPrinterID(int v) { printerID.set(v); }
    public IntegerProperty printerIDProperty() { return printerID; }

    public int getSpecID() { return specID.get(); }
    public void setSpecID(int v) { specID.set(v); }
    public IntegerProperty specIDProperty() { return specID; }

    public int getOwnerID() { return ownerID.get(); }
    public void setOwnerID(int v) { ownerID.set(v); }
    public IntegerProperty ownerIDProperty() { return ownerID; }

    public String getPrinterStatus() { return printerStatus.get(); }
    public void setPrinterStatus(String v) { printerStatus.set(v); }
    public StringProperty printerStatusProperty() { return printerStatus; }

    public String getSpecName() { return specName.get(); }
    public void setSpecName(String v) { specName.set(v); }
    public StringProperty specNameProperty() { return specName; }

    public String getOwnerName() { return ownerName.get(); }
    public void setOwnerName(String v) { ownerName.set(v); }
    public StringProperty ownerNameProperty() { return ownerName; }

    public int getPrintSpeedMax() { return printSpeedMax.get(); }
    public void setPrintSpeedMax(int v) { printSpeedMax.set(v); }
    public IntegerProperty printSpeedMaxProperty() { return printSpeedMax; }
}
