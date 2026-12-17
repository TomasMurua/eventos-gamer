-- Migracion de una base de la semana 8 al esquema de la semana 9: cuentas de empresa con sus marcas, perfil con
-- avatar y avisos, y servicios y expositores en los eventos. No borra datos y se puede ejecutar mas de una vez.
--
--   docker compose exec -T db sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD"' < db/migraciones/s9.sql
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

CALL agregar_columna('usuarios', 'avatar', 'VARCHAR(20) NOT NULL DEFAULT ''control''');
CALL agregar_columna('usuarios', 'notif_eventos', 'BOOLEAN NOT NULL DEFAULT TRUE');
CALL agregar_columna('usuarios', 'notif_comentarios', 'BOOLEAN NOT NULL DEFAULT TRUE');
CALL agregar_columna('eventos', 'estacionamiento', 'BOOLEAN NOT NULL DEFAULT FALSE');
CALL agregar_columna('eventos', 'locomocion', 'BOOLEAN NOT NULL DEFAULT FALSE');
CALL agregar_columna('eventos', 'comida', 'BOOLEAN NOT NULL DEFAULT FALSE');
CALL agregar_columna('eventos', 'alojamiento', 'BOOLEAN NOT NULL DEFAULT FALSE');
CALL agregar_columna('eventos', 'expositores', 'VARCHAR(500) NULL');
CALL agregar_columna('banners', 'empresa_id', 'BIGINT NULL');
CALL agregar_columna('banners', 'en_inicio', 'BOOLEAN NOT NULL DEFAULT TRUE');
CALL agregar_columna('banners', 'en_busqueda', 'BOOLEAN NOT NULL DEFAULT FALSE');
CALL agregar_columna('banners', 'en_eventos', 'BOOLEAN NOT NULL DEFAULT FALSE');
CALL agregar_columna('banners', 'creado_en', 'DATETIME NULL');
DROP PROCEDURE agregar_columna;

-- El rol EMPRESA se suma a USER y ADMIN: se reemplaza la restriccion del rol
SET @existe := (SELECT COUNT(*) FROM information_schema.table_constraints
                WHERE table_schema = 'eventos_gamer' AND table_name = 'usuarios' AND constraint_name = 'ck_usuarios_rol');
SET @sql := IF(@existe, 'ALTER TABLE usuarios DROP CHECK ck_usuarios_rol', 'SELECT 1');
PREPARE paso FROM @sql;
EXECUTE paso;
DEALLOCATE PREPARE paso;
ALTER TABLE usuarios ADD CONSTRAINT ck_usuarios_rol CHECK (rol IN ('USER', 'ADMIN', 'EMPRESA'));

SET @falta := (SELECT COUNT(*) = 0 FROM information_schema.table_constraints
               WHERE table_schema = 'eventos_gamer' AND constraint_name = 'fk_banners_empresa');
SET @sql := IF(@falta,
    'ALTER TABLE banners ADD CONSTRAINT fk_banners_empresa FOREIGN KEY (empresa_id) REFERENCES usuarios (id)',
    'SELECT 1');
PREPARE paso FROM @sql;
EXECUTE paso;
DEALLOCATE PREPARE paso;

SET @falta := (SELECT COUNT(*) = 0 FROM information_schema.statistics
               WHERE table_schema = 'eventos_gamer' AND table_name = 'banners' AND index_name = 'ix_banners_empresa');
SET @sql := IF(@falta, 'CREATE INDEX ix_banners_empresa ON banners (empresa_id)', 'SELECT 1');
PREPARE paso FROM @sql;
EXECUTE paso;
DEALLOCATE PREPARE paso;

CREATE TABLE IF NOT EXISTS marca_eventos (
    banner_id BIGINT NOT NULL,
    evento_id BIGINT NOT NULL,
    PRIMARY KEY (banner_id, evento_id),
    CONSTRAINT fk_marca_eventos_banner FOREIGN KEY (banner_id) REFERENCES banners (id) ON DELETE CASCADE,
    CONSTRAINT fk_marca_eventos_evento FOREIGN KEY (evento_id) REFERENCES eventos (id) ON DELETE CASCADE
);

-- Datos de demostracion, solo si faltan. La cuenta neonbyte usa la misma clave que la cuenta de prueba ana.
INSERT INTO usuarios (username, email, nombre, password_hash, rol, avatar)
SELECT 'neonbyte', 'marketing@neonbyte.cl', 'NeonByte Chile', password_hash, 'EMPRESA', 'pixel'
FROM usuarios WHERE username = 'ana'
  AND NOT EXISTS (SELECT 1 FROM (SELECT username FROM usuarios) u WHERE u.username = 'neonbyte');

UPDATE usuarios SET avatar = 'corona' WHERE username = 'ana' AND avatar = 'control';
UPDATE usuarios SET avatar = 'nave' WHERE username = 'diego' AND avatar = 'control';

