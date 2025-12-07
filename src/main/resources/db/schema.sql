-- === Esquema base para SQLite ===

PRAGMA foreign_keys = ON;

-- Tabla de productos
CREATE TABLE IF NOT EXISTS producto (
  id             INTEGER PRIMARY KEY AUTOINCREMENT,
  nombre         TEXT NOT NULL UNIQUE,
  stock_minimo   INTEGER NOT NULL DEFAULT 0,
  stock_inicial  INTEGER NOT NULL DEFAULT 0,  -- <== NUEVO: requerido por sample_data
  activo         INTEGER NOT NULL DEFAULT 1   -- 1 = activo, 0 = inactivo
);

-- Tabla de movimientos (si ya la tienes, deja tu versión; esta es una segura)
CREATE TABLE IF NOT EXISTS movimiento (
  id            INTEGER PRIMARY KEY AUTOINCREMENT,
  producto_id   INTEGER NOT NULL,
  tipo          TEXT NOT NULL,               -- PRODUCCION | INGRESO | CONSUMO | DESPACHO | AJUSTE
  cantidad      REAL NOT NULL,
  observacion   TEXT,
  fecha_hora    TEXT NOT NULL DEFAULT (datetime('now','localtime')),
  FOREIGN KEY(producto_id) REFERENCES producto(id) ON DELETE CASCADE
);

-- Índices útiles
CREATE INDEX IF NOT EXISTS idx_mov_prod_fecha ON movimiento(producto_id, fecha_hora);
CREATE INDEX IF NOT EXISTS idx_mov_tipo ON movimiento(tipo);
