-- Datos iniciales de LJCS
USE eventos_gamer;
SET NAMES utf8mb4;

-- Usuarios de prueba. Las contrasenas se guardan con hash BCrypt.
-- ana y diego son cuentas de prueba con rol USER (clave documentada en el README).
-- admin no trae una clave usable: la API se la asigna al arrancar desde APP_PASSWORD_ADMIN.
INSERT INTO usuarios (username, email, nombre, password_hash, rol, juegos_interes) VALUES
('ana',   'ana@eventosgamer.cl',   'Ana Rojas',     '$2a$10$QKOQk.Yw5AQZq5ptX.ISuO5RcRNbg6heS51r9LUSJk3/y1/t4DG86', 'USER',  'Street Fighter 6, Tekken 8'),
('diego', 'diego@eventosgamer.cl', 'Diego Fuentes', '$2a$10$QKOQk.Yw5AQZq5ptX.ISuO5RcRNbg6heS51r9LUSJk3/y1/t4DG86', 'USER',  'League of Legends, Valorant'),
('admin', 'admin@eventosgamer.cl', 'Administración LJCS', '!definir-con-APP_PASSWORD_ADMIN', 'ADMIN', NULL);

INSERT INTO eventos (id, nombre, videojuego, categoria, modalidad, pais, ciudad, fecha_hora, ubicacion, enlace_acceso,
                     organizador, resumen, descripcion, requisitos, inscripcion, cupos, popularidad, destacado, publicado_en) VALUES
(1, 'Santiago Gaming Fest 2026', 'Varios', 'Convención', 'PRESENCIAL', 'Chile', 'Santiago', '2026-11-14 10:00:00',
 'Espacio Riesco, Av. El Salto 5000, Huechuraba', NULL, 'Asociación Gamer Chile',
 'La convención gamer más grande de la capital, con free play, cosplay y charlas.',
 'Tres pabellones con zona de free play, stands de estudios chilenos, concurso de cosplay y charlas sobre la industria. El domingo cierra con la final nacional de Rocket League.',
 'Entrada general para mayores de 12 años. Menores deben ir con un adulto. Se pide carnet o pase de movilidad escolar en el acceso.',
 'Entradas en la boletería del recinto y en la web del organizador. Preventa hasta el 10 de noviembre con 20% de descuento.',
 4000, 980, TRUE, '2026-10-01 09:00:00'),
(2, 'Copa Valparaíso de Fighting Games', 'Street Fighter 6', 'Torneo', 'PRESENCIAL', 'Chile', 'Valparaíso', '2026-11-21 11:30:00',
 'Parque Cultural de Valparaíso, Cerro Cárcel 471', NULL, 'Club FGC Puerto',
 'Torneo abierto de Street Fighter 6 con brackets de doble eliminación.',
 'Brackets de doble eliminación, setups con monitores de baja latencia y transmisión en vivo de las finales. Hay premios en efectivo para los tres primeros lugares.',
 'Traer control propio (se aceptan arcade sticks y hitbox). Mayores de 16 años. Puntualidad: el check-in cierra a las 11:00.',
 'Inscripción previa obligatoria en start.gg hasta el 18 de noviembre. Valor: $8.000 por jugador.',
 128, 640, TRUE, '2026-10-12 18:00:00'),
(3, 'LAN Party Conce Retro', 'Counter-Strike 1.6', 'LAN Party', 'PRESENCIAL', 'Chile', 'Concepción', '2026-11-28 18:00:00',
 'Gimnasio Universitario, Av. Esteban Iturra s/n, Concepción', NULL, 'Centro de Alumnos Informática UdeC',
 '48 horas de juego en red con clásicos de los 2000.',
 'Trae tu equipo y juega en red local durante todo el fin de semana. Hay zona de descanso, duchas y torneos cortos de Counter-Strike 1.6 y Age of Empires II.',
 'Llevar computador propio, cable de red y regleta. Mayores de 18 años o con autorización firmada.',
 'Cupos limitados. Inscripción por formulario del centro de alumnos; se confirma con el pago de $5.000.',
 150, 310, FALSE, '2026-10-20 12:00:00'),
(4, 'Lanzamiento Andes Legends', 'Andes Legends', 'Lanzamiento', 'PRESENCIAL', 'Chile', 'Santiago', '2026-12-05 19:00:00',
 'Centro Cultural GAM, Av. Libertador Bernardo O''Higgins 227', NULL, 'Estudio Pixel Andino',
 'Presentación oficial de un RPG desarrollado en Chile.',
 'El estudio muestra el gameplay en vivo, firma copias físicas y responde preguntas del público. Los asistentes prueban la demo antes que nadie.',
 'Evento gratuito y abierto a todo público.',
 'Registro gratuito en la página del estudio. Se entrega una pulsera en la entrada por orden de llegada.',
 400, 720, TRUE, '2026-11-02 10:00:00'),
