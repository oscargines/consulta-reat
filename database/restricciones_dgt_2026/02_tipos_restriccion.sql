DELETE FROM restricciones;
DELETE FROM tipos_restriccion;
DELETE FROM sqlite_sequence WHERE name IN ('restricciones', 'tipos_restriccion');

INSERT INTO tipos_restriccion (id, codigo, descripcion) VALUES 
(1, 'ANEXO_I_EVENTOS', 'Restricciones a pruebas deportivas, marchas ciclistas y otros eventos en carretera'),
(2, 'ANEXO_II_MERCANCIAS', 'Restricciones a vehículos > 7.500 kg M.M.A., autorización complementaria y especiales'),
(3, 'ANEXO_V_ADR_COMUN', 'Restricciones comunes y específicas a Mercancías Peligrosas (ADR)'),
(4, 'ANEXO_V_AUTORIZACION', 'Restricciones específicas en accesos a ciudades para vehículos con autorización complementaria'),
(5, 'ANEXO_V_ADELANTAMIENTO', 'Prohibición de adelantamiento a determinados vehículos'),
(6, 'ANEXO_V_CARRIL_CONTRARIO', 'Tramos susceptibles de instalación de carril en sentido contrario al habitual'),
(7, 'ANEXO_VI_OBRAS', 'Interrupción de obras en carretera por operaciones especiales de tráfico'),
(8, 'ANEXO_VII_SINIESTRALIDAD', 'Restricciones temporales para mejora de seguridad vial en tramos con elevada siniestralidad'),
(9, 'ANEXO_VIII_CONCENTRACION', 'Medidas excepcionales por elevada concentración de vehículos y eventos');