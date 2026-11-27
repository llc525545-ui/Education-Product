package ru.up.pustobaev.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import ru.up.pustobaev.api.ApiClient;
import ru.up.pustobaev.dao.AuditDAO;
import ru.up.pustobaev.dao.CategoryDAO;
import ru.up.pustobaev.dao.Model3DDAO;
import ru.up.pustobaev.dao.PrintJobDAO;
import ru.up.pustobaev.dao.PrinterSpecDAO;
import ru.up.pustobaev.dao.UserDAO;
import ru.up.pustobaev.dao.UserMaterialDAO;
import ru.up.pustobaev.dao.UserPrinterDAO;
import ru.up.pustobaev.exception.ValidationException;
import ru.up.pustobaev.model.AuditEntry;
import ru.up.pustobaev.model.Category;
import ru.up.pustobaev.model.Model3D;
import ru.up.pustobaev.model.PrintJob;
import ru.up.pustobaev.model.PrinterSpec;
import ru.up.pustobaev.model.User;
import ru.up.pustobaev.model.UserMaterial;
import ru.up.pustobaev.model.UserPrinter;
import ru.up.pustobaev.service.AppConfig;
import ru.up.pustobaev.service.ModelViewer3D;
import ru.up.pustobaev.service.RememberMe;
import ru.up.pustobaev.service.SessionManager;
import ru.up.pustobaev.service.Validator;
import ru.up.pustobaev.ui.Cells;
import ru.up.pustobaev.ui.Navigator;
import ru.up.pustobaev.ui.Ui;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Окно администратора: панель управления, пользователи, модерация, справочники, безопасность. */
public class MainController {
    private static final Logger LOG = Logger.getLogger(MainController.class.getName());

    // ─── навигация ───
    @FXML private StackPane pages;
    @FXML private Node pageOverview;
    @FXML private Node pageUsers;
    @FXML private Node pageModeration;
    @FXML private Node pageModels;
    @FXML private Node pagePrinters;
    @FXML private Node pageMaterials;
    @FXML private Node pageJobs;
    @FXML private Node pageDictionaries;
    @FXML private Node pageSecurity;
    @FXML private Button nav0;
    @FXML private Button nav1;
    @FXML private Button nav2;
    @FXML private Button nav3;
    @FXML private Button nav4;
    @FXML private Button nav5;
    @FXML private Button nav6;
    @FXML private Button nav7;
    @FXML private Button nav8;
    @FXML private Label lblAdminName;

    // ─── панель управления ───
    @FXML private Label lblApiStatus;
    @FXML private Label statUsers;
    @FXML private Label statModels;
    @FXML private Label statPending;
    @FXML private Label statPrinters;
    @FXML private Label statPrinting;
    @FXML private Label statJobs;
    @FXML private Label statCompleted;
    @FXML private Label statPlastic;
    @FXML private TableView<AuditEntry> overviewAuditTable;
    @FXML private TableColumn<AuditEntry, String> colOvTime;
    @FXML private TableColumn<AuditEntry, String> colOvAction;
    @FXML private TableColumn<AuditEntry, String> colOvDetails;

    // ─── пользователи ───
    @FXML private TableView<User> usersTable;
    @FXML private TableColumn<User, Integer> colUserId;
    @FXML private TableColumn<User, String> colUserFio;
    @FXML private TableColumn<User, String> colUserEmail;
    @FXML private TableColumn<User, String> colUserPhone;
    @FXML private TableColumn<User, String> colUserRole;
    @FXML private TableColumn<User, String> colUserState;
    @FXML private TableColumn<User, String> colUserDate;
    @FXML private TextField txtUserFio;
    @FXML private TextField txtUserEmail;
    @FXML private TextField txtUserPhone;
    @FXML private TextField txtUserSearch;
    @FXML private PasswordField txtUserPassword;
    @FXML private ComboBox<String> cbUserRole;
    private final ObservableList<User> usersList = FXCollections.observableArrayList();

    // ─── модерация ───
    @FXML private TableView<Model3D> pendingTable;
    @FXML private TableColumn<Model3D, Integer> colPendId;
    @FXML private TableColumn<Model3D, Integer> colPendVol;
    @FXML private TableColumn<Model3D, Integer> colPendWeight;
    @FXML private TableColumn<Model3D, String> colPendName;
    @FXML private TableColumn<Model3D, String> colPendCat;
    @FXML private TableColumn<Model3D, String> colPendAuthor;

