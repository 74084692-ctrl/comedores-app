-- =====================================================================
-- Esquema de la base de datos "comedores_app" (MySQL 8.4)
-- La aplicacion crea estas tablas sola (spring.jpa.hibernate.ddl-auto=update);
-- este script sirve para documentar el modelo o crearlo a mano.
-- =====================================================================
CREATE DATABASE IF NOT EXISTS comedores_app CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE comedores_app;

CREATE TABLE IF NOT EXISTS comedor (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  nombre      VARCHAR(120) NOT NULL,
  direccion   VARCHAR(200) NOT NULL,
  distrito    VARCHAR(60)  NOT NULL,
  capacidad   INT          NOT NULL,
  activo      BIT          NOT NULL DEFAULT 1,
  creado_en   DATETIME(6)  NOT NULL,
  CONSTRAINT uk_comedor_nombre UNIQUE (nombre)
);

CREATE TABLE IF NOT EXISTS usuario (
  id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
  usuario            VARCHAR(30)  NOT NULL,
  correo             VARCHAR(120) NOT NULL,
  nombre_completo    VARCHAR(120) NOT NULL,
  password_hash      VARCHAR(100) NOT NULL,          -- BCrypt, nunca texto plano
  rol                VARCHAR(20)  NOT NULL,          -- ADMIN | RESPONSABLE | CONSULTA
  estado             VARCHAR(20)  NOT NULL,          -- PENDIENTE | ACTIVO | INACTIVO
  comedor_id         BIGINT NULL,
  intentos_fallidos  INT NOT NULL DEFAULT 0,
  bloqueado_hasta    DATETIME(6) NULL,
  creado_en          DATETIME(6) NOT NULL,
  ultimo_acceso      DATETIME(6) NULL,
  CONSTRAINT uk_usuario_usuario UNIQUE (usuario),
  CONSTRAINT uk_usuario_correo  UNIQUE (correo),
  CONSTRAINT fk_usuario_comedor FOREIGN KEY (comedor_id) REFERENCES comedor (id)
);

CREATE TABLE IF NOT EXISTS beneficiario (
  id                    BIGINT AUTO_INCREMENT PRIMARY KEY,
  comedor_id            BIGINT NOT NULL,
  nombre_completo       VARCHAR(120) NOT NULL,
  dni_cifrado           VARCHAR(200) NOT NULL,       -- AES-256-GCM
  dni_hash              VARCHAR(64)  NOT NULL,       -- HMAC-SHA-256 (busqueda y duplicados)
  categoria             VARCHAR(30)  NOT NULL,
  consentimiento        BIT NOT NULL,                -- Ley 29733
  fecha_consentimiento  DATE NULL,
  activo                BIT NOT NULL DEFAULT 1,
  creado_en             DATETIME(6) NOT NULL,
  CONSTRAINT uk_beneficiario_comedor_dni UNIQUE (comedor_id, dni_hash),
  CONSTRAINT fk_beneficiario_comedor FOREIGN KEY (comedor_id) REFERENCES comedor (id),
  INDEX idx_beneficiario_nombre (nombre_completo)
);

CREATE TABLE IF NOT EXISTS racion (
  id               BIGINT AUTO_INCREMENT PRIMARY KEY,
  comedor_id       BIGINT NOT NULL,
  beneficiario_id  BIGINT NOT NULL,
  fecha            DATE NOT NULL,
  tipo             VARCHAR(20) NOT NULL,             -- DESAYUNO | ALMUERZO | CENA
  registrado_por   VARCHAR(30) NOT NULL,
  creado_en        DATETIME(6) NOT NULL,
  -- Integridad: una racion de cada tipo por persona y por dia
  CONSTRAINT uk_racion_dia UNIQUE (beneficiario_id, fecha, tipo),
  CONSTRAINT fk_racion_comedor FOREIGN KEY (comedor_id) REFERENCES comedor (id),
  CONSTRAINT fk_racion_beneficiario FOREIGN KEY (beneficiario_id) REFERENCES beneficiario (id),
  INDEX idx_racion_comedor_fecha (comedor_id, fecha)
);

CREATE TABLE IF NOT EXISTS insumo (
  id             BIGINT AUTO_INCREMENT PRIMARY KEY,
  comedor_id     BIGINT NOT NULL,
  nombre         VARCHAR(100) NOT NULL,
  unidad         VARCHAR(20)  NOT NULL,
  stock          DECIMAL(10,2) NOT NULL,
  stock_minimo   DECIMAL(10,2) NOT NULL,
  actualizado_en DATETIME(6) NOT NULL,
  CONSTRAINT uk_insumo_comedor_nombre UNIQUE (comedor_id, nombre),
  CONSTRAINT fk_insumo_comedor FOREIGN KEY (comedor_id) REFERENCES comedor (id)
);

CREATE TABLE IF NOT EXISTS auditoria (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  fecha        DATETIME(6) NOT NULL,
  usuario      VARCHAR(30) NOT NULL,
  accion       VARCHAR(40) NOT NULL,
  entidad      VARCHAR(40) NULL,
  entidad_id   VARCHAR(40) NULL,
  detalle      VARCHAR(500) NULL,
  ip           VARCHAR(45) NULL,
  hash_previo  VARCHAR(64) NOT NULL,                 -- hash del registro anterior (cadena)
  hash         VARCHAR(64) NOT NULL,
  INDEX idx_auditoria_fecha (fecha)
);
