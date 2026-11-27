package ru.up.pustobaev.ui;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.util.Callback;

import java.util.Map;

/** Фабрики ячеек таблиц: статусы-«пилюли» и полоски прогресса вместо голых чисел и слов. */
public final class Cells {
    /** Статус -> {подпись по-русски, CSS-класс цвета}. */
    private static final Map<String, String[]> STATUS = Map.ofEntries(
            Map.entry("Free", new String[]{"Свободен", "pill-green"}),
            Map.entry("Printing", new String[]{"Печатает", "pill-orange"}),
            Map.entry("Maintenance", new String[]{"Обслуживание", "pill-grey"}),
            Map.entry("In Queue", new String[]{"В очереди", "pill-blue"}),
            Map.entry("Completed", new String[]{"Завершено", "pill-green"}),
            Map.entry("Failed", new String[]{"Отменено", "pill-red"}),
            Map.entry("Approved", new String[]{"Одобрена", "pill-green"}),
            Map.entry("Pending", new String[]{"На модерации", "pill-amber"}),
            Map.entry("Rejected", new String[]{"Отклонена", "pill-red"}),
            Map.entry("OK", new String[]{"Активен", "pill-green"}),
            Map.entry("LOCKED", new String[]{"Временно заблокирован", "pill-amber"}),
            Map.entry("BLOCKED", new String[]{"Заблокирован", "pill-red"}),
            Map.entry("Admin", new String[]{"Администратор", "pill-blue"}),
            Map.entry("User", new String[]{"Пользователь", "pill-grey"}),
            Map.entry("LOCK", new String[]{"LOCK", "pill-amber"}),
            Map.entry("BLOCK", new String[]{"BLOCK", "pill-red"}),
            Map.entry("UNLOCK", new String[]{"UNLOCK", "pill-green"}),
            Map.entry("UPDATE", new String[]{"UPDATE", "pill-blue"}));

    private Cells() { }

    public static String title(String status) {
        String[] s = STATUS.get(status);
        return s == null ? (status == null ? "" : status) : s[0];
    }

    public static Label pill(String status) {
        String[] s = STATUS.getOrDefault(status, new String[]{status, "pill-grey"});
        Label l = new Label(s[0]);
        l.getStyleClass().addAll("pill", s[1]);
        return l;
    }

    public static <S> Callback<TableColumn<S, String>, TableCell<S, String>> statusPill() {
        return col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                setGraphic(empty || item == null ? null : pill(item));
            }
        };
    }

    public static <S> Callback<TableColumn<S, Integer>, TableCell<S, Integer>> progress() {
        return col -> new TableCell<>() {
            private final ProgressBar bar = new ProgressBar();
            private final Label pct = new Label();
            private final HBox box = new HBox(8, bar, pct);

            {
                box.setAlignment(Pos.CENTER_LEFT);
                HBox.setHgrow(bar, Priority.ALWAYS);
                bar.setMaxWidth(Double.MAX_VALUE);
                pct.setMinWidth(36);
                pct.getStyleClass().add("muted");
            }

            @Override
            protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                bar.setProgress(item / 100.0);
                bar.getStyleClass().remove("progress-done");
                if (item >= 100) {
                    bar.getStyleClass().add("progress-done");
                }
                pct.setText(item + "%");
                setGraphic(box);
            }
        };
    }

    /** Граммы с цветовой индикацией остатка катушки. */
    public static <S> Callback<TableColumn<S, Integer>, TableCell<S, Integer>> grams() {
        return col -> new TableCell<>() {
            @Override
            protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                Label l = new Label(item + " г");
                l.getStyleClass().add("pill");
                l.getStyleClass().add(item < 200 ? "pill-red" : item < 500 ? "pill-amber" : "pill-green");
                setGraphic(l);
            }
        };
    }
}
