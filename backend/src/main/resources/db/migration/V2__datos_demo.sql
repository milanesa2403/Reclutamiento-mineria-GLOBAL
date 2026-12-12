INSERT INTO usuario (correo, rol, cuenta_activa) VALUES
    ('empresa@minerainfra.com', 'EMPRESA', TRUE),
    ('postulante@minerainfra.com', 'POSTULANTE', TRUE);

INSERT INTO empresa (pais, ruc, razon_social, correo_corporativo, telefono, direccion, id_sector_minero)
SELECT 'PE', '20512345678', 'Minera Andina S.A.C.', 'empresa@minerainfra.com', '014445555',
       'Av. Javier Prado Este 1234, San Isidro, Lima', id_sector_minero
FROM sector_minero WHERE nombre = 'Minería a tajo abierto';

INSERT INTO persona (id_usuario, pais, tipo_documento, dni, nombres, apellidos, telefono)
SELECT id_usuario, 'PE', 'DNI', '41234567', 'Luis Alberto', 'Paz Rojas', '987111222'
FROM usuario WHERE correo = 'empresa@minerainfra.com';

INSERT INTO representante_empresa (id_persona, id_empresa, cargo)
SELECT p.id_persona, e.id_empresa, 'Jefe de Selección'
FROM persona p
JOIN usuario u ON u.id_usuario = p.id_usuario AND u.correo = 'empresa@minerainfra.com'
CROSS JOIN empresa e WHERE e.ruc = '20512345678';

INSERT INTO persona (id_usuario, pais, tipo_documento, dni, nombres, apellidos, telefono, direccion)
SELECT id_usuario, 'PE', 'DNI', '45879632', 'Ana María', 'Quispe Rojas', '987654321', 'Av. Ejército 812, Cayma, Arequipa'
FROM usuario WHERE correo = 'postulante@minerainfra.com';

INSERT INTO postulante (id_persona, resumen_profesional)
SELECT p.id_persona, 'Técnica electricista con 6 años en mantenimiento de plantas concentradoras. Licencia A-IIb.'
FROM persona p JOIN usuario u ON u.id_usuario = p.id_usuario AND u.correo = 'postulante@minerainfra.com';

INSERT INTO convocatoria (id_empresa, id_usuario_creador, id_usuario_publicador, tipo, puesto, campamento, turno,
                          descripcion, requisitos_obligatorios, experiencia_minima_anios, fecha_inicio_labores,
                          fecha_fin_labores, estado, fecha_publicacion, fecha_cierre, id_ubigeo, direccion, vacantes)
SELECT e.id_empresa, u.id_usuario, u.id_usuario, c.tipo, c.puesto, c.campamento, c.turno, c.descripcion, c.requisitos,
       c.experiencia, c.inicio, c.fin, 'PUBLICADA', CURRENT_TIMESTAMP, c.cierre, c.ubigeo, c.direccion, c.vacantes
FROM empresa e
JOIN usuario u ON u.correo = 'empresa@minerainfra.com'
CROSS JOIN (VALUES
    ('PLANILLA_COMPLETA', 'Operador de camión minero 793F', 'Unidad Antamina', '14x7',
     'Operación de camiones de acarreo en tajo abierto, inspección diaria del equipo y reporte de incidencias.',
     'Licencia A-IIIc. Curso de manejo defensivo vigente.', 2::SMALLINT, NULL::DATE, NULL::DATE,
     CURRENT_DATE + 30, '021014', NULL, 3::SMALLINT),
    ('PARADA_PLANTA', 'Soldador 6G para parada de molino SAG', 'Planta concentradora Cerro Verde', '12x12',
     'Soldadura de revestimientos y estructuras durante la parada programada del molino SAG.',
     'Homologación 6G vigente. Trabajos en altura. SCTR.', 3::SMALLINT, CURRENT_DATE + 15, CURRENT_DATE + 25,
     CURRENT_DATE + 10, '040124', 'Planta concentradora Cerro Verde, Uchumayo, Arequipa', 8::SMALLINT),
    ('PLANILLA_COMPLETA', 'Electricista de mantenimiento', 'Planta concentradora', '10x10',
     'Mantenimiento preventivo y correctivo de motores, tableros y sistemas eléctricos de planta.',
     'Técnico electricista titulado. Experiencia en media tensión.', 3::SMALLINT, NULL::DATE, NULL::DATE,
     CURRENT_DATE + 45, '021014', NULL, 2::SMALLINT)
) AS c (tipo, puesto, campamento, turno, descripcion, requisitos, experiencia, inicio, fin, cierre, ubigeo, direccion, vacantes)
WHERE e.ruc = '20512345678';