    // ─── модели ───
    @FXML private TableView<Model3D> modelsTable;
    @FXML private TableColumn<Model3D, Integer> colModelId;
    @FXML private TableColumn<Model3D, Integer> colModelVol;
    @FXML private TableColumn<Model3D, Integer> colModelWeight;
    @FXML private TableColumn<Model3D, String> colModelName;
    @FXML private TableColumn<Model3D, String> colModelCatName;
    @FXML private TableColumn<Model3D, String> colModelAuthorName;
    @FXML private TableColumn<Model3D, String> colModelStatus;
    @FXML private TextField txtModelName;
    @FXML private TextField txtModelVolume;
    @FXML private TextField txtModelWeight;
    @FXML private TextField txtModelSearch;
    @FXML private ComboBox<Category> cbModelCategory;
    @FXML private ComboBox<User> cbModelAuthor;
    private final ObservableList<Model3D> modelsList = FXCollections.observableArrayList();

    // ─── принтеры ───
    @FXML private TableView<UserPrinter> printersTable;
    @FXML private TableColumn<UserPrinter, Integer> colPrinterId;
    @FXML private TableColumn<UserPrinter, String> colPrinterSpecName;
    @FXML private TableColumn<UserPrinter, String> colPrinterOwnerName;
    @FXML private TableColumn<UserPrinter, String> colPrinterStatus;
    @FXML private ComboBox<PrinterSpec> cbPrinterSpec;
    @FXML private ComboBox<User> cbPrinterOwner;
    @FXML private ComboBox<String> cbPrinterStatus;

    // ─── материалы ───
    @FXML private TableView<UserMaterial> materialsTable;
    @FXML private TableColumn<UserMaterial, Integer> colMatId;
    @FXML private TableColumn<UserMaterial, Integer> colMatGrams;
    @FXML private TableColumn<UserMaterial, String> colMatType;
    @FXML private TableColumn<UserMaterial, String> colMatColor;
    @FXML private TableColumn<UserMaterial, String> colMatOwnerName;
    @FXML private ComboBox<User> cbMatOwner;
    @FXML private ComboBox<String> cbMatType;
    @FXML private TextField txtMatColor;
    @FXML private TextField txtMatGrams;

    // ─── задания ───
    @FXML private TableView<PrintJob> jobsTable;
    @FXML private TableColumn<PrintJob, Integer> colJobId;
    @FXML private TableColumn<PrintJob, Integer> colJobProgress;
    @FXML private TableColumn<PrintJob, String> colJobStatus;
    @FXML private TableColumn<PrintJob, String> colJobStart;
    @FXML private TableColumn<PrintJob, String> colJobEnd;
    @FXML private TableColumn<PrintJob, String> colJobUserName;
    @FXML private TableColumn<PrintJob, String> colJobModelName;
    @FXML private TableColumn<PrintJob, String> colJobPrinterName;
    @FXML private TableColumn<PrintJob, String> colJobMatInfo;
    @FXML private ComboBox<String> cbJobStatus;
    @FXML private TextField txtJobSearch;
    private final ObservableList<PrintJob> jobsList = FXCollections.observableArrayList();

    // ─── справочники ───
    @FXML private TableView<PrinterSpec> specsTable;
    @FXML private TableColumn<PrinterSpec, Integer> colSpecId;
    @FXML private TableColumn<PrinterSpec, Integer> colSpecSpeed;
    @FXML private TableColumn<PrinterSpec, String> colSpecBrand;
    @FXML private TableColumn<PrinterSpec, String> colSpecModel;
    @FXML private TextField txtSpecBrand;
    @FXML private TextField txtSpecModel;
    @FXML private TextField txtSpecSpeed;
    @FXML private TableView<Category> categoriesTable;
    @FXML private TableColumn<Category, Integer> colCatId;
    @FXML private TableColumn<Category, String> colCatName;
    @FXML private TextField txtCatName;

    // ─── безопасность ───
    @FXML private TableView<AuditEntry> auditTable;
    @FXML private TableColumn<AuditEntry, Integer> colAuditId;
    @FXML private TableColumn<AuditEntry, String> colAuditTime;
    @FXML private TableColumn<AuditEntry, String> colAuditTable;
    @FXML private TableColumn<AuditEntry, String> colAuditAction;
    @FXML private TableColumn<AuditEntry, String> colAuditUser;
    @FXML private TableColumn<AuditEntry, String> colAuditDetails;

    private final UserDAO userDAO = new UserDAO();
    private final PrinterSpecDAO specDAO = new PrinterSpecDAO();
    private final CategoryDAO categoryDAO = new CategoryDAO();
    private final Model3DDAO modelDAO = new Model3DDAO();
    private final UserPrinterDAO printerDAO = new UserPrinterDAO();
    private final UserMaterialDAO materialDAO = new UserMaterialDAO();
    private final PrintJobDAO jobDAO = new PrintJobDAO();
    private final AuditDAO auditDAO = new AuditDAO();
    private final ApiClient api = new ApiClient(
            "http://127.0.0.1:" + AppConfig.getInt("api.port", 8085) + "/api", AppConfig.get("api.key", ""));

