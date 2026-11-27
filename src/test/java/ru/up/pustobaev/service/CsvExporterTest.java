package ru.up.pustobaev.service;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class CsvExporterTest {

    @Test
    public void escapesSeparatorsAndQuotes() {
        assertEquals("plain", CsvExporter.escape("plain"));
        assertEquals("\"a;b\"", CsvExporter.escape("a;b"));
        assertEquals("\"Ваза \"\"Спираль\"\"\"", CsvExporter.escape("Ваза \"Спираль\""));
        assertEquals("", CsvExporter.escape(null));
    }

    @Test
    public void buildsRowsWithCrLf() {
        String csv = CsvExporter.toCsv(List.of("№", "Модель"), List.of(List.of("1", "Дракон")));
        assertEquals("№;Модель\r\n1;Дракон\r\n", csv);
    }

    @Test
    public void writesFileWithBom() throws Exception {
        Path tmp = Files.createTempFile("jobs", ".csv");
        CsvExporter.write(tmp, List.of("A"), List.of(List.of("Б")));
        String content = Files.readString(tmp, StandardCharsets.UTF_8);
        assertTrue(content.startsWith("﻿"));
        Files.delete(tmp);
    }
}
