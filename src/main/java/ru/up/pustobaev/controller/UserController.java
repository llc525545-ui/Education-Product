package ru.up.pustobaev.controller;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;
import javafx.util.StringConverter;
import ru.up.pustobaev.dao.CategoryDAO;
import ru.up.pustobaev.dao.Model3DDAO;
import ru.up.pustobaev.dao.PrintJobDAO;
import ru.up.pustobaev.dao.PrinterSpecDAO;
import ru.up.pustobaev.dao.UserDAO;
import ru.up.pustobaev.dao.UserMaterialDAO;
import ru.up.pustobaev.dao.UserPrinterDAO;
import ru.up.pustobaev.exception.DataAccessException;
import ru.up.pustobaev.exception.ValidationException;
import ru.up.pustobaev.model.Category;
import ru.up.pustobaev.model.Model3D;
import ru.up.pustobaev.model.PrintJob;
import ru.up.pustobaev.model.PrinterSpec;
import ru.up.pustobaev.model.UserMaterial;
import ru.up.pustobaev.model.UserPrinter;
import ru.up.pustobaev.service.CsvExporter;
import ru.up.pustobaev.service.ModelViewer3D;
import ru.up.pustobaev.service.PrintCalculator;
import ru.up.pustobaev.service.RememberMe;
import ru.up.pustobaev.service.SessionManager;
import ru.up.pustobaev.service.Validator;
import ru.up.pustobaev.ui.Cells;
import ru.up.pustobaev.ui.Navigator;
import ru.up.pustobaev.ui.Ui;

import java.io.File;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/** Личный кабинет пользователя: обзор, принтеры, материалы, каталог, задания печати. */
public class UserController {
    private static final Logger LOG = Logger.getLogger(UserController.class.getName());
    private static final String ALL_CATEGORIES = "Все категории";
    private static final String ALL_JOBS = "Все задания";

    // ─── навигация ───
    @FXML private Label lblUserName;
    @FXML private Label lblAvatar;
    @FXML private Label lblGreeting;
    @FXML private StackPane pages;
    @FXML private Node pageDashboard;
    @FXML private Node pagePrinters;
    @FXML private Node pageMaterials;
    @FXML private Node pageCatalog;
    @FXML private Node pageJobs;
    @FXML private Button navBtn0;
    @FXML private Button navBtn1;
    @FXML private Button navBtn2;
    @FXML private Button navBtn3;
    @FXML private Button navBtn4;

    // ─── обзор ───
    @FXML private Label lblPrintersFree;
    @FXML private Label lblPrintersPrinting;
    @FXML private Label lblPrintersMaintenance;
    @FXML private Label lblMaterialsCount;
    @FXML private Label lblLowStockWarning;
    @FXML private FlowPane trendingBox;
    @FXML private TableView<PrintJob> dashJobsTable;
    @FXML private TableColumn<PrintJob, String> colDashModel;
    @FXML private TableColumn<PrintJob, String> colDashPrinter;
    @FXML private TableColumn<PrintJob, String> colDashStatus;
    @FXML private TableColumn<PrintJob, Integer> colDashProgress;

    // ─── принтеры ───
    @FXML private TableView<UserPrinter> myPrintersTable;
    @FXML private TableColumn<UserPrinter, Integer> colMyPrinterId;
    @FXML private TableColumn<UserPrinter, Integer> colMyPrinterSpeed;
    @FXML private TableColumn<UserPrinter, String> colMyPrinterSpec;
    @FXML private TableColumn<UserPrinter, String> colMyPrinterStatus;
    @FXML private ComboBox<PrinterSpec> cbMyPrinterSpec;
    @FXML private ComboBox<String> cbMyPrinterStatus;

    // ─── материалы ───
    @FXML private TableView<UserMaterial> myMaterialsTable;
    @FXML private TableColumn<UserMaterial, Integer> colMyMatId;
    @FXML private TableColumn<UserMaterial, Integer> colMyMatGrams;
    @FXML private TableColumn<UserMaterial, String> colMyMatType;
    @FXML private TableColumn<UserMaterial, String> colMyMatColor;
    @FXML private ComboBox<String> cbMyMatType;
    @FXML private TextField txtMyMatColor;
    @FXML private ComboBox<Integer> cbMyMatSpoolSize;
    @FXML private ComboBox<String> cbMatSort;

