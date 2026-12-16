package com.sistemaventasweb.migration;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

/** Guards del Nivel 0: V1__baseline.sql (solo esquema, 11 tablas del dump) y
 *  R__seed_demo_data.sql (ids/filas del dump, idempotente con INSERT IGNORE). */
class MigrationFilesTest {

    private static final List<String> TABLAS = List.of("rol", "usuario", "categoria", "cliente",
            "metodo_pago", "comprobante_numero", "producto", "venta", "detalle_venta",
            "cierre_caja", "detalle_cierre_caja");

    // {tabla, pk, ids esperados (mismos que el dump original db_techstore.sql)}
    private static final String[][] SEMILLA = {
            {"rol", "id_rol", "1,2"},
            {"usuario", "id_usuario", "1,2"},
            {"categoria", "id_categoria", "2,4,8,10,16"},
            {"cliente", "id_cliente", "1,2,3,4,5,6"},
            {"metodo_pago", "id_metodo_pago", "1,2,3,4,5"},
            {"comprobante_numero", "id", "1,2"},
            {"producto", "id_producto", "1,2,3,4,5"},
            {"venta", "id_venta", "1,2,3,4,5"},
            {"detalle_venta", "id_detalle_venta", "1,2,3,4,5,6,7,8,9"},
    };

    private static String leer(String ruta) throws IOException {
        try (InputStream in = MigrationFilesTest.class.getClassLoader().getResourceAsStream(ruta)) {
            assertNotNull(in, "no existe en classpath: " + ruta);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static int contar(Pattern p, String texto) {
        return (int) p.matcher(texto).results().count();
    }

    @Test
    void v1EsquemaSoloConLasOnceTablas() throws IOException {
        String v1 = leer("db/migration/V1__baseline.sql");
        for (String tabla : TABLAS) {
            assertTrue(Pattern.compile("CREATE TABLE " + tabla + " \\(").matcher(v1).find(),
                    "V1 debe crear la tabla: " + tabla);
        }
        assertEquals(0, contar(Pattern.compile("(?i)\\bINSERT\\b|\\bREPLACE\\b"), v1),
                "V1 es solo esquema: los datos viven en db/seed");
    }

    @Test
    void seedPreservaIdsYFilasDelDump() throws IOException {
        String seed = leer("db/seed/R__seed_demo_data.sql");
        for (String[] fila : SEMILLA) {
            assertTrue(seed.contains("INSERT IGNORE INTO " + fila[0] + " (" + fila[1] + ","),
                    "el seed debe insertar " + fila[0] + " con " + fila[1] + " explicito");
            for (String id : fila[2].split(",")) {
                assertTrue(Pattern.compile("\\(" + id + ",").matcher(seed).find(),
                        "el seed debe contener " + fila[0] + " con " + fila[1] + "=" + id);
            }
        }
        assertTrue(seed.contains("admin@techstore.com"));
        assertTrue(seed.contains("vendedor@techstore.com"));
    }

    @Test
    void seedIdempotenteInsertIgnore() throws IOException {
        String seed = leer("db/seed/R__seed_demo_data.sql");
        int inserts = contar(Pattern.compile("(?i)\\bINSERT\\b"), seed);
        int ignores = contar(Pattern.compile("(?i)\\bINSERT\\s+IGNORE\\b"), seed);
        assertTrue(inserts > 0, "el seed debe tener INSERTs");
        assertEquals(inserts, ignores, "todo INSERT del seed debe ser INSERT IGNORE (migracion repetible)");
    }
}
