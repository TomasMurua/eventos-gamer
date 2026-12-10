-- Migracion de una base de la semana 5 al esquema con gestion de usuarios (semana 6) y moderacion de
-- comentarios (semana 7), sin perder datos. Se puede ejecutar mas de una vez.
--
--   docker compose exec -T db sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD"' < db/migraciones/s7.sql
USE eventos_gamer;
SET NAMES utf8mb4;

-- Agrega una columna solo si todavia no existe
DROP PROCEDURE IF EXISTS agregar_columna;
DELIMITER //
CREATE PROCEDURE agregar_columna(IN tabla VARCHAR(64), IN columna VARCHAR(64), IN definicion VARCHAR(255))
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = 'eventos_gamer' AND table_name = tabla AND column_name = columna) THEN
        SET @sql := CONCAT('ALTER TABLE ', tabla, ' ADD COLUMN ', columna, ' ', definicion);
        PREPARE paso FROM @sql;
        EXECUTE paso;
        DEALLOCATE PREPARE paso;
    END IF;
END //
DELIMITER ;

CALL agregar_columna('usuarios', 'clave_cambiada_en', 'DATETIME NULL');
CALL agregar_columna('usuarios', 'version', 'BIGINT NOT NULL DEFAULT 0');
CALL agregar_columna('evento_comentarios', 'estado', 'VARCHAR(10) NOT NULL DEFAULT ''PUBLICADO''');
CALL agregar_columna('evento_comentarios', 'motivo_revision', 'VARCHAR(160) NULL');
CALL agregar_columna('evento_comentarios', 'moderado_por', 'BIGINT NULL');
CALL agregar_columna('evento_comentarios', 'moderado_en', 'DATETIME NULL');
DROP PROCEDURE agregar_columna;

-- Restricciones e indice de la moderacion (solo si faltan)
SET @falta := (SELECT COUNT(*) = 0 FROM information_schema.table_constraints
               WHERE table_schema = 'eventos_gamer' AND constraint_name = 'ck_comentarios_estado');
SET @sql := IF(@falta,
    'ALTER TABLE evento_comentarios ADD CONSTRAINT ck_comentarios_estado CHECK (estado IN (''PUBLICADO'', ''PENDIENTE'', ''RECHAZADO''))',
    'SELECT 1');
PREPARE paso FROM @sql;
EXECUTE paso;
DEALLOCATE PREPARE paso;

SET @falta := (SELECT COUNT(*) = 0 FROM information_schema.table_constraints
               WHERE table_schema = 'eventos_gamer' AND constraint_name = 'fk_comentarios_moderador');
SET @sql := IF(@falta,
    'ALTER TABLE evento_comentarios ADD CONSTRAINT fk_comentarios_moderador FOREIGN KEY (moderado_por) REFERENCES usuarios (id)',
    'SELECT 1');
PREPARE paso FROM @sql;
EXECUTE paso;
DEALLOCATE PREPARE paso;

SET @falta := (SELECT COUNT(*) = 0 FROM information_schema.statistics
               WHERE table_schema = 'eventos_gamer' AND table_name = 'evento_comentarios'
                 AND index_name = 'ix_comentarios_estado');
SET @sql := IF(@falta, 'CREATE INDEX ix_comentarios_estado ON evento_comentarios (estado, creado_en)', 'SELECT 1');
PREPARE paso FROM @sql;
EXECUTE paso;
DEALLOCATE PREPARE paso;

SET @falta := (SELECT COUNT(*) = 0 FROM information_schema.statistics
               WHERE table_schema = 'eventos_gamer' AND table_name = 'usuarios' AND index_name = 'ix_usuarios_rol');
SET @sql := IF(@falta, 'CREATE INDEX ix_usuarios_rol ON usuarios (rol, activo)', 'SELECT 1');
PREPARE paso FROM @sql;
EXECUTE paso;
DEALLOCATE PREPARE paso;

CREATE TABLE IF NOT EXISTS comentario_denuncias (
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    comentario_id BIGINT      NOT NULL,
    usuario_id    BIGINT      NOT NULL,
    motivo        VARCHAR(12) NOT NULL,
    creado_en     DATETIME    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_denuncias_comentario_usuario UNIQUE (comentario_id, usuario_id),
    CONSTRAINT ck_denuncias_motivo CHECK (motivo IN ('OFENSIVO', 'ILEGAL', 'SPAM', 'OTRO')),
    CONSTRAINT fk_denuncias_comentario FOREIGN KEY (comentario_id) REFERENCES evento_comentarios (id) ON DELETE CASCADE,
    CONSTRAINT fk_denuncias_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
);

-- Permisos del usuario de la aplicacion: moderar comentarios (UPDATE) y registrar o limpiar denuncias
GRANT INSERT, UPDATE, DELETE ON eventos_gamer.evento_comentarios TO 'ljcs_app'@'%';
GRANT INSERT, DELETE ON eventos_gamer.comentario_denuncias TO 'ljcs_app'@'%';
FLUSH PRIVILEGES;