    // ─── каталог ───
    @FXML private FlowPane catalogTiles;
    @FXML private TextField txtMyModelName;
    @FXML private TextField txtMyModelVolume;
    @FXML private TextField txtMyModelWeight;
    @FXML private ComboBox<Category> cbMyModelCategory;
    @FXML private TextField txtCatalogSearch;
    @FXML private ComboBox<String> cbCatalogFilter;
    @FXML private Label lblStlFile;
    private String selectedStlPath;

    // ─── задания ───
    @FXML private TableView<PrintJob> myJobsTable;
    @FXML private TableColumn<PrintJob, Integer> colMyJobId;
    @FXML private TableColumn<PrintJob, Integer> colMyJobProgress;
    @FXML private TableColumn<PrintJob, String> colMyJobModel;
    @FXML private TableColumn<PrintJob, String> colMyJobPrinter;
    @FXML private TableColumn<PrintJob, String> colMyJobMaterial;
    @FXML private TableColumn<PrintJob, String> colMyJobStatus;
    @FXML private TableColumn<PrintJob, String> colMyJobStart;
    @FXML private ComboBox<Model3D> cbJobModel;
    @FXML private ComboBox<UserPrinter> cbJobPrinter;
    @FXML private ComboBox<UserMaterial> cbJobMaterial;
    @FXML private ComboBox<String> cbJobFilter;
    @FXML private Label lblEstimate;

    private final UserPrinterDAO printerDAO = new UserPrinterDAO();
    private final UserMaterialDAO materialDAO = new UserMaterialDAO();
    private final Model3DDAO modelDAO = new Model3DDAO();
    private final PrintJobDAO jobDAO = new PrintJobDAO();
    private final PrinterSpecDAO specDAO = new PrinterSpecDAO();
    private final CategoryDAO categoryDAO = new CategoryDAO();

    private final int myId = SessionManager.getCurrentUserId();

    /** Активные симуляции печати: jobID -> Timeline. */
    private final Map<Integer, Timeline> activeSimulations = new HashMap<>();

    @FXML
    public void initialize() {
        String fio = SessionManager.getCurrentUserFio() == null ? "" : SessionManager.getCurrentUserFio();
        lblUserName.setText(fio);
        lblAvatar.setText(fio.isBlank() ? "?" : fio.substring(0, 1).toUpperCase());
        lblGreeting.setText(greeting() + ", " + firstName(fio) + "!");
        Ui.run("Инициализация личного кабинета", () -> {
            setupDashboard();
            setupMyPrinters();
            setupMyMaterials();
            setupCatalog();
            setupMyJobs();
            refreshAll();
            resumeUnfinishedJobs();
        });
        navTo(0);
    }

    private static String greeting() {
        int h = LocalTime.now().getHour();
        return h < 6 ? "Доброй ночи" : h < 12 ? "Доброе утро" : h < 18 ? "Добрый день" : "Добрый вечер";
    }

    private static String firstName(String fio) {
        String[] p = fio.trim().split("\\s+");
        return p.length >= 2 ? p[1] : fio;
    }

    private void refreshAll() {
        refreshDashboard();
        refreshMyPrinters();
        refreshMyMaterials();
        refreshCatalog();
        refreshMyJobs();
    }

    // ═══ НАВИГАЦИЯ ═══
    private void navTo(int index) {
        Node[] all = {pageDashboard, pagePrinters, pageMaterials, pageCatalog, pageJobs};
        Button[] btns = {navBtn0, navBtn1, navBtn2, navBtn3, navBtn4};
        for (int i = 0; i < all.length; i++) {
            all[i].setVisible(i == index);
            btns[i].getStyleClass().remove("active");
            if (i == index) {
                btns[i].getStyleClass().add("active");
            }
        }
    }

    @FXML private void navDashboard() { navTo(0); }
    @FXML private void navPrinters()  { navTo(1); }
    @FXML private void navMaterials() { navTo(2); }
    @FXML private void navCatalog()   { navTo(3); }
    @FXML private void navJobs()      { navTo(4); }

    // ═══ ОБЗОР ═══
    private void setupDashboard() {
        colDashModel.setCellValueFactory(new PropertyValueFactory<>("modelName"));
        colDashPrinter.setCellValueFactory(new PropertyValueFactory<>("printerName"));
        colDashProgress.setCellValueFactory(new PropertyValueFactory<>("progress"));
        colDashProgress.setCellFactory(Cells.progress());
        colDashStatus.setCellValueFactory(new PropertyValueFactory<>("jobStatus"));
        colDashStatus.setCellFactory(Cells.statusPill());
    }

