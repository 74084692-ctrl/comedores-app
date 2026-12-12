-- =====================================================================
-- MINIMO PRIVILEGIO en la base de datos (recomendado para produccion)
-- Ejecutar como root DESPUES de que las tablas existan (db/script.sql).
-- En ese modo se cambia spring.jpa.hibernate.ddl-auto a "validate".
-- =====================================================================
CREATE USER IF NOT EXISTS 'comedores_app'@'%' IDENTIFIED BY 'CAMBIA-ESTA-CLAVE';

-- La aplicacion solo puede leer y escribir datos; no puede crear ni borrar tablas
GRANT SELECT, INSERT, UPDATE, DELETE ON comedores_app.comedor      TO 'comedores_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON comedores_app.usuario      TO 'comedores_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON comedores_app.beneficiario TO 'comedores_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON comedores_app.racion       TO 'comedores_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON comedores_app.insumo       TO 'comedores_app'@'%';

-- INTEGRIDAD: la bitacora es de solo anexar. Ni siquiera la aplicacion puede modificarla o borrarla.
GRANT SELECT, INSERT ON comedores_app.auditoria TO 'comedores_app'@'%';

FLUSH PRIVILEGES;
