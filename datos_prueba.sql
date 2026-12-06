BEGIN;

TRUNCATE entrega, caja, linea_pedido, pedido, repartidor, pizza, cliente RESTART IDENTITY;

INSERT INTO cliente (codigo, nombre, telefono, direccion) VALUES
    (1, 'Ana López',      '600111222', 'Calle Mayor 10'),
    (2, 'Luis Pérez',     '600333444', 'Avenida del Sol 25'),
    (3, 'Marta Ruiz',     '600555666', 'Plaza Nueva 3'),
    (4, 'Jorge Castillo', '600777888', 'Calle del Río 41'),
    (5, 'Elena Navarro',  '600999000', 'Paseo del Parque 7');

INSERT INTO pizza (codigo, nombre, tamano, precio) VALUES
    (1, 'Margarita',     'GRANDE',   9.50),
    (2, 'Margarita',     'MEDIANA',  7.50),
    (3, 'Cuatro Quesos', 'GRANDE',  11.00),
    (4, 'Barbacoa',      'GRANDE',  12.00),
    (5, 'Vegetal',       'MEDIANA',  8.50),
    (6, 'Margarita',     'PEQUENA',  5.50);

INSERT INTO repartidor (codigo, nombre, telefono, transporte) VALUES
    (1, 'Carlos Gil',   '611222333', 'MOTO'),
    (2, 'Sara Moreno',  '622333444', 'CARRO'),
    (3, 'Diego Fuentes', '633444555', 'MOTO');

INSERT INTO pedido (numero, cliente_codigo, fecha_hora, estado, repartidor_codigo) VALUES
    (46, 1, LOCALTIMESTAMP - INTERVAL '2 days 3 hours', 'ENTREGADO',   1),
    (47, 4, LOCALTIMESTAMP - INTERVAL '2 days 2 hours', 'ENTREGADO',   2),
    (48, 2, LOCALTIMESTAMP - INTERVAL '1 day 4 hours',  'ENTREGADO',   1),
    (49, 5, LOCALTIMESTAMP - INTERVAL '1 day 1 hour',   'ENTREGADO',   3),
    (50, 3, LOCALTIMESTAMP - INTERVAL '50 minutes',     'EN_CAMINO',   3),
    (51, 1, LOCALTIMESTAMP - INTERVAL '35 minutes',     'LISTO',       1),
    (52, 2, LOCALTIMESTAMP - INTERVAL '30 minutes',     'LISTO',       2),
    (53, 3, LOCALTIMESTAMP - INTERVAL '20 minutes',     'PREPARACION', NULL),
    (54, 5, LOCALTIMESTAMP - INTERVAL '5 minutes',      'PREPARACION', NULL);

INSERT INTO linea_pedido (pedido_numero, pizza_codigo, cantidad, precio_unitario) VALUES
    (46, 1, 2,  9.00),
    (47, 3, 1, 11.00),
    (47, 4, 2, 12.00),
    (48, 4, 1, 12.00),
    (49, 5, 2,  8.50),
    (49, 1, 1,  9.50),
    (50, 1, 2,  9.50),
    (50, 2, 2,  7.50),
    (51, 1, 1,  9.50),
    (51, 4, 1, 12.00),
    (52, 3, 1, 11.00),
    (53, 5, 1,  8.50),
    (53, 1, 1,  9.50),
    (54, 1, 4,  9.50),
    (54, 4, 3, 12.00);

INSERT INTO caja (codigo, pedido_numero, pizza_codigo, hora_colocada, estado, posicion) VALUES
    ( 1, 46, 1, LOCALTIMESTAMP - INTERVAL '2 days 2 hours 40 minutes', 'DESPACHADA', NULL),
    ( 2, 46, 1, LOCALTIMESTAMP - INTERVAL '2 days 2 hours 36 minutes', 'DESPACHADA', NULL),
    ( 3, 47, 3, LOCALTIMESTAMP - INTERVAL '2 days 1 hour 45 minutes',  'DESPACHADA', NULL),
    ( 4, 47, 4, LOCALTIMESTAMP - INTERVAL '2 days 1 hour 40 minutes',  'DESPACHADA', NULL),
    ( 5, 47, 4, LOCALTIMESTAMP - INTERVAL '2 days 1 hour 38 minutes',  'DESPACHADA', NULL),
    ( 6, 48, 4, LOCALTIMESTAMP - INTERVAL '1 day 3 hours 45 minutes',  'FRIA',       NULL),
    ( 7, 48, 4, LOCALTIMESTAMP - INTERVAL '1 day 3 hours 10 minutes',  'DESPACHADA', NULL),
    ( 8, 49, 5, LOCALTIMESTAMP - INTERVAL '1 day 45 minutes',          'DESPACHADA', NULL),
    ( 9, 49, 5, LOCALTIMESTAMP - INTERVAL '1 day 42 minutes',          'DESPACHADA', NULL),
    (10, 49, 1, LOCALTIMESTAMP - INTERVAL '1 day 40 minutes',          'DESPACHADA', NULL),
    (11, 50, 1, LOCALTIMESTAMP - INTERVAL '30 minutes',                'DESPACHADA', NULL),
    (12, 50, 1, LOCALTIMESTAMP - INTERVAL '28 minutes',                'DESPACHADA', NULL),
    (13, 50, 2, LOCALTIMESTAMP - INTERVAL '25 minutes',                'DESPACHADA', NULL),
    (14, 50, 2, LOCALTIMESTAMP - INTERVAL '24 minutes',                'DESPACHADA', NULL),
    (15, 51, 1, LOCALTIMESTAMP - INTERVAL '16 minutes',                'EN_MESA',    1),
    (16, 52, 3, LOCALTIMESTAMP - INTERVAL '13 minutes',                'EN_MESA',    2),
    (17, 51, 4, LOCALTIMESTAMP - INTERVAL '7 minutes',                 'EN_MESA',    3),
    (18, 53, 5, LOCALTIMESTAMP - INTERVAL '3 minutes',                 'EN_MESA',    4);

INSERT INTO entrega (pedido_numero, hora_salida, hora_entrega) VALUES
    (46, LOCALTIMESTAMP - INTERVAL '2 days 2 hours 30 minutes', LOCALTIMESTAMP - INTERVAL '2 days 2 hours 5 minutes'),
    (47, LOCALTIMESTAMP - INTERVAL '2 days 1 hour 30 minutes',  LOCALTIMESTAMP - INTERVAL '2 days 18 minutes'),
    (48, LOCALTIMESTAMP - INTERVAL '1 day 3 hours',             LOCALTIMESTAMP - INTERVAL '1 day 2 hours'),
    (49, LOCALTIMESTAMP - INTERVAL '1 day 30 minutes',          LOCALTIMESTAMP - INTERVAL '23 hours 25 minutes'),
    (50, LOCALTIMESTAMP - INTERVAL '20 minutes',                NULL);

SELECT setval(pg_get_serial_sequence('cliente', 'codigo'),    (SELECT MAX(codigo) FROM cliente));
SELECT setval(pg_get_serial_sequence('pizza', 'codigo'),      (SELECT MAX(codigo) FROM pizza));
SELECT setval(pg_get_serial_sequence('repartidor', 'codigo'), (SELECT MAX(codigo) FROM repartidor));
SELECT setval(pg_get_serial_sequence('pedido', 'numero'),     (SELECT MAX(numero) FROM pedido));

COMMIT;