    private void refreshDashboard() {
        List<UserPrinter> printers = printerDAO.getByOwner(myId);
        lblPrintersFree.setText(String.valueOf(countStatus(printers, "Free")));
        lblPrintersPrinting.setText(String.valueOf(countStatus(printers, "Printing")));
        lblPrintersMaintenance.setText(String.valueOf(countStatus(printers, "Maintenance")));

        List<UserMaterial> mats = materialDAO.getByOwner(myId);
        lblMaterialsCount.setText(String.valueOf(mats.size()));
        long critical = mats.stream()
                .filter(m -> PrintCalculator.stockLevel(m.getRemainingGrams()) == PrintCalculator.StockLevel.CRITICAL)
                .count();
        lblLowStockWarning.getStyleClass().removeAll("banner-ok", "banner-warn");
        if (critical > 0) {
            lblLowStockWarning.setText("⚠  Катушек с критическим остатком (меньше 200 г): " + critical
                    + ". Пополните запасы перед запуском печати.");
            lblLowStockWarning.getStyleClass().add("banner-warn");
        } else {
            lblLowStockWarning.setText("✓  Запасы пластика в норме");
            lblLowStockWarning.getStyleClass().add("banner-ok");
        }

        List<PrintJob> active = jobDAO.getByUser(myId).stream()
                .filter(j -> "Printing".equals(j.getJobStatus()) || "In Queue".equals(j.getJobStatus()))
                .collect(Collectors.toList());
        dashJobsTable.setItems(FXCollections.observableArrayList(active));

        trendingBox.getChildren().clear();
        Map<String, Long> top = jobDAO.topModels(3);
        if (top.isEmpty()) {
            Label none = new Label("Пока нет данных о печати");
            none.getStyleClass().add("muted");
            trendingBox.getChildren().add(none);
        }
        int place = 1;
        for (Map.Entry<String, Long> e : top.entrySet()) {
            Label rank = new Label("#" + place++);
            rank.getStyleClass().addAll("pill", "pill-orange");
            Label name = new Label(e.getKey());
            name.getStyleClass().add("model-name");
            Label cnt = new Label(e.getValue() + " " + plural(e.getValue()));
            cnt.getStyleClass().add("model-meta");
            VBox card = new VBox(6, rank, name, cnt);
            card.getStyleClass().add("trend-card");
            trendingBox.getChildren().add(card);
        }
    }

    private static long countStatus(List<UserPrinter> list, String status) {
        return list.stream().filter(p -> status.equals(p.getPrinterStatus())).count();
    }

    static String plural(long n) {
        long n100 = n % 100;
        long n10 = n % 10;
        if (n100 >= 11 && n100 <= 14) {
            return "печатей";
        }
        if (n10 == 1) {
            return "печать";
        }
        return n10 >= 2 && n10 <= 4 ? "печати" : "печатей";
    }