    @FXML
    public void initialize() {
        lblAdminName.setText(SessionManager.getCurrentUserFio() == null ? "Администратор" : SessionManager.getCurrentUserFio());
        Ui.run("Инициализация панели администратора", () -> {
            setupOverview();
            setupUsers();
            setupModeration();
            setupModels();
            setupPrinters();
            setupMaterials();
            setupJobs();
            setupDictionaries();
            setupSecurity();
            refreshAll();
        });
        navTo(0);
        loadStatsViaApi();
    }

    private void refreshAll() {
        refreshUsers();
        refreshPending();
        refreshModels();
        refreshPrinters();
        refreshMaterials();
        refreshJobs();
        refreshDictionaries();
        refreshAudit();
    }

    // ═══ НАВИГАЦИЯ ═══
    private void navTo(int index) {
        Node[] all = {pageOverview, pageUsers, pageModeration, pageModels, pagePrinters,
                      pageMaterials, pageJobs, pageDictionaries, pageSecurity};
        Button[] btns = {nav0, nav1, nav2, nav3, nav4, nav5, nav6, nav7, nav8};
        for (int i = 0; i < all.length; i++) {
            all[i].setVisible(i == index);
            btns[i].getStyleClass().remove("active");
            if (i == index) {
                btns[i].getStyleClass().add("active");
            }
        }
    }

    @FXML private void navOverview() { navTo(0); loadStatsViaApi(); }
    @FXML private void navUsers() { navTo(1); }
    @FXML private void navModeration() { navTo(2); }
    @FXML private void navModels() { navTo(3); }
    @FXML private void navPrinters() { navTo(4); }
    @FXML private void navMaterials() { navTo(5); }
    @FXML private void navJobs() { navTo(6); }
    @FXML private void navDictionaries() { navTo(7); }
    @FXML private void navSecurity() { navTo(8); }

    // ═══ ПАНЕЛЬ УПРАВЛЕНИЯ (данные через REST API) ═══
    private void setupOverview() {
        colOvTime.setCellValueFactory(new PropertyValueFactory<>("changeTime"));
        colOvAction.setCellValueFactory(new PropertyValueFactory<>("action"));
        colOvAction.setCellFactory(Cells.statusPill());
        colOvDetails.setCellValueFactory(new PropertyValueFactory<>("details"));
    }

    @FXML private void handleRefreshOverview() {
        loadStatsViaApi();
        Ui.run("Обновление журнала", this::refreshAudit);
    }

    /** Обмен данными между модулями по HTTP: окно администратора -> ApiServer -> DAO -> PostgreSQL. */
    private void loadStatsViaApi() {
        Task<Map<String, Object>> task = new Task<>() {
            @Override
            protected Map<String, Object> call() throws Exception {
                ApiClient.Response r = api.get("/stats");
                if (r.status() != 200) {
                    throw new IllegalStateException("HTTP " + r.status() + ": " + r.body());
                }
                return r.json();
            }
        };
        task.setOnSucceeded(e -> {
            Map<String, Object> s = task.getValue();
            statUsers.setText(String.valueOf(s.get("users")));
            statModels.setText(String.valueOf(s.get("models")));
            statPending.setText(String.valueOf(s.get("pending")));
            statPrinters.setText(String.valueOf(s.get("printers")));
            statPrinting.setText("Принтеров, печатают: " + s.get("printing"));
            statJobs.setText(String.valueOf(s.get("jobs")));
            statCompleted.setText("Заданий, завершено: " + s.get("completed"));
            statPlastic.setText(s.get("plasticused") + " г");
            setBanner(lblApiStatus, "banner-ok", "✓  REST API работает: GET http://127.0.0.1:"
                    + AppConfig.getInt("api.port", 8085) + "/api/stats → 200 OK");
        });
        task.setOnFailed(e -> {
            LOG.log(Level.WARNING, "REST API недоступен", task.getException());
            setBanner(lblApiStatus, "banner-warn", "⚠  REST API недоступен (" + task.getException().getMessage()
                    + "). Проверьте api.enabled и api.port в config.properties.");
        });
        Thread t = new Thread(task, "api-stats");
        t.setDaemon(true);
        t.start();
    }

    private static void setBanner(Label l, String cls, String text) {
        l.getStyleClass().removeAll("banner-info", "banner-ok", "banner-warn");
        l.getStyleClass().add(cls);
        l.setText(text);
    }

