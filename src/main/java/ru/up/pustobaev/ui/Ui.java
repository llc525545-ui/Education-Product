package ru.up.pustobaev.ui;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import ru.up.pustobaev.exception.DataAccessException;
import ru.up.pustobaev.exception.ValidationException;

import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Единая точка показа сообщений и обработки исключений в интерфейсе.
 * Любое действие пользователя выполняется через {@link #run(String, Action)}:
 * ошибки ввода, ошибки БД и непредвиденные исключения перехватываются,
 * записываются в журнал и показываются пользователю, а приложение продолжает работу.
 */
public final class Ui {
    private static final Logger LOG = Logger.getLogger(Ui.class.getName());
    public static final String CSS = Objects.requireNonNull(
            Ui.class.getResource("/ru/up/pustobaev/app.css")).toExternalForm();

    @FunctionalInterface
    public interface Action {
        void run() throws Exception;
    }

    private Ui() { }

    /** Выполнить действие с обработкой исключений. @return true, если действие завершилось без ошибок */
    public static boolean run(String actionName, Action action) {
        try {
            action.run();
            return true;
        } catch (ValidationException e) {
            LOG.fine(() -> actionName + ": ошибка ввода — " + e.getMessage());
            warn(e.getMessage());
        } catch (DataAccessException e) {
            LOG.log(Level.WARNING, actionName + ": ошибка БД", e);
            error(e.getUserMessage());
        } catch (Exception e) {
            LOG.log(Level.SEVERE, actionName + ": непредвиденная ошибка", e);
            error("Непредвиденная ошибка: " + e.getMessage() + "\nПодробности записаны в журнал logs/app-0.log");
        }
        return false;
    }

    private static Alert styled(Alert.AlertType type, String msg) {
        Alert a = new Alert(type);
        a.setHeaderText(null);
        a.setTitle("3D Print Service");
        a.setContentText(msg);
        DialogPane pane = a.getDialogPane();
        pane.getStylesheets().add(CSS);
        pane.setMinWidth(380);
        return a;
    }

    public static void warn(String msg) {
        styled(Alert.AlertType.WARNING, msg).showAndWait();
    }

    public static void error(String msg) {
        styled(Alert.AlertType.ERROR, msg).showAndWait();
    }

    public static void info(String msg) {
        styled(Alert.AlertType.INFORMATION, msg).showAndWait();
    }

    public static boolean confirm(String msg) {
        Alert a = styled(Alert.AlertType.CONFIRMATION, msg);
        ButtonType yes = new ButtonType("Да", ButtonBar.ButtonData.OK_DONE);
        ButtonType no = new ButtonType("Отмена", ButtonBar.ButtonData.CANCEL_CLOSE);
        a.getButtonTypes().setAll(yes, no);
        return a.showAndWait().filter(b -> b == yes).isPresent();
    }
}
