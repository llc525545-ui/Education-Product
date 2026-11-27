package ru.up.pustobaev.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Экспорт табличных данных в CSV (новая функция №3 — отчёт о заданиях печати).
 * Разделитель «;» и BOM в начале файла — чтобы Excel корректно открыл кириллицу.
 */
public final class CsvExporter {
    public static final char SEP = ';';

    private CsvExporter() { }

    /** Экранирование значения по RFC 4180. */
    public static String escape(String value) {
        if (value == null) {
            return "";
        }
        boolean needQuotes = value.indexOf(SEP) >= 0 || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0;
        String v = value.replace("\"", "\"\"");
        return needQuotes ? "\"" + v + "\"" : v;
    }

    public static String toCsv(List<String> header, List<List<String>> rows) {
        StringBuilder sb = new StringBuilder();
        appendRow(sb, header);
        for (List<String> r : rows) {
            appendRow(sb, r);
        }
        return sb.toString();
    }

    private static void appendRow(StringBuilder sb, List<String> cells) {
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) {
                sb.append(SEP);
            }
            sb.append(escape(cells.get(i)));
        }
        sb.append("\r\n");
    }

    public static void write(Path file, List<String> header, List<List<String>> rows) throws IOException {
        String content = "﻿" + toCsv(header, rows);
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }
}
