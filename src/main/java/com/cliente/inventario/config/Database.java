package com.cliente.inventario.config;

import java.nio.file.*;
import java.sql.*;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Database {
    private static final Logger log = LoggerFactory.getLogger(Database.class);

    private static final String DATA_DIR = "data";
    private static final String DB_PATH  = DATA_DIR + "/inventario.db";
    private static final String JDBC_URL = "jdbc:sqlite:" + DB_PATH;

    // ⚠️ Debe ir ANTES del bloque static, porque init() la usará.
    private static final Pattern STMT_SPLIT = Pattern.compile(";\\s*(?:\\r?\\n|$)");

    static {
        try {
            Files.createDirectories(Paths.get(DATA_DIR));
        } catch (Exception e) {
            throw new RuntimeException("No se pudo crear carpeta de datos", e);
        }
        init();
    }

    public static Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(JDBC_URL);
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON;");
            st.execute("PRAGMA journal_mode = WAL;");
            st.execute("PRAGMA synchronous = NORMAL;");
        }
        return conn;
    }

    private static void init() {
        try (Connection c = getConnection()) {
            boolean tableExists;
            try (ResultSet rs = c.getMetaData().getTables(null, null, "producto", null)) {
                tableExists = rs.next();
            }

            if (!tableExists) {
                log.info("Inicializando esquema SQLite...");
                runSqlResource(c, "/db/schema.sql");
            }

            // Cargar sample_data si producto está vacío
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM producto")) {
                if (rs.next() && rs.getInt(1) == 0) {
                    log.info("Cargando datos iniciales (sample_data.sql)...");
                    runSqlResource(c, "/db/sample_data.sql");
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Error inicializando la BD", e);
        }
    }

    private static void runSqlResource(Connection c, String resPath) throws Exception {
        try (var in = Database.class.getResourceAsStream(resPath)) {
            if (in == null) throw new RuntimeException("Recurso no encontrado: " + resPath);
            String rawSql = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);

            // Quitar comentarios '--' y líneas vacías
            StringBuilder cleaned = new StringBuilder();
            try (var reader = new java.io.BufferedReader(new java.io.StringReader(rawSql))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String t = line.trim();
                    if (t.startsWith("--") || t.isEmpty()) continue;
                    cleaned.append(line).append("\n");
                }
            }

            // Separar por ';' al final de línea o fin de archivo
            String[] statements = STMT_SPLIT.split(cleaned.toString());
            for (String s : statements) {
                String stmt = s.trim();
                if (stmt.isEmpty()) continue;
                try (Statement st = c.createStatement()) {
                    st.execute(stmt);
                }
            }
        }
    }
}
