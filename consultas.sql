-- 1. Cajas que llevan más de 15 minutos en la mesa y si ya deben rehacerse
SELECT c.codigo AS caja,
       c.pedido_numero AS pedido,
       z.nombre AS pizza,
       FLOOR(EXTRACT(EPOCH FROM LOCALTIMESTAMP - c.hora_colocada) / 60) AS minutos,
       CASE WHEN LOCALTIMESTAMP - c.hora_colocada > INTERVAL '25 minutes'
            THEN 'Fría: rehacer' ELSE 'Aviso' END AS situacion
  FROM caja c
  JOIN pizza z ON z.codigo = c.pizza_codigo
 WHERE c.estado = 'EN_MESA'
   AND LOCALTIMESTAMP - c.hora_colocada > INTERVAL '15 minutes'
 ORDER BY c.hora_colocada;

-- 2. Tiempo promedio de espera en la mesa: cajas que siguen en ella y cajas ya despachadas
SELECT CASE c.estado WHEN 'EN_MESA' THEN 'En la mesa ahora' ELSE 'Ya despachadas' END AS grupo,
       COUNT(*) AS cajas,
       ROUND(AVG(EXTRACT(EPOCH FROM COALESCE(e.hora_salida, LOCALTIMESTAMP) - c.hora_colocada) / 60), 1) AS promedio_minutos
  FROM caja c
  LEFT JOIN entrega e ON e.pedido_numero = c.pedido_numero
 WHERE c.estado IN ('EN_MESA', 'DESPACHADA')
 GROUP BY c.estado
 ORDER BY grupo;

-- 3. Mesa de despacho de arriba hacia abajo
SELECT c.posicion,
       c.codigo AS caja,
       c.pedido_numero AS pedido,
       cl.nombre AS cliente,
       z.nombre || ' (' || LOWER(z.tamano) || ')' AS pizza,
       TO_CHAR(c.hora_colocada, 'HH24:MI') AS colocada
  FROM caja c
  JOIN pedido p ON p.numero = c.pedido_numero
  JOIN cliente cl ON cl.codigo = p.cliente_codigo
  JOIN pizza z ON z.codigo = c.pizza_codigo
 WHERE c.estado = 'EN_MESA'
 ORDER BY c.posicion DESC;

-- 4. Pedidos listos: cajas ajenas que tienen encima y si hay que reorganizar antes de entregarlos
SELECT p.numero AS pedido,
       COUNT(c.codigo) AS cajas,
       (SELECT COUNT(*)
          FROM caja otra
         WHERE otra.estado = 'EN_MESA'
           AND otra.pedido_numero <> p.numero
           AND otra.posicion > MIN(c.posicion)) AS cajas_ajenas_encima,
       CASE WHEN MIN(c.posicion) + COUNT(c.codigo) - 1 = (SELECT MAX(posicion) FROM caja)
            THEN 'Se puede entregar' ELSE 'Reorganizar' END AS accion
  FROM pedido p
  JOIN caja c ON c.pedido_numero = p.numero AND c.estado = 'EN_MESA'
 WHERE p.estado = 'LISTO'
 GROUP BY p.numero
 ORDER BY p.numero;

-- 5. Pizzas que faltan por terminar en cada pedido en preparación
SELECT p.numero AS pedido,
       z.nombre || ' (' || LOWER(z.tamano) || ')' AS pizza,
       l.cantidad AS pedidas,
       COUNT(c.codigo) AS en_mesa,
       l.cantidad - COUNT(c.codigo) AS faltan
  FROM pedido p
  JOIN linea_pedido l ON l.pedido_numero = p.numero
  JOIN pizza z ON z.codigo = l.pizza_codigo
  LEFT JOIN caja c ON c.pedido_numero = l.pedido_numero
                  AND c.pizza_codigo = l.pizza_codigo
                  AND c.estado = 'EN_MESA'
 WHERE p.estado = 'PREPARACION'
 GROUP BY p.numero, z.nombre, z.tamano, l.cantidad
HAVING l.cantidad > COUNT(c.codigo)
 ORDER BY p.numero, pizza;

-- 6. Entregas de más de 60 minutos y descuento que corresponde al cliente
SELECT v.pedido_numero AS pedido,
       cl.nombre AS cliente,
       r.nombre AS repartidor,
       FLOOR(EXTRACT(EPOCH FROM v.duracion) / 60) AS minutos,
       v.importe,
       v.descuento,
       v.importe_final
  FROM entrega_con_descuento v
  JOIN cliente cl ON cl.codigo = v.cliente_codigo
  JOIN repartidor r ON r.codigo = v.repartidor_codigo
 WHERE v.descuento > 0
 ORDER BY v.duracion DESC;

-- 7. Trabajo de cada repartidor: entregas hechas, tiempo medio y cajas que lleva ahora
SELECT r.nombre AS repartidor,
       r.transporte,
       COUNT(e.hora_entrega) AS entregas,
       ROUND(AVG(EXTRACT(EPOCH FROM e.hora_entrega - e.hora_salida) / 60), 1) AS promedio_minutos,
       COALESCE(SUM(t.cajas) FILTER (WHERE e.hora_salida IS NOT NULL AND e.hora_entrega IS NULL), 0) AS cajas_en_camino
  FROM repartidor r
  LEFT JOIN pedido p ON p.repartidor_codigo = r.codigo
  LEFT JOIN entrega e ON e.pedido_numero = p.numero
  LEFT JOIN (SELECT pedido_numero, SUM(cantidad) AS cajas
               FROM linea_pedido
              GROUP BY pedido_numero) t ON t.pedido_numero = p.numero
 GROUP BY r.codigo
 ORDER BY entregas DESC, r.nombre;

-- 8. Pizzas vendidas, ingresos y cajas que hubo que rehacer por enfriarse
SELECT z.nombre,
       z.tamano,
       COALESCE(v.unidades, 0) AS vendidas,
       COALESCE(v.ingresos, 0) AS ingresos,
       COALESCE(f.frias, 0) AS rehechas
  FROM pizza z
  LEFT JOIN (SELECT pizza_codigo, SUM(cantidad) AS unidades, SUM(cantidad * precio_unitario) AS ingresos
               FROM linea_pedido
              GROUP BY pizza_codigo) v ON v.pizza_codigo = z.codigo
  LEFT JOIN (SELECT pizza_codigo, COUNT(*) AS frias
               FROM caja
              WHERE estado = 'FRIA'
              GROUP BY pizza_codigo) f ON f.pizza_codigo = z.codigo
 ORDER BY vendidas DESC, ingresos DESC;
