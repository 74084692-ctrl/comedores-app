package com.example.comedores.seguridad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

class JsonUtilTest {

    @Test
    void escapaComillasYSaltosDeLinea() {
        assertEquals("a\\\"b\\nc", JsonUtil.escapar("a\"b\nc"));
    }

    @Test
    void neutralizaEtiquetasHtml() {
        assertFalse(JsonUtil.escapar("<script>alert(1)</script>").contains("<"));
    }

    @Test
    void generaJsonConTiposBasicos() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("estado", 401);
        m.put("mensaje", "Hola \"mundo\"");
        m.put("ok", true);
        m.put("nulo", null);
        assertEquals("{\"estado\":401,\"mensaje\":\"Hola \\\"mundo\\\"\",\"ok\":true,\"nulo\":null}", JsonUtil.aJson(m));
    }
}
