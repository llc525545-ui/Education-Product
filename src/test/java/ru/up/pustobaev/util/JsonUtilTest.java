package ru.up.pustobaev.util;

import org.junit.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;

public class JsonUtilTest {

    @Test
    public void serializesNestedStructures() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", 1);
        m.put("name", "Ваза \"Спираль\"");
        m.put("tags", List.of("PLA", true));
        m.put("none", null);
        assertEquals("{\"id\":1,\"name\":\"Ваза \\\"Спираль\\\"\",\"tags\":[\"PLA\",true],\"none\":null}",
                JsonUtil.toJson(m));
    }

    @Test
    public void parsesObject() {
        Map<String, Object> m = JsonUtil.parseObject("{ \"userId\": 2, \"price\": 1.5, \"ok\": true, \"s\": \"a\\nb\" }");
        assertEquals(2L, m.get("userId"));
        assertEquals(1.5, (Double) m.get("price"), 1e-9);
        assertEquals(Boolean.TRUE, m.get("ok"));
        assertEquals("a\nb", m.get("s"));
    }

    @Test
    public void roundTrip() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("a", "Принтер №1");
        m.put("b", 10L);
        assertEquals(m, JsonUtil.parseObject(JsonUtil.toJson(m)));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsBrokenJson() {
        JsonUtil.parseObject("{\"userId\": 2");
    }
}