    // ═══ ПРИНТЕРЫ ═══
    private void setupMyPrinters() {
        colMyPrinterId.setCellValueFactory(new PropertyValueFactory<>("printerID"));
        colMyPrinterSpec.setCellValueFactory(new PropertyValueFactory<>("specName"));
        colMyPrinterSpeed.setCellValueFactory(new PropertyValueFactory<>("printSpeedMax"));
        colMyPrinterStatus.setCellValueFactory(new PropertyValueFactory<>("printerStatus"));
        colMyPrinterStatus.setCellFactory(Cells.statusPill());
        cbMyPrinterStatus.setItems(FXCollections.observableArrayList("Free", "Maintenance"));
        cbMyPrinterStatus.setConverter(statusConverter());
        cbMyPrinterSpec.setItems(FXCollections.observableArrayList(specDAO.getAll()));
        cbMyPrinterSpec.setConverter(converter(s -> s.getBrand() + " " + s.getModelName()
                + "  ·  " + s.getPrintSpeedMax() + " мм/с"));
        myPrintersTable.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n != null && !"Printing".equals(n.getPrinterStatus())) {
                cbMyPrinterStatus.setValue(n.getPrinterStatus());
            }
        });
    }

    private void refreshMyPrinters() {
        myPrintersTable.setItems(FXCollections.observableArrayList(printerDAO.getByOwner(myId)));
    }

    @FXML private void handleMyPrinterAdd() {
        Ui.run("Добавление принтера", () -> {
            PrinterSpec spec = cbMyPrinterSpec.getValue();
            if (spec == null) {
                throw new ValidationException("Выберите модель принтера.");
            }
            printerDAO.add(new UserPrinter(0, spec.getSpecID(), myId, "Free", "", ""));
            cbMyPrinterSpec.setValue(null);
            refreshAll();
        });
    }

    @FXML private void handleMyPrinterUpdateStatus() {
        Ui.run("Изменение статуса принтера", () -> {
            UserPrinter sel = myPrintersTable.getSelectionModel().getSelectedItem();
            if (sel == null) {
                throw new ValidationException("Выберите принтер в таблице.");
            }
            if (cbMyPrinterStatus.getValue() == null) {
                throw new ValidationException("Выберите новый статус.");
            }
            if ("Printing".equals(sel.getPrinterStatus())) {
                throw new ValidationException("Принтер сейчас печатает. Завершите или отмените задание.");
            }
            printerDAO.updateStatus(sel.getPrinterID(), cbMyPrinterStatus.getValue());
            refreshAll();
        });
    }

    @FXML private void handleMyPrinterDelete() {
        Ui.run("Удаление принтера", () -> {
            UserPrinter sel = myPrintersTable.getSelectionModel().getSelectedItem();
            if (sel == null) {
                throw new ValidationException("Выберите принтер в таблице.");
            }
            if ("Printing".equals(sel.getPrinterStatus())) {
                throw new ValidationException("Нельзя удалить принтер во время печати.");
            }
            if (Ui.confirm("Удалить принтер «" + sel.getSpecName() + "»?")) {
                printerDAO.delete(sel.getPrinterID());
                refreshAll();
            }
        });
    }

    // ═══ МАТЕРИАЛЫ ═══
    private void setupMyMaterials() {
        colMyMatId.setCellValueFactory(new PropertyValueFactory<>("materialID"));
        colMyMatType.setCellValueFactory(new PropertyValueFactory<>("materialType"));
        colMyMatColor.setCellValueFactory(new PropertyValueFactory<>("color"));
        colMyMatGrams.setCellValueFactory(new PropertyValueFactory<>("remainingGrams"));
        colMyMatGrams.setCellFactory(Cells.grams());
        cbMyMatType.setItems(FXCollections.observableArrayList("PLA", "ABS", "PETG", "TPU", "Nylon"));
        cbMyMatSpoolSize.setItems(FXCollections.observableArrayList(250, 500, 750, 1000));
        cbMatSort.setItems(FXCollections.observableArrayList(
                "Без сортировки", "Остаток: сначала много", "Остаток: сначала мало"));
        cbMatSort.setValue("Без сортировки");
        cbMatSort.setOnAction(e -> Ui.run("Сортировка", this::refreshMyMaterials));
    }

    private void refreshMyMaterials() {
        List<UserMaterial> list = new ArrayList<>(materialDAO.getByOwner(myId));
        String sort = cbMatSort.getValue();
        if ("Остаток: сначала много".equals(sort)) {
            list.sort((a, b) -> Integer.compare(b.getRemainingGrams(), a.getRemainingGrams()));
        } else if ("Остаток: сначала мало".equals(sort)) {
            list.sort((a, b) -> Integer.compare(a.getRemainingGrams(), b.getRemainingGrams()));
        }
        myMaterialsTable.setItems(FXCollections.observableArrayList(list));
    }

    @FXML private void handleMyMatAdd() {
        Ui.run("Добавление катушки", () -> {
            if (cbMyMatType.getValue() == null || cbMyMatSpoolSize.getValue() == null) {
                throw new ValidationException("Выберите тип пластика и вес катушки.");
            }
            String color = Validator.requireNotBlank(txtMyMatColor.getText(), "Цвет");
            materialDAO.add(new UserMaterial(0, myId, cbMyMatType.getValue(), color, cbMyMatSpoolSize.getValue(), ""));
            cbMyMatType.setValue(null);
            txtMyMatColor.clear();
            cbMyMatSpoolSize.setValue(null);
            refreshAll();
        });
    }

    @FXML private void handleMyMatDelete() {
        Ui.run("Удаление катушки", () -> {
            UserMaterial sel = myMaterialsTable.getSelectionModel().getSelectedItem();
            if (sel == null) {
                throw new ValidationException("Выберите катушку в таблице.");
            }
            if (Ui.confirm("Удалить катушку " + sel.getMaterialType() + " «" + sel.getColor() + "»?")) {
                materialDAO.delete(sel.getMaterialID());
                refreshAll();
            }
        });
    }

    // ═══ КАТАЛОГ ═══
    private void setupCatalog() {
        List<Category> categories = categoryDAO.getAll();
        cbMyModelCategory.setItems(FXCollections.observableArrayList(categories));
        cbMyModelCategory.setConverter(converter(Category::getCategoryName));
        cbCatalogFilter.getItems().add(ALL_CATEGORIES);
        categories.forEach(c -> cbCatalogFilter.getItems().add(c.getCategoryName()));
        cbCatalogFilter.setValue(ALL_CATEGORIES);
        cbCatalogFilter.setOnAction(e -> Ui.run("Фильтр каталога", this::refreshCatalog));
        txtCatalogSearch.textProperty().addListener((obs, o, n) -> Ui.run("Поиск", this::refreshCatalog));
    }

    private void refreshCatalog() {
        String search = txtCatalogSearch.getText() == null ? "" : txtCatalogSearch.getText().toLowerCase().trim();
        String cat = cbCatalogFilter.getValue();
        List<Model3D> list = modelDAO.getVisibleFor(myId).stream()
                .filter(m -> m.getModelName().toLowerCase().contains(search))
                .filter(m -> cat == null || ALL_CATEGORIES.equals(cat) || cat.equals(m.getCategoryName()))
                .collect(Collectors.toList());
        catalogTiles.getChildren().clear();
        if (list.isEmpty()) {
            Label none = new Label("Ничего не найдено");
            none.getStyleClass().add("muted");
            catalogTiles.getChildren().add(none);
        }
        for (Model3D m : list) {
            catalogTiles.getChildren().add(createModelCard(m));
        }
    }

    @FXML private void handleMyModelAdd() {
        Ui.run("Загрузка модели", () -> {
            String name = Validator.requireNotBlank(txtMyModelName.getText(), "Название");
            int vol = Validator.parseInt(txtMyModelVolume.getText(), "Объём", 1, 100_000);
            int weight = Validator.parseInt(txtMyModelWeight.getText(), "Вес", 1, 100_000);
            if (cbMyModelCategory.getValue() == null) {
                throw new ValidationException("Выберите категорию.");
            }
            Model3D m = new Model3D(0, name, vol, weight, cbMyModelCategory.getValue().getCategoryID(), myId, "", "");
            m.setFilePath(selectedStlPath);
            m.setModerationStatus("Pending");
            modelDAO.add(m);
            txtMyModelName.clear();
            txtMyModelVolume.clear();
            txtMyModelWeight.clear();
            cbMyModelCategory.setValue(null);
            selectedStlPath = null;
            lblStlFile.setText("Файл не выбран");
            refreshAll();
            Ui.info("Модель «" + name + "» отправлена на модерацию.");
        });
    }

    @FXML private void handleChooseStl() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Выберите STL-файл");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("STL-модели", "*.stl"));
        File file = chooser.showOpenDialog(catalogTiles.getScene().getWindow());
        if (file != null) {
            selectedStlPath = file.getAbsolutePath();
            lblStlFile.setText(file.getName());
        }
    }

    private VBox createModelCard(Model3D m) {
        String category = m.getCategoryName() == null ? "" : m.getCategoryName();
        String emoji = switch (category) {
            case "Фигурки" -> "🐉";
            case "Запчасти" -> "⚙";
            case "Декор" -> "🏺";
            case "Игрушки" -> "🧸";
            case "Инструменты" -> "🔧";
            case "Архитектура" -> "🏛";
            default -> "📦";
        };
        StackPane thumb = new StackPane(new Label(emoji));
        thumb.getStyleClass().addAll("model-thumb", "thumb-" + Math.abs(category.hashCode() % 5));

        Label name = new Label(m.getModelName());
        name.setWrapText(true);
        name.getStyleClass().add("model-name");
        Label meta = new Label(category + "  ·  " + m.getWeightGrams() + " г  ·  " + m.getVolumeCM3() + " см³");
        meta.getStyleClass().add("model-meta");
        Label author = new Label("👤 " + (m.getAuthorName() == null ? "—" : m.getAuthorName()));
        author.getStyleClass().add("hint");

        VBox body = new VBox(name, meta, author);
        body.getStyleClass().add("model-body");
        boolean approved = "Approved".equals(m.getModerationStatus());
        if (!approved && m.getAuthorID() == myId) {
            body.getChildren().add(Cells.pill(m.getModerationStatus()));
        }

        boolean hasStl = m.getFilePath() != null && !m.getFilePath().isEmpty();
        Button btn3d = new Button("3D");
        btn3d.getStyleClass().addAll("btn-ghost", "btn-small");
        btn3d.setDisable(!hasStl);
        btn3d.setOnAction(e -> ModelViewer3D.show(m.getFilePath(), m.getModelName()));

        Button btnPrint = new Button("▶ Печать");
        btnPrint.getStyleClass().addAll("btn-primary", "btn-small");
        btnPrint.setDisable(!approved);
        btnPrint.setOnAction(e -> {
            navTo(4);
            cbJobModel.getItems().stream().filter(x -> x.getModelID() == m.getModelID())
                    .findFirst().ifPresent(cbJobModel::setValue);
        });
        HBox buttons = new HBox(8, btnPrint, btn3d);
        if (m.getAuthorID() == myId) {
            Button btnDel = new Button("Удалить");
            btnDel.getStyleClass().addAll("btn-danger", "btn-small");
            btnDel.setOnAction(e -> Ui.run("Удаление модели", () -> {
                if (Ui.confirm("Удалить модель «" + m.getModelName() + "»?")) {
                    modelDAO.delete(m.getModelID());
                    refreshAll();
                }
            }));
            buttons.getChildren().add(btnDel);
        }
        body.getChildren().add(buttons);

        VBox card = new VBox(thumb, body);
        card.getStyleClass().add("model-card");
        return card;
    }

    // ═══ ЗАДАНИЯ ═══
    private void setupMyJobs() {
        colMyJobId.setCellValueFactory(new PropertyValueFactory<>("jobID"));
        colMyJobModel.setCellValueFactory(new PropertyValueFactory<>("modelName"));
        colMyJobPrinter.setCellValueFactory(new PropertyValueFactory<>("printerName"));
        colMyJobMaterial.setCellValueFactory(new PropertyValueFactory<>("materialInfo"));
        colMyJobProgress.setCellValueFactory(new PropertyValueFactory<>("progress"));
        colMyJobProgress.setCellFactory(Cells.progress());
        colMyJobStatus.setCellValueFactory(new PropertyValueFactory<>("jobStatus"));
        colMyJobStatus.setCellFactory(Cells.statusPill());
        colMyJobStart.setCellValueFactory(new PropertyValueFactory<>("startTime"));

        cbJobModel.setConverter(converter(m -> m.getModelName() + "  ·  " + m.getWeightGrams() + " г"));
        cbJobPrinter.setConverter(converter(UserPrinter::getSpecName));
        cbJobMaterial.setConverter(converter(m -> m.getMaterialType() + " " + m.getColor()
                + "  ·  " + m.getRemainingGrams() + " г"));
        cbJobModel.valueProperty().addListener((o, a, b) -> updateEstimate());
        cbJobPrinter.valueProperty().addListener((o, a, b) -> updateEstimate());
        cbJobMaterial.valueProperty().addListener((o, a, b) -> updateEstimate());

        cbJobFilter.setItems(FXCollections.observableArrayList(ALL_JOBS, "Printing", "In Queue", "Completed", "Failed"));
        cbJobFilter.setConverter(statusConverter());
        cbJobFilter.setValue(ALL_JOBS);
        cbJobFilter.setOnAction(e -> Ui.run("Фильтр заданий", this::refreshJobsTableOnly));
    }

    /** Интеграция модуля PrintCalculator (прямой вызов): расчёт до запуска печати. */
    private void updateEstimate() {
        Model3D model = cbJobModel.getValue();
        UserPrinter printer = cbJobPrinter.getValue();
        UserMaterial material = cbJobMaterial.getValue();
        lblEstimate.getStyleClass().removeAll("banner-info", "banner-warn", "banner-ok");
        if (model == null || printer == null || material == null) {
            lblEstimate.setText("Выберите модель, принтер и катушку — здесь появится расчёт.");
            lblEstimate.getStyleClass().add("banner-info");
            return;
        }
        int sec = PrintCalculator.simulationDurationSec(model.getWeightGrams(), printer.getPrintSpeedMax());
        if (PrintCalculator.hasEnoughMaterial(material.getRemainingGrams(), model.getWeightGrams())) {
            int left = PrintCalculator.remainingAfterPrint(material.getRemainingGrams(), model.getWeightGrams());
            lblEstimate.setText("Расход: " + model.getWeightGrams() + " г  ·  останется " + left + " г ("
                    + PrintCalculator.stockLevel(left).getTitle().toLowerCase() + ")\nВремя симуляции: "
                    + PrintCalculator.formatDuration(sec) + "  ·  хватит ещё на "
                    + PrintCalculator.copiesPossible(left, model.getWeightGrams()) + " шт.");
            lblEstimate.getStyleClass().add("banner-ok");
        } else {
            lblEstimate.setText("Недостаточно пластика: нужно " + model.getWeightGrams() + " г, на катушке "
                    + material.getRemainingGrams() + " г.");
            lblEstimate.getStyleClass().add("banner-warn");
        }
    }

    private void refreshJobsTableOnly() {
        String filter = cbJobFilter.getValue();
        List<PrintJob> mine = jobDAO.getByUser(myId).stream()
                .filter(j -> filter == null || ALL_JOBS.equals(filter) || filter.equals(j.getJobStatus()))
                .collect(Collectors.toList());
        myJobsTable.setItems(FXCollections.observableArrayList(mine));
    }

    private void refreshMyJobs() {
        refreshJobsTableOnly();
        Model3D selModel = cbJobModel.getValue();
        cbJobModel.setItems(FXCollections.observableArrayList(modelDAO.getApproved()));
        if (selModel != null) {
            cbJobModel.getItems().stream().filter(m -> m.getModelID() == selModel.getModelID())
                    .findFirst().ifPresent(cbJobModel::setValue);
        }
        cbJobPrinter.setItems(FXCollections.observableArrayList(printerDAO.getByOwner(myId).stream()
                .filter(p -> "Free".equals(p.getPrinterStatus())).collect(Collectors.toList())));
        cbJobMaterial.setItems(FXCollections.observableArrayList(materialDAO.getByOwner(myId)));
        updateEstimate();
    }

    @FXML private void handleStartPrint() {
        Ui.run("Запуск печати", () -> {
            Model3D model = cbJobModel.getValue();
            UserPrinter printer = cbJobPrinter.getValue();
            UserMaterial material = cbJobMaterial.getValue();
            if (model == null || printer == null || material == null) {
                throw new ValidationException("Выберите модель, принтер и катушку.");
            }
            if (!PrintCalculator.hasEnoughMaterial(material.getRemainingGrams(), model.getWeightGrams())) {
                throw new ValidationException("Недостаточно пластика!\nНужно: " + model.getWeightGrams()
                        + " г\nОсталось: " + material.getRemainingGrams() + " г");
            }
            // Все проверки повторяются в БД, списание и смена статуса — в одной транзакции
            int jobId = jobDAO.startJob(myId, model.getModelID(), printer.getPrinterID(), material.getMaterialID());
            startSimulation(jobId, printer.getPrinterID(), 0,
                    PrintCalculator.simulationDurationSec(model.getWeightGrams(), printer.getPrintSpeedMax()));
            cbJobPrinter.setValue(null);
            refreshAll();
            Ui.info("Печать запущена!\nСписано пластика: " + model.getWeightGrams() + " г");
        });
    }

    /** После перезапуска приложения продолжаем симуляцию незавершённых заданий (раньше они «зависали»). */
    private void resumeUnfinishedJobs() {
        Map<Integer, Integer> speeds = printerDAO.getByOwner(myId).stream()
                .collect(Collectors.toMap(UserPrinter::getPrinterID, UserPrinter::getPrintSpeedMax, (a, b) -> a));
        for (PrintJob j : jobDAO.getByUser(myId)) {
            if ("Printing".equals(j.getJobStatus()) && !activeSimulations.containsKey(j.getJobID())) {
                int sec = PrintCalculator.simulationDurationSec(Math.max(1, j.getWeightGrams()),
                        speeds.getOrDefault(j.getPrinterID(), 100));
                LOG.info("Возобновлена симуляция задания JobID=" + j.getJobID() + " с " + j.getProgress() + "%");
                startSimulation(j.getJobID(), j.getPrinterID(), j.getProgress(), sec);
            }
        }
    }

    // ═══ СИМУЛЯЦИЯ ПЕЧАТИ ═══
    private void startSimulation(int jobId, int printerId, int startProgress, int durationSec) {
        double step = PrintCalculator.progressStepPerSecond(durationSec);
        final double[] progress = {startProgress};
        Timeline timeline = new Timeline();
        timeline.getKeyFrames().add(new KeyFrame(Duration.seconds(1), e -> {
            try {
                progress[0] += step;
                int p = PrintCalculator.nextProgress(progress[0], 0);
                if (p >= 100) {
                    stopSimulation(jobId);
                    jobDAO.finishJob(jobId, printerId, "Completed");
                    refreshAll();
                } else {
                    jobDAO.updateProgress(jobId, p);
                    refreshDashboard();
                    refreshJobsTableOnly();
                }
            } catch (RuntimeException ex) {
                // showAndWait() запрещён внутри обработчика анимации — показываем окно после кадра
                stopSimulation(jobId);
                LOG.log(Level.SEVERE, "Симуляция задания JobID=" + jobId + " остановлена из-за ошибки", ex);
                String msg = ex instanceof DataAccessException dae ? dae.getUserMessage() : ex.getMessage();
                Platform.runLater(() -> Ui.error("Симуляция печати остановлена: " + msg));
            }
        }));
        timeline.setCycleCount(Timeline.INDEFINITE);
        activeSimulations.put(jobId, timeline);
        timeline.play();
    }

    private void stopSimulation(int jobId) {
        Timeline t = activeSimulations.remove(jobId);
        if (t != null) {
            t.stop();
        }
    }

    @FXML private void handleCompleteJob() {
        Ui.run("Завершение задания", () -> {
            PrintJob sel = myJobsTable.getSelectionModel().getSelectedItem();
            if (sel == null) {
                throw new ValidationException("Выберите задание в таблице.");
            }
            if (!"Printing".equals(sel.getJobStatus())) {
                throw new ValidationException("Завершить можно только задание в статусе «Печатает».");
            }
            stopSimulation(sel.getJobID());
            jobDAO.finishJob(sel.getJobID(), sel.getPrinterID(), "Completed");
            refreshAll();
        });
    }

    @FXML private void handleCancelJob() {
        Ui.run("Отмена задания", () -> {
            PrintJob sel = myJobsTable.getSelectionModel().getSelectedItem();
            if (sel == null) {
                throw new ValidationException("Выберите задание в таблице.");
            }
            if (!"Printing".equals(sel.getJobStatus()) && !"In Queue".equals(sel.getJobStatus())) {
                throw new ValidationException("Задание уже завершено.");
            }
            if (!Ui.confirm("Отменить задание №" + sel.getJobID() + "? Израсходованный пластик не возвращается.")) {
                return;
            }
            stopSimulation(sel.getJobID());
            jobDAO.finishJob(sel.getJobID(), sel.getPrinterID(), "Failed");
            refreshAll();
        });
    }

    /** Новая функция: выгрузка истории заданий в CSV (интеграция модуля CsvExporter прямым вызовом). */
    @FXML private void handleExportCsv() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Сохранить отчёт о заданиях");
        chooser.setInitialFileName("print_jobs.csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV (Excel)", "*.csv"));
        File file = chooser.showSaveDialog(myJobsTable.getScene().getWindow());
        if (file == null) {
            return;
        }
        Ui.run("Экспорт CSV", () -> {
            List<List<String>> rows = new ArrayList<>();
            for (PrintJob j : myJobsTable.getItems()) {
                rows.add(List.of(String.valueOf(j.getJobID()), nz(j.getModelName()), nz(j.getPrinterName()),
                        nz(j.getMaterialInfo()), String.valueOf(j.getWeightGrams()), j.getProgress() + "%",
                        Cells.title(j.getJobStatus()), nz(j.getStartTime()), nz(j.getEndTime())));
            }
            CsvExporter.write(file.toPath(), List.of("№", "Модель", "Принтер", "Материал", "Расход, г",
                    "Прогресс", "Статус", "Начало", "Окончание"), rows);
            LOG.info("Экспортировано заданий: " + rows.size() + " -> " + file.getAbsolutePath());
            Ui.info("Отчёт сохранён:\n" + file.getAbsolutePath() + "\nЗаписей: " + rows.size());
        });
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    // ═══ ВЫХОД ═══
    @FXML private void handleLogout() {
        activeSimulations.values().forEach(Timeline::stop);
        activeSimulations.clear();
        Ui.run("Выход", () -> {
            new UserDAO().clearRememberToken(SessionManager.getCurrentUserId());
            RememberMe.clear();
            LOG.info("Выход пользователя " + SessionManager.getCurrentUserEmail());
            SessionManager.logout();
            Navigator.toLogin((Stage) pages.getScene().getWindow());
        });
    }

    // ═══ УТИЛИТЫ ═══
    private static <T> StringConverter<T> converter(java.util.function.Function<T, String> f) {
        return new StringConverter<>() {
            @Override public String toString(T t) { return t == null ? "" : f.apply(t); }
            @Override public T fromString(String s) { return null; }
        };
    }

    private static StringConverter<String> statusConverter() {
        return converter(s -> ALL_JOBS.equals(s) ? s : Cells.title(s));
    }
}