(5, 'Torneo Universitario de Esports', 'League of Legends', 'Torneo', 'PRESENCIAL', 'Chile', 'Santiago', '2026-12-12 15:00:00',
 'Movistar Arena, Parque O''Higgins', NULL, 'Liga Esports Sur',
 'Universidades de todo Chile compiten en la final presencial de League of Legends.',
 'Fase final con transmisión en vivo y sectores asignados para las barras de cada universidad.',
 'Para competir: equipos de 5 alumnos regulares con certificado de matrícula 2026. El público solo necesita su entrada.',
 'Las inscripciones de equipos cerraron. Entradas para público en la boletería del recinto.',
 8000, 1200, TRUE, '2026-10-05 16:00:00'),
(6, 'Feria Retro Gamer La Serena', 'Super Mario World', 'Retro', 'PRESENCIAL', 'Chile', 'La Serena', '2026-12-19 11:00:00',
 'Coliseo Monumental, Av. Estadio s/n, La Serena', NULL, 'Coleccionistas del Norte Chico',
 'Compra, venta e intercambio de consolas y juegos clásicos.',
 'Más de 40 expositores con consolas de colección, reparación en vivo y un torneo de speedrun de Super Mario World.',
 'Entrada liberada. Para participar del torneo se debe llevar el cartucho original.',
 'No requiere inscripción para visitar. El torneo de speedrun tiene 32 cupos y se inscribe en el mesón del evento.',
 NULL, 280, FALSE, '2026-10-28 11:00:00'),
(7, 'Game Jam Temuco', 'Juego propio', 'Desarrollo', 'PRESENCIAL', 'Chile', 'Temuco', '2027-01-09 09:00:00',
 'Incubadora Universidad de La Frontera, Av. Francisco Salazar 01145', NULL, 'Comunidad Indie Dev Chile',
 '48 horas para crear un videojuego desde cero en equipo.',
 'Abierto a programadores, artistas y músicos. Mentores de la industria acompañan a los equipos y hay premiación final con publicación en itch.io.',
 'Llevar computador. Se puede postular en equipo (máximo 4 personas) o de forma individual.',
 'Postulación en el formulario de la comunidad hasta el 3 de enero. Gratuito.',
 120, 190, TRUE, '2026-11-04 15:00:00'),
(8, 'Copa Andina Online de Valorant', 'Valorant', 'Torneo', 'ONLINE', 'Perú', NULL, '2026-11-29 20:00:00',
 NULL, 'https://www.twitch.tv/copaandina', 'Liga Andina Gaming',
 'Torneo online 5v5 para equipos de Chile, Perú y Bolivia.',
 'Fase de grupos y playoffs al mejor de tres mapas. Todas las partidas se juegan en el servidor de Santiago y se transmiten con casters en español.',
 'Equipos de 5 jugadores más un suplente, todos con rango Platino o superior y cuenta verificada.',
 'Inscripción por equipo en la web de la liga hasta el 25 de noviembre. Sin costo.',
 64, 540, FALSE, '2026-10-25 20:00:00'),
(9, 'Speedrun Maratón Solidaria', 'Celeste', 'Benéfico', 'ONLINE', 'Argentina', NULL, '2026-12-27 12:00:00',
 NULL, 'https://www.twitch.tv/maratonsolidaria', 'Speedrunners del Sur',
 'Maratón de 36 horas de speedruns para reunir fondos para una fundación infantil.',
 'Runners de toda Latinoamérica muestran sus mejores marcas en vivo. Las donaciones van directo a la fundación y se publican en pantalla.',
 'Para runners: video de una run completa y conexión estable. Para el público no hay requisitos.',
 'Postulación de runs hasta el 1 de diciembre en el formulario del evento.',
 NULL, 450, FALSE, '2026-11-06 09:00:00'),
(10, 'Showcase Indie Latam', 'Varios', 'Lanzamiento', 'ONLINE', 'México', NULL, '2027-02-06 18:00:00',
 NULL, 'https://www.youtube.com/@showcaseindielatam', 'Colectivo Indie Latam',
 'Transmisión con tráilers y anuncios de estudios independientes de la región.',
 'Dos horas de tráilers, entrevistas cortas y anuncios de fechas de lanzamiento. Los juegos mostrados tienen demo gratuita esa semana.',
 'Sin requisitos para ver la transmisión.',
 'No requiere inscripción. Los estudios que quieran participar postulan antes del 15 de diciembre.',
 NULL, 260, FALSE, '2026-11-01 13:00:00');