UPDATE banners SET empresa_id = (SELECT id FROM usuarios WHERE username = 'neonbyte'),
                   en_inicio = TRUE, en_busqueda = TRUE, en_eventos = TRUE, creado_en = '2026-12-01 10:00:00'
WHERE marca = 'NeonByte' AND empresa_id IS NULL;
UPDATE banners SET en_eventos = TRUE, creado_en = '2026-10-01 09:00:00' WHERE marca = 'Fibra Ultra' AND creado_en IS NULL;
UPDATE banners SET en_busqueda = TRUE, creado_en = '2026-10-01 09:00:00' WHERE marca = 'Silla Pro Arena' AND creado_en IS NULL;

INSERT INTO banners (marca, mensaje, rubro, empresa_id, en_inicio, en_busqueda, en_eventos, creado_en)
SELECT 'NeonByte Audio', 'Audífonos para escuchar cada paso del rival', 'Audio', id, FALSE, TRUE, TRUE,
       '2026-12-02 10:00:00'
FROM usuarios WHERE username = 'neonbyte'
  AND NOT EXISTS (SELECT 1 FROM (SELECT marca FROM banners) b WHERE b.marca = 'NeonByte Audio');

INSERT IGNORE INTO marca_eventos (banner_id, evento_id)
SELECT b.id, e.id FROM banners b, eventos e WHERE b.marca = 'NeonByte' AND e.id IN (6, 7, 10);
INSERT IGNORE INTO marca_eventos (banner_id, evento_id)
SELECT b.id, e.id FROM banners b, eventos e WHERE b.marca = 'NeonByte Audio' AND e.id IN (6, 9);

-- Servicios y expositores de los eventos iniciales (solo los que todavia no tienen expositores)
UPDATE eventos SET estacionamiento = TRUE, locomocion = TRUE, comida = TRUE, alojamiento = FALSE,
    expositores = CONCAT_WS(CHAR(10), 'Estudio Pudú Games', 'Colectivo Cosplay Mapocho', 'Liga Chilena de Rocket League')
WHERE id = 1 AND expositores IS NULL;
UPDATE eventos SET estacionamiento = FALSE, locomocion = TRUE, comida = TRUE, alojamiento = TRUE,
    expositores = CONCAT_WS(CHAR(10), 'Club FGC Puerto', 'Comentaristas de Arcadia Sur')
WHERE id = 2 AND expositores IS NULL;
UPDATE eventos SET estacionamiento = TRUE, locomocion = TRUE, comida = TRUE, alojamiento = FALSE,
    expositores = CONCAT_WS(CHAR(10), 'Centro de Alumnos Informática UdeC', 'Museo del PC Penquista')
WHERE id = 3 AND expositores IS NULL;
UPDATE eventos SET estacionamiento = TRUE, locomocion = TRUE, comida = TRUE, alojamiento = FALSE,
    expositores = CONCAT_WS(CHAR(10), 'Cordillera Interactive', 'Banda sonora en vivo: Orquesta Pixel')
WHERE id = 4 AND expositores IS NULL;
UPDATE eventos SET estacionamiento = TRUE, locomocion = TRUE, comida = TRUE, alojamiento = FALSE,
    expositores = CONCAT_WS(CHAR(10), 'Liga Universitaria de Esports', 'Casters de Grieta Sur')
WHERE id = 5 AND expositores IS NULL;
UPDATE eventos SET estacionamiento = TRUE, locomocion = TRUE, comida = TRUE, alojamiento = TRUE,
    expositores = CONCAT_WS(CHAR(10), 'Retro Andes Coleccionables', 'Club de Speedrun La Serena',
                            'Taller de reparación de consolas Cartucho Vivo')
WHERE id = 6 AND expositores IS NULL;
UPDATE eventos SET estacionamiento = TRUE, locomocion = TRUE, comida = TRUE, alojamiento = TRUE,
    expositores = CONCAT_WS(CHAR(10), 'Mentores de Araucanía Dev', 'Estudio Pudú Games')
WHERE id = 7 AND expositores IS NULL;
UPDATE eventos SET expositores = 'Casters de Andes Esports' WHERE id = 8 AND expositores IS NULL;
UPDATE eventos SET expositores = CONCAT_WS(CHAR(10), 'Runners de Speedrun Latam', 'Fundación Juega Conmigo')
WHERE id = 9 AND expositores IS NULL;
UPDATE eventos SET expositores = CONCAT_WS(CHAR(10), 'Estudio Pudú Games', 'Colibrí Studio', 'Tlacuache Games')
WHERE id = 10 AND expositores IS NULL;

-- Permisos del usuario de la aplicacion: las empresas crean, editan y borran sus marcas y eligen sus eventos
GRANT INSERT, UPDATE, DELETE ON eventos_gamer.banners TO 'ljcs_app'@'%';
GRANT INSERT, DELETE ON eventos_gamer.marca_eventos TO 'ljcs_app'@'%';
FLUSH PRIVILEGES;
