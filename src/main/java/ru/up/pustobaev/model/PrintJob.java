package ru.up.pustobaev.model;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.StringProperty;
import javafx.beans.property.SimpleStringProperty;

public class PrintJob {
    private final IntegerProperty weightGrams = new SimpleIntegerProperty();
    private final IntegerProperty jobID = new SimpleIntegerProperty();
    private final IntegerProperty userID = new SimpleIntegerProperty();
    private final IntegerProperty modelID = new SimpleIntegerProperty();
    private final IntegerProperty printerID = new SimpleIntegerProperty();
    private final IntegerProperty materialID = new SimpleIntegerProperty();
    private final IntegerProperty progress = new SimpleIntegerProperty();
    private final StringProperty jobStatus = new SimpleStringProperty();
    private final StringProperty startTime = new SimpleStringProperty();
    private final StringProperty endTime = new SimpleStringProperty();
    // display names
    private final StringProperty userName = new SimpleStringProperty();
    private final StringProperty modelName = new SimpleStringProperty();
    private final StringProperty printerName = new SimpleStringProperty();
    private final StringProperty materialInfo = new SimpleStringProperty();

    public PrintJob() {}

    public int getJobID() { return jobID.get(); }
    public void setJobID(int v) { jobID.set(v); }
    public IntegerProperty jobIDProperty() { return jobID; }

    public int getUserID() { return userID.get(); }
    public void setUserID(int v) { userID.set(v); }
    public IntegerProperty userIDProperty() { return userID; }

    public int getModelID() { return modelID.get(); }
    public void setModelID(int v) { modelID.set(v); }
    public IntegerProperty modelIDProperty() { return modelID; }

    public int getPrinterID() { return printerID.get(); }
    public void setPrinterID(int v) { printerID.set(v); }
    public IntegerProperty printerIDProperty() { return printerID; }

    public int getMaterialID() { return materialID.get(); }
    public void setMaterialID(int v) { materialID.set(v); }
    public IntegerProperty materialIDProperty() { return materialID; }

    public int getProgress() { return progress.get(); }
    public void setProgress(int v) { progress.set(v); }
    public IntegerProperty progressProperty() { return progress; }

    public String getJobStatus() { return jobStatus.get(); }
    public void setJobStatus(String v) { jobStatus.set(v); }
    public StringProperty jobStatusProperty() { return jobStatus; }

    public String getStartTime() { return startTime.get(); }
    public void setStartTime(String v) { startTime.set(v); }
    public StringProperty startTimeProperty() { return startTime; }

    public String getEndTime() { return endTime.get(); }
    public void setEndTime(String v) { endTime.set(v); }
    public StringProperty endTimeProperty() { return endTime; }

    public String getUserName() { return userName.get(); }
    public void setUserName(String v) { userName.set(v); }
    public StringProperty userNameProperty() { return userName; }

    public String getModelName() { return modelName.get(); }
    public void setModelName(String v) { modelName.set(v); }
    public StringProperty modelNameProperty() { return modelName; }

    public String getPrinterName() { return printerName.get(); }
    public void setPrinterName(String v) { printerName.set(v); }
    public StringProperty printerNameProperty() { return printerName; }

    public String getMaterialInfo() { return materialInfo.get(); }
    public void setMaterialInfo(String v) { materialInfo.set(v); }
    public StringProperty materialInfoProperty() { return materialInfo; }

    public int getWeightGrams() { return weightGrams.get(); }
    public void setWeightGrams(int v) { weightGrams.set(v); }
    public IntegerProperty weightGramsProperty() { return weightGrams; }
}