INSERT INTO evento_fotos (evento_id, url, descripcion, orden) VALUES
(1, '/img/eventos/evento-1-a.svg', 'Pabellón principal del Santiago Gaming Fest', 1),
(1, '/img/eventos/evento-1-b.svg', 'Zona de free play con consolas', 2),
(2, '/img/eventos/evento-2-a.svg', 'Escenario de la final de la Copa Valparaíso', 1),
(2, '/img/eventos/evento-2-b.svg', 'Jugadores con arcade sticks', 2),
(3, '/img/eventos/evento-3-a.svg', 'Gimnasio con mesas de la LAN party', 1),
(3, '/img/eventos/evento-3-b.svg', 'Equipos conectados en red', 2),
(4, '/img/eventos/evento-4-a.svg', 'Afiche de Andes Legends', 1),
(4, '/img/eventos/evento-4-b.svg', 'Firma de copias físicas', 2),
(5, '/img/eventos/evento-5-a.svg', 'Movistar Arena durante la final', 1),
(5, '/img/eventos/evento-5-b.svg', 'Barras universitarias', 2),
(6, '/img/eventos/evento-6-a.svg', 'Stands de consolas de colección', 1),
(6, '/img/eventos/evento-6-b.svg', 'Torneo de speedrun en cartucho', 2),
(7, '/img/eventos/evento-7-a.svg', 'Equipos trabajando en la game jam', 1),
(7, '/img/eventos/evento-7-b.svg', 'Presentación de los juegos terminados', 2),
(8, '/img/eventos/evento-8-a.svg', 'Mapa de Valorant en la transmisión', 1),
(8, '/img/eventos/evento-8-b.svg', 'Casters de la Copa Andina', 2),
(9, '/img/eventos/evento-9-a.svg', 'Runner en vivo durante la maratón', 1),
(9, '/img/eventos/evento-9-b.svg', 'Contador de donaciones', 2),
(10, '/img/eventos/evento-10-a.svg', 'Portada del Showcase Indie Latam', 1),
(10, '/img/eventos/evento-10-b.svg', 'Mosaico de juegos independientes', 2);

-- Cuenta de empresa de prueba (rol EMPRESA, misma clave documentada que ana y diego). Administra sus marcas desde
-- "Mis marcas": en que secciones del sitio sale cada una y en que eventos va a estar presente.
INSERT INTO usuarios (username, email, nombre, password_hash, rol, avatar) VALUES
('neonbyte', 'marketing@neonbyte.cl', 'NeonByte Chile', '$2a$10$QKOQk.Yw5AQZq5ptX.ISuO5RcRNbg6heS51r9LUSJk3/y1/t4DG86', 'EMPRESA', 'pixel');

UPDATE usuarios SET avatar = 'corona' WHERE username = 'ana';
UPDATE usuarios SET avatar = 'nave' WHERE username = 'diego';

-- Marcas: las dos primeras son de NeonByte; las otras las administra el equipo de LJCS (sin empresa)
INSERT INTO banners (marca, mensaje, rubro, empresa_id, en_inicio, en_busqueda, en_eventos, creado_en) VALUES
('NeonByte', 'Periféricos para ganar cada partida', 'Periféricos',
 (SELECT id FROM usuarios WHERE username = 'neonbyte'), TRUE, TRUE, TRUE, '2026-12-01 10:00:00'),
('NeonByte Audio', 'Audífonos para escuchar cada paso del rival', 'Audio',
 (SELECT id FROM usuarios WHERE username = 'neonbyte'), FALSE, TRUE, TRUE, '2026-12-02 10:00:00'),
('Fibra Ultra', 'Internet de baja latencia para gamers', 'Conectividad', NULL, TRUE, FALSE, TRUE, '2026-10-01 09:00:00'),
('Silla Pro Arena', 'Comodidad para maratones de juego', 'Mobiliario', NULL, TRUE, TRUE, FALSE, '2026-10-01 09:00:00');

-- NeonByte estara con un stand en la feria retro, la game jam y el showcase indie
INSERT INTO marca_eventos (banner_id, evento_id)
SELECT b.id, e.id FROM banners b, eventos e WHERE b.marca = 'NeonByte' AND e.id IN (6, 7, 10);
INSERT INTO marca_eventos (banner_id, evento_id)
SELECT b.id, e.id FROM banners b, eventos e WHERE b.marca = 'NeonByte Audio' AND e.id IN (6, 9);

-- Servicios disponibles y principales expositores de cada evento (los expositores van uno por linea)
UPDATE eventos SET estacionamiento = TRUE, locomocion = TRUE, comida = TRUE, alojamiento = FALSE,
    expositores = CONCAT_WS(CHAR(10), 'Estudio Pudú Games', 'Colectivo Cosplay Mapocho', 'Liga Chilena de Rocket League') WHERE id = 1;