    // ═══ ПОЛЬЗОВАТЕЛИ ═══
    private void setupUsers() {
        colUserId.setCellValueFactory(new PropertyValueFactory<>("userID"));
        colUserFio.setCellValueFactory(new PropertyValueFactory<>("fio"));
        colUserEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colUserPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colUserRole.setCellValueFactory(new PropertyValueFactory<>("role"));
        colUserRole.setCellFactory(Cells.statusPill());
        colUserState.setCellValueFactory(new PropertyValueFactory<>("accountState"));
        colUserState.setCellFactory(Cells.statusPill());
        colUserDate.setCellValueFactory(new PropertyValueFactory<>("registrationDate"));
        cbUserRole.setItems(FXCollections.observableArrayList("User", "Admin"));
        cbUserRole.setConverter(converter(Cells::title));
        cbUserRole.setValue("User");
        bindSearch(usersTable, usersList, txtUserSearch,
                u -> u.getFio() + " " + u.getEmail() + " " + u.getPhone());
        usersTable.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n != null) {
                txtUserFio.setText(n.getFio());
                txtUserEmail.setText(n.getEmail());
                txtUserPhone.setText(n.getPhone());
                cbUserRole.setValue(n.getRole());
            }
        });
    }

    private void refreshUsers() {
        List<User> users = userDAO.getAll();
        usersList.setAll(users);
        cbModelAuthor.setItems(FXCollections.observableArrayList(users));
        cbPrinterOwner.setItems(FXCollections.observableArrayList(users));
        cbMatOwner.setItems(FXCollections.observableArrayList(users));
    }

    private User readUserForm() {
        String fio = Validator.requireNotBlank(txtUserFio.getText(), "ФИО");
        String email = Validator.requireNotBlank(txtUserEmail.getText(), "Email");
        String phone = Validator.requireNotBlank(txtUserPhone.getText(), "Телефон");
        if (!Validator.isEmail(email)) {
            throw new ValidationException("Некорректный Email.");
        }
        if (!Validator.isPhone(phone)) {
            throw new ValidationException("Некорректный телефон (пример: +7 999 000 00 00).");
        }
        User u = new User(0, fio, email, phone, "");
        u.setRole(cbUserRole.getValue() == null ? "User" : cbUserRole.getValue());
        return u;
    }

    @FXML private void handleUserAdd() {
        Ui.run("Добавление пользователя", () -> {
            User u = readUserForm();
            String pwd = txtUserPassword.getText();
            if (!Validator.isStrongPassword(pwd)) {
                throw new ValidationException("Пароль: не менее 6 символов, буквы и цифры.");
            }
            u.setPasswordHash(pwd);
            userDAO.add(u);
            clearUserFields();
            refreshUsers();
        });
    }

    @FXML private void handleUserUpdate() {
        Ui.run("Изменение пользователя", () -> {
            User sel = selected(usersTable, "пользователя");
            User form = readUserForm();
            if (sel.getUserID() == SessionManager.getCurrentUserId() && !"Admin".equals(form.getRole())) {
                throw new ValidationException("Нельзя снять роль администратора с самого себя.");
            }
            form.setUserID(sel.getUserID());
            userDAO.update(form);
            clearUserFields();
            refreshUsers();
        });
    }

    @FXML private void handleUserDelete() {
        Ui.run("Удаление пользователя", () -> {
            User sel = selected(usersTable, "пользователя");
            if (sel.getUserID() == SessionManager.getCurrentUserId()) {
                throw new ValidationException("Нельзя удалить собственную учётную запись.");
            }
            if (Ui.confirm("Удалить пользователя «" + sel.getFio() + "» и все его принтеры, катушки и модели?")) {
                userDAO.delete(sel.getUserID());
                clearUserFields();
                refreshAll();
            }
        });
    }

    @FXML private void handleUserBlock() {
        Ui.run("Блокировка пользователя", () -> {
            User sel = selected(usersTable, "пользователя");
            if (sel.getUserID() == SessionManager.getCurrentUserId()) {
                throw new ValidationException("Нельзя заблокировать самого себя.");
            }
            if (Ui.confirm("Заблокировать «" + sel.getFio() + "»? Вход будет невозможен до разблокировки.")) {
                userDAO.block(sel.getUserID());
                refreshUsers();
                refreshAudit();
            }
        });
    }

    @FXML private void handleUserUnlock() {
        Ui.run("Разблокировка пользователя", () -> {
            User sel = selected(usersTable, "пользователя");
            userDAO.unlock(sel.getUserID());
            refreshUsers();
            refreshAudit();
            Ui.info("Пользователь «" + sel.getFio() + "» разблокирован, счётчик попыток сброшен.");
        });
    }

    @FXML private void clearUserFields() {
        txtUserFio.clear();
        txtUserEmail.clear();
        txtUserPhone.clear();
        txtUserPassword.clear();
        cbUserRole.setValue("User");
        usersTable.getSelectionModel().clearSelection();
    }

    // ═══ МОДЕРАЦИЯ ═══
    private void setupModeration() {
        colPendId.setCellValueFactory(new PropertyValueFactory<>("modelID"));
        colPendName.setCellValueFactory(new PropertyValueFactory<>("modelName"));
        colPendVol.setCellValueFactory(new PropertyValueFactory<>("volumeCM3"));
        colPendWeight.setCellValueFactory(new PropertyValueFactory<>("weightGrams"));
        colPendCat.setCellValueFactory(new PropertyValueFactory<>("categoryName"));
        colPendAuthor.setCellValueFactory(new PropertyValueFactory<>("authorName"));
    }

    private void refreshPending() {
        List<Model3D> pending = modelDAO.getPending();
        pendingTable.setItems(FXCollections.observableArrayList(pending));
        nav2.setText("🛡   Модерация" + (pending.isEmpty() ? "" : "  (" + pending.size() + ")"));
    }

    @FXML private void handleApproveModel() {
        Ui.run("Одобрение модели", () -> {
            Model3D sel = selected(pendingTable, "заявку");
            modelDAO.setStatus(sel.getModelID(), "Approved");
            LOG.info("Модель ModelID=" + sel.getModelID() + " одобрена");
            refreshPending();
            refreshModels();
        });
    }

    @FXML private void handleRejectModel() {
        Ui.run("Отклонение модели", () -> {
            Model3D sel = selected(pendingTable, "заявку");
            modelDAO.setStatus(sel.getModelID(), "Rejected");
            LOG.info("Модель ModelID=" + sel.getModelID() + " отклонена");
            refreshPending();
            refreshModels();
        });
    }

    @FXML private void handleViewPendingModel() {
        Ui.run("3D-просмотр", () -> {
            Model3D sel = selected(pendingTable, "заявку");
            if (sel.getFilePath() == null || sel.getFilePath().isEmpty()) {
                throw new ValidationException("У этой модели нет STL-файла для 3D-просмотра.");
            }
            ModelViewer3D.show(sel.getFilePath(), sel.getModelName());
        });
    }

    // ═══ МОДЕЛИ ═══
    private void setupModels() {
        colModelId.setCellValueFactory(new PropertyValueFactory<>("modelID"));
        colModelName.setCellValueFactory(new PropertyValueFactory<>("modelName"));
        colModelVol.setCellValueFactory(new PropertyValueFactory<>("volumeCM3"));
        colModelWeight.setCellValueFactory(new PropertyValueFactory<>("weightGrams"));
        colModelCatName.setCellValueFactory(new PropertyValueFactory<>("categoryName"));
        colModelAuthorName.setCellValueFactory(new PropertyValueFactory<>("authorName"));
        colModelStatus.setCellValueFactory(new PropertyValueFactory<>("moderationStatus"));
        colModelStatus.setCellFactory(Cells.statusPill());
        cbModelCategory.setConverter(converter(Category::getCategoryName));
        cbModelAuthor.setConverter(converter(u -> u.getFio() + " (" + u.getEmail() + ")"));
        bindSearch(modelsTable, modelsList, txtModelSearch,
                m -> m.getModelName() + " " + m.getCategoryName() + " " + m.getAuthorName());
        modelsTable.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n != null) {
                txtModelName.setText(n.getModelName());
                txtModelVolume.setText(String.valueOf(n.getVolumeCM3()));
                txtModelWeight.setText(String.valueOf(n.getWeightGrams()));
                select(cbModelCategory, c -> c.getCategoryID() == n.getCategoryID());
                select(cbModelAuthor, u -> u.getUserID() == n.getAuthorID());
            }
        });
    }

    private void refreshModels() {
        modelsList.setAll(modelDAO.getAll());
    }

    private Model3D readModelForm() {
        String name = Validator.requireNotBlank(txtModelName.getText(), "Название");
        int vol = Validator.parseInt(txtModelVolume.getText(), "Объём", 1, 100_000);
        int weight = Validator.parseInt(txtModelWeight.getText(), "Вес", 1, 100_000);
        if (cbModelCategory.getValue() == null || cbModelAuthor.getValue() == null) {
            throw new ValidationException("Выберите категорию и автора.");
        }
        return new Model3D(0, name, vol, weight, cbModelCategory.getValue().getCategoryID(),
                cbModelAuthor.getValue().getUserID(), "", "");
    }

    @FXML private void handleModelAdd() {
        Ui.run("Добавление модели", () -> {
            Model3D m = readModelForm();
            m.setModerationStatus("Approved");
            // ИСПРАВЛЕНО: раньше add() вызывался дважды и модель дублировалась
            modelDAO.add(m);
            clearModelFields();
            refreshModels();
        });
    }

    @FXML private void handleModelUpdate() {
        Ui.run("Изменение модели", () -> {
            Model3D sel = selected(modelsTable, "модель");
            Model3D m = readModelForm();
            m.setModelID(sel.getModelID());
            m.setFilePath(sel.getFilePath());
            modelDAO.update(m);
            clearModelFields();
            refreshModels();
        });
    }

    @FXML private void handleModelDelete() {
        Ui.run("Удаление модели", () -> {
            Model3D sel = selected(modelsTable, "модель");
            if (Ui.confirm("Удалить модель «" + sel.getModelName() + "»?")) {
                modelDAO.delete(sel.getModelID());
                clearModelFields();
                refreshModels();
                refreshPending();
            }
        });
    }

    private void clearModelFields() {
        txtModelName.clear();
        txtModelVolume.clear();
        txtModelWeight.clear();
        cbModelCategory.setValue(null);
        cbModelAuthor.setValue(null);
        modelsTable.getSelectionModel().clearSelection();
    }

    // ═══ ПРИНТЕРЫ ═══
    private void setupPrinters() {
        colPrinterId.setCellValueFactory(new PropertyValueFactory<>("printerID"));
        colPrinterSpecName.setCellValueFactory(new PropertyValueFactory<>("specName"));
        colPrinterOwnerName.setCellValueFactory(new PropertyValueFactory<>("ownerName"));
        colPrinterStatus.setCellValueFactory(new PropertyValueFactory<>("printerStatus"));
        colPrinterStatus.setCellFactory(Cells.statusPill());
        cbPrinterStatus.setItems(FXCollections.observableArrayList("Free", "Printing", "Maintenance"));
        cbPrinterStatus.setConverter(converter(Cells::title));
        cbPrinterSpec.setConverter(converter(s -> s.getBrand() + " " + s.getModelName()));
        cbPrinterOwner.setConverter(converter(User::getFio));
        printersTable.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n != null) {
                select(cbPrinterSpec, s -> s.getSpecID() == n.getSpecID());
                select(cbPrinterOwner, u -> u.getUserID() == n.getOwnerID());
                cbPrinterStatus.setValue(n.getPrinterStatus());
            }
        });
    }

    private void refreshPrinters() {
        printersTable.setItems(FXCollections.observableArrayList(printerDAO.getAll()));
    }

    private UserPrinter readPrinterForm() {
        if (cbPrinterSpec.getValue() == null || cbPrinterOwner.getValue() == null || cbPrinterStatus.getValue() == null) {
            throw new ValidationException("Выберите модель принтера, владельца и статус.");
        }
        return new UserPrinter(0, cbPrinterSpec.getValue().getSpecID(), cbPrinterOwner.getValue().getUserID(),
                cbPrinterStatus.getValue(), "", "");
    }

    @FXML private void handlePrinterAdd() {
        Ui.run("Добавление принтера", () -> {
            printerDAO.add(readPrinterForm());
            refreshPrinters();
        });
    }

    @FXML private void handlePrinterUpdate() {
        Ui.run("Изменение принтера", () -> {
            UserPrinter sel = selected(printersTable, "принтер");
            UserPrinter p = readPrinterForm();
            p.setPrinterID(sel.getPrinterID());
            printerDAO.update(p);
            refreshPrinters();
        });
    }

    @FXML private void handlePrinterDelete() {
        Ui.run("Удаление принтера", () -> {
            UserPrinter sel = selected(printersTable, "принтер");
            if (Ui.confirm("Удалить принтер №" + sel.getPrinterID() + "?")) {
                printerDAO.delete(sel.getPrinterID());
                refreshPrinters();
            }
        });
    }

    // ═══ МАТЕРИАЛЫ ═══
    private void setupMaterials() {
        colMatId.setCellValueFactory(new PropertyValueFactory<>("materialID"));
        colMatOwnerName.setCellValueFactory(new PropertyValueFactory<>("ownerName"));
        colMatType.setCellValueFactory(new PropertyValueFactory<>("materialType"));
        colMatColor.setCellValueFactory(new PropertyValueFactory<>("color"));
        colMatGrams.setCellValueFactory(new PropertyValueFactory<>("remainingGrams"));
        colMatGrams.setCellFactory(Cells.grams());
        cbMatType.setItems(FXCollections.observableArrayList("PLA", "ABS", "PETG", "TPU", "Nylon"));
        cbMatOwner.setConverter(converter(User::getFio));
        materialsTable.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n != null) {
                select(cbMatOwner, u -> u.getUserID() == n.getOwnerID());
                cbMatType.setValue(n.getMaterialType());
                txtMatColor.setText(n.getColor());
                txtMatGrams.setText(String.valueOf(n.getRemainingGrams()));
            }
        });
    }

    private void refreshMaterials() {
        materialsTable.setItems(FXCollections.observableArrayList(materialDAO.getAll()));
    }

    private UserMaterial readMaterialForm() {
        if (cbMatOwner.getValue() == null || cbMatType.getValue() == null) {
            throw new ValidationException("Выберите владельца и тип пластика.");
        }
        String color = Validator.requireNotBlank(txtMatColor.getText(), "Цвет");
        int grams = Validator.parseInt(txtMatGrams.getText(), "Остаток", 0, 10_000);
        return new UserMaterial(0, cbMatOwner.getValue().getUserID(), cbMatType.getValue(), color, grams, "");
    }

    @FXML private void handleMatAdd() {
        Ui.run("Добавление катушки", () -> {
            materialDAO.add(readMaterialForm());
            refreshMaterials();
        });
    }

    @FXML private void handleMatUpdate() {
        Ui.run("Изменение катушки", () -> {
            UserMaterial sel = selected(materialsTable, "катушку");
            UserMaterial m = readMaterialForm();
            m.setMaterialID(sel.getMaterialID());
            materialDAO.update(m);
            refreshMaterials();
        });
    }

    @FXML private void handleMatDelete() {
        Ui.run("Удаление катушки", () -> {
            UserMaterial sel = selected(materialsTable, "катушку");
            if (Ui.confirm("Удалить катушку №" + sel.getMaterialID() + "?")) {
                materialDAO.delete(sel.getMaterialID());
                refreshMaterials();
            }
        });
    }

    // ═══ ЗАДАНИЯ ═══
    private void setupJobs() {
        colJobId.setCellValueFactory(new PropertyValueFactory<>("jobID"));
        colJobUserName.setCellValueFactory(new PropertyValueFactory<>("userName"));
        colJobModelName.setCellValueFactory(new PropertyValueFactory<>("modelName"));
        colJobPrinterName.setCellValueFactory(new PropertyValueFactory<>("printerName"));
        colJobMatInfo.setCellValueFactory(new PropertyValueFactory<>("materialInfo"));
        colJobProgress.setCellValueFactory(new PropertyValueFactory<>("progress"));
        colJobProgress.setCellFactory(Cells.progress());
        colJobStatus.setCellValueFactory(new PropertyValueFactory<>("jobStatus"));
        colJobStatus.setCellFactory(Cells.statusPill());
        colJobStart.setCellValueFactory(new PropertyValueFactory<>("startTime"));
        colJobEnd.setCellValueFactory(new PropertyValueFactory<>("endTime"));
        cbJobStatus.setItems(FXCollections.observableArrayList("Completed", "Failed"));
        cbJobStatus.setConverter(converter(Cells::title));
        bindSearch(jobsTable, jobsList, txtJobSearch,
                j -> j.getUserName() + " " + j.getModelName() + " " + j.getPrinterName());
    }

    private void refreshJobs() {
        jobsList.setAll(jobDAO.getAll());
    }

    @FXML private void handleJobUpdate() {
        Ui.run("Изменение задания", () -> {
            PrintJob sel = selected(jobsTable, "задание");
            if (cbJobStatus.getValue() == null) {
                throw new ValidationException("Выберите новый статус.");
            }
            if (!"Printing".equals(sel.getJobStatus()) && !"In Queue".equals(sel.getJobStatus())) {
                throw new ValidationException("Задание уже завершено.");
            }
            jobDAO.finishJob(sel.getJobID(), sel.getPrinterID(), cbJobStatus.getValue());
            refreshJobs();
            refreshPrinters();
        });
    }

    @FXML private void handleJobDelete() {
        Ui.run("Удаление задания", () -> {
            PrintJob sel = selected(jobsTable, "задание");
            if ("Printing".equals(sel.getJobStatus())) {
                throw new ValidationException("Сначала завершите или отмените печать.");
            }
            if (Ui.confirm("Удалить задание №" + sel.getJobID() + " из истории?")) {
                jobDAO.delete(sel.getJobID());
                refreshJobs();
            }
        });
    }

    // ═══ СПРАВОЧНИКИ ═══
    private void setupDictionaries() {
        colSpecId.setCellValueFactory(new PropertyValueFactory<>("specID"));
        colSpecBrand.setCellValueFactory(new PropertyValueFactory<>("brand"));
        colSpecModel.setCellValueFactory(new PropertyValueFactory<>("modelName"));
        colSpecSpeed.setCellValueFactory(new PropertyValueFactory<>("printSpeedMax"));
        specsTable.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n != null) {
                txtSpecBrand.setText(n.getBrand());
                txtSpecModel.setText(n.getModelName());
                txtSpecSpeed.setText(String.valueOf(n.getPrintSpeedMax()));
            }
        });
        colCatId.setCellValueFactory(new PropertyValueFactory<>("categoryID"));
        colCatName.setCellValueFactory(new PropertyValueFactory<>("categoryName"));
        categoriesTable.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n != null) {
                txtCatName.setText(n.getCategoryName());
            }
        });
    }

    private void refreshDictionaries() {
        List<PrinterSpec> specs = specDAO.getAll();
        specsTable.setItems(FXCollections.observableArrayList(specs));
        cbPrinterSpec.setItems(FXCollections.observableArrayList(specs));
        List<Category> cats = categoryDAO.getAll();
        categoriesTable.setItems(FXCollections.observableArrayList(cats));
        cbModelCategory.setItems(FXCollections.observableArrayList(cats));
    }

    private PrinterSpec readSpecForm() {
        return new PrinterSpec(0, Validator.requireNotBlank(txtSpecBrand.getText(), "Бренд"),
                Validator.requireNotBlank(txtSpecModel.getText(), "Модель"),
                Validator.parseInt(txtSpecSpeed.getText(), "Скорость", 1, 2000));
    }

    @FXML private void handleSpecAdd() {
        Ui.run("Добавление модели принтера", () -> {
            specDAO.add(readSpecForm());
            clearSpecFields();
            refreshDictionaries();
        });
    }

    @FXML private void handleSpecUpdate() {
        Ui.run("Изменение модели принтера", () -> {
            PrinterSpec sel = selected(specsTable, "модель принтера");
            PrinterSpec p = readSpecForm();
            p.setSpecID(sel.getSpecID());
            specDAO.update(p);
            clearSpecFields();
            refreshDictionaries();
            refreshPrinters();
        });
    }

    @FXML private void handleSpecDelete() {
        Ui.run("Удаление модели принтера", () -> {
            PrinterSpec sel = selected(specsTable, "модель принтера");
            if (Ui.confirm("Удалить «" + sel.getBrand() + " " + sel.getModelName() + "»?")) {
                specDAO.delete(sel.getSpecID());
                clearSpecFields();
                refreshDictionaries();
            }
        });
    }

    private void clearSpecFields() {
        txtSpecBrand.clear();
        txtSpecModel.clear();
        txtSpecSpeed.clear();
        specsTable.getSelectionModel().clearSelection();
    }

    @FXML private void handleCatAdd() {
        Ui.run("Добавление категории", () -> {
            categoryDAO.add(new Category(0, Validator.requireNotBlank(txtCatName.getText(), "Категория")));
            txtCatName.clear();
            refreshDictionaries();
        });
    }

    @FXML private void handleCatUpdate() {
        Ui.run("Изменение категории", () -> {
            Category sel = selected(categoriesTable, "категорию");
            sel.setCategoryName(Validator.requireNotBlank(txtCatName.getText(), "Категория"));
            categoryDAO.update(sel);
            txtCatName.clear();
            refreshDictionaries();
            refreshModels();
        });
    }

    @FXML private void handleCatDelete() {
        Ui.run("Удаление категории", () -> {
            Category sel = selected(categoriesTable, "категорию");
            if (Ui.confirm("Удалить категорию «" + sel.getCategoryName() + "»?")) {
                categoryDAO.delete(sel.getCategoryID());
                txtCatName.clear();
                refreshDictionaries();
            }
        });
    }

    // ═══ БЕЗОПАСНОСТЬ ═══
    private void setupSecurity() {
        colAuditId.setCellValueFactory(new PropertyValueFactory<>("logId"));
        colAuditTime.setCellValueFactory(new PropertyValueFactory<>("changeTime"));
        colAuditTable.setCellValueFactory(new PropertyValueFactory<>("tableName"));
        colAuditAction.setCellValueFactory(new PropertyValueFactory<>("action"));
        colAuditAction.setCellFactory(Cells.statusPill());
        colAuditUser.setCellValueFactory(new PropertyValueFactory<>("changedBy"));
        colAuditDetails.setCellValueFactory(new PropertyValueFactory<>("details"));
    }

    private void refreshAudit() {
        List<AuditEntry> entries = auditDAO.getRecent(200);
        auditTable.setItems(FXCollections.observableArrayList(entries));
        overviewAuditTable.setItems(FXCollections.observableArrayList(entries.subList(0, Math.min(8, entries.size()))));
    }

    @FXML private void handleRefreshAudit() {
        Ui.run("Обновление журнала", this::refreshAudit);
    }

    // ═══ ВЫХОД ═══
    @FXML
    private void handleLogout() {
        Ui.run("Выход", () -> {
            userDAO.clearRememberToken(SessionManager.getCurrentUserId());
            RememberMe.clear();
            LOG.info("Выход администратора " + SessionManager.getCurrentUserEmail());
            SessionManager.logout();
            Navigator.toLogin((Stage) pages.getScene().getWindow());
        });
    }

    // ═══ УТИЛИТЫ ═══
    private static <T> T selected(TableView<T> table, String what) {
        T sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) {
            throw new ValidationException("Выберите " + what + " в таблице.");
        }
        return sel;
    }

    private static <T> void select(ComboBox<T> cb, Predicate<T> p) {
        cb.getItems().stream().filter(p).findFirst().ifPresentOrElse(cb::setValue, () -> cb.setValue(null));
    }

    private static <T> void bindSearch(TableView<T> table, ObservableList<T> source, TextField search,
                                       Function<T, String> text) {
        FilteredList<T> filtered = new FilteredList<>(source, x -> true);
        search.textProperty().addListener((obs, o, n) -> {
            String q = n == null ? "" : n.trim().toLowerCase();
            filtered.setPredicate(x -> q.isEmpty() || text.apply(x).toLowerCase().contains(q));
        });
        table.setItems(filtered);
    }

    private static <T> StringConverter<T> converter(Function<T, String> f) {
        return new StringConverter<>() {
            @Override public String toString(T t) { return t == null ? "" : f.apply(t); }
            @Override public T fromString(String s) { return null; }
        };
    }
}