UPDATE eventos SET estacionamiento = FALSE, locomocion = TRUE, comida = TRUE, alojamiento = TRUE,
    expositores = CONCAT_WS(CHAR(10), 'Club FGC Puerto', 'Comentaristas de Arcadia Sur') WHERE id = 2;
UPDATE eventos SET estacionamiento = TRUE, locomocion = TRUE, comida = TRUE, alojamiento = FALSE,
    expositores = CONCAT_WS(CHAR(10), 'Centro de Alumnos Informática UdeC', 'Museo del PC Penquista') WHERE id = 3;
UPDATE eventos SET estacionamiento = TRUE, locomocion = TRUE, comida = TRUE, alojamiento = FALSE,
    expositores = CONCAT_WS(CHAR(10), 'Cordillera Interactive', 'Banda sonora en vivo: Orquesta Pixel') WHERE id = 4;
UPDATE eventos SET estacionamiento = TRUE, locomocion = TRUE, comida = TRUE, alojamiento = FALSE,
    expositores = CONCAT_WS(CHAR(10), 'Liga Universitaria de Esports', 'Casters de Grieta Sur') WHERE id = 5;
UPDATE eventos SET estacionamiento = TRUE, locomocion = TRUE, comida = TRUE, alojamiento = TRUE,
    expositores = CONCAT_WS(CHAR(10), 'Retro Andes Coleccionables', 'Club de Speedrun La Serena', 'Taller de reparación de consolas Cartucho Vivo') WHERE id = 6;
UPDATE eventos SET estacionamiento = TRUE, locomocion = TRUE, comida = TRUE, alojamiento = TRUE,
    expositores = CONCAT_WS(CHAR(10), 'Mentores de Araucanía Dev', 'Estudio Pudú Games') WHERE id = 7;
UPDATE eventos SET expositores = 'Casters de Andes Esports' WHERE id = 8;
UPDATE eventos SET expositores = CONCAT_WS(CHAR(10), 'Runners de Speedrun Latam', 'Fundación Juega Conmigo') WHERE id = 9;
UPDATE eventos SET expositores = CONCAT_WS(CHAR(10), 'Estudio Pudú Games', 'Colibrí Studio', 'Tlacuache Games') WHERE id = 10;

-- Eventos publicados por usuarios de la comunidad: ana organiza la Copa Valparaiso y diego la Copa Andina
UPDATE eventos SET autor_id = (SELECT id FROM usuarios WHERE username = 'ana') WHERE id = 2;
UPDATE eventos SET autor_id = (SELECT id FROM usuarios WHERE username = 'diego') WHERE id = 8;

INSERT INTO evento_comentarios (evento_id, usuario_id, texto, creado_en) VALUES
(1, (SELECT id FROM usuarios WHERE username = 'diego'), '¿Alguien sabe si el free play incluye simuladores de carrera? El año pasado había cola de una hora.', '2026-11-03 21:14:00'),
(1, (SELECT id FROM usuarios WHERE username = 'ana'), 'Sí, había cuatro cabinas en el pabellón B. Lleguen temprano el sábado.', '2026-11-04 08:40:00'),
(2, (SELECT id FROM usuarios WHERE username = 'diego'), 'Me inscribo con hitbox. ¿Habrá pools por región?', '2026-11-05 19:02:00'),
(8, (SELECT id FROM usuarios WHERE username = 'ana'), 'Vamos a armar equipo desde Santiago, nos falta un controlador.', '2026-11-06 22:30:00');

INSERT INTO evento_valoraciones (evento_id, usuario_id, puntaje, actualizado_en) VALUES
(1, (SELECT id FROM usuarios WHERE username = 'ana'), 5, '2026-11-04 08:41:00'),
(1, (SELECT id FROM usuarios WHERE username = 'diego'), 4, '2026-11-03 21:15:00'),
(2, (SELECT id FROM usuarios WHERE username = 'diego'), 5, '2026-11-05 19:03:00'),
(5, (SELECT id FROM usuarios WHERE username = 'diego'), 4, '2026-11-02 12:00:00'),
(8, (SELECT id FROM usuarios WHERE username = 'ana'), 4, '2026-11-06 22:31:00');

INSERT INTO evento_compartidos (evento_id, usuario_id, mensaje, creado_en) VALUES
(2, (SELECT id FROM usuarios WHERE username = 'ana'), 'Abrimos inscripciones para la Copa Valparaíso. ¡Los esperamos en el Parque Cultural!', '2026-11-02 10:00:00'),
(5, (SELECT id FROM usuarios WHERE username = 'diego'), 'La final universitaria en el Movistar Arena promete.', '2026-11-04 18:20:00');
