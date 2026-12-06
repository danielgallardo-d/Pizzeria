CREATE TABLE cliente (
    codigo    SERIAL       PRIMARY KEY,
    nombre    VARCHAR(100) NOT NULL,
    telefono  VARCHAR(15)  NOT NULL,
    direccion VARCHAR(200) NOT NULL,
    CONSTRAINT cliente_nombre_valido    CHECK (char_length(btrim(nombre)) >= 2 AND nombre !~ '[0-9!"#$%&()*+,/:;<=>?@^_`{|}~]'),
    CONSTRAINT cliente_telefono_valido  CHECK (telefono ~ '^[0-9]{6,15}$'),
    CONSTRAINT cliente_direccion_valida CHECK (char_length(btrim(direccion)) >= 5)
);

CREATE TABLE pizza (
    codigo SERIAL         PRIMARY KEY,
    nombre VARCHAR(100)   NOT NULL,
    tamano VARCHAR(20)    NOT NULL,
    precio NUMERIC(10, 2) NOT NULL,
    CONSTRAINT pizza_sin_repetir   UNIQUE (nombre, tamano),
    CONSTRAINT pizza_nombre_valido CHECK (btrim(nombre) <> ''),
    CONSTRAINT pizza_tamano_valido CHECK (tamano IN ('GRANDE', 'MEDIANA', 'PEQUENA')),
    CONSTRAINT pizza_precio_valido CHECK (precio > 0)
);

CREATE TABLE repartidor (
    codigo     SERIAL       PRIMARY KEY,
    nombre     VARCHAR(100) NOT NULL,
    telefono   VARCHAR(15)  NOT NULL,
    transporte VARCHAR(20)  NOT NULL,
    CONSTRAINT repartidor_nombre_valido     CHECK (char_length(btrim(nombre)) >= 2 AND nombre !~ '[0-9!"#$%&()*+,/:;<=>?@^_`{|}~]'),
    CONSTRAINT repartidor_telefono_valido   CHECK (telefono ~ '^[0-9]{6,15}$'),
    CONSTRAINT repartidor_transporte_valido CHECK (transporte IN ('MOTO', 'CARRO'))
);

CREATE TABLE pedido (
    numero            SERIAL         PRIMARY KEY,
    cliente_codigo    INTEGER        NOT NULL REFERENCES cliente (codigo),
    fecha_hora        TIMESTAMP      NOT NULL,
    estado            VARCHAR(20)    NOT NULL DEFAULT 'PREPARACION',
    repartidor_codigo INTEGER        REFERENCES repartidor (codigo),
    importe           NUMERIC(10, 2) NOT NULL DEFAULT 0,
    CONSTRAINT pedido_estado_valido        CHECK (estado IN ('PREPARACION', 'LISTO', 'EN_CAMINO', 'ENTREGADO')),
    CONSTRAINT pedido_importe_valido       CHECK (importe >= 0),
    CONSTRAINT pedido_sale_con_repartidor  CHECK (estado IN ('PREPARACION', 'LISTO') OR repartidor_codigo IS NOT NULL)
);

CREATE TABLE linea_pedido (
    pedido_numero   INTEGER        NOT NULL REFERENCES pedido (numero) ON DELETE CASCADE,
    pizza_codigo    INTEGER        NOT NULL REFERENCES pizza (codigo),
    cantidad        INTEGER        NOT NULL,
    precio_unitario NUMERIC(10, 2) NOT NULL,
    PRIMARY KEY (pedido_numero, pizza_codigo),
    CONSTRAINT linea_cantidad_valida CHECK (cantidad BETWEEN 1 AND 10),
    CONSTRAINT linea_precio_valido   CHECK (precio_unitario > 0)
);

CREATE TABLE caja (
    codigo        INTEGER     PRIMARY KEY,
    pedido_numero INTEGER     NOT NULL,
    pizza_codigo  INTEGER     NOT NULL,
    hora_colocada TIMESTAMP   NOT NULL,
    estado        VARCHAR(20) NOT NULL DEFAULT 'EN_MESA',
    posicion      SMALLINT,
    CONSTRAINT caja_de_una_linea     FOREIGN KEY (pedido_numero, pizza_codigo)
                                     REFERENCES linea_pedido (pedido_numero, pizza_codigo),
    CONSTRAINT caja_codigo_valido    CHECK (codigo > 0),
    CONSTRAINT caja_estado_valido    CHECK (estado IN ('EN_MESA', 'DESPACHADA', 'FRIA')),
    CONSTRAINT mesa_de_diez_cajas    CHECK (posicion BETWEEN 1 AND 10),
    CONSTRAINT caja_en_mesa_con_sitio CHECK ((estado = 'EN_MESA') = (posicion IS NOT NULL)),
    CONSTRAINT una_caja_por_sitio    UNIQUE (posicion) DEFERRABLE INITIALLY DEFERRED
);

CREATE TABLE entrega (
    pedido_numero INTEGER   PRIMARY KEY REFERENCES pedido (numero),
    hora_salida   TIMESTAMP NOT NULL,
    hora_entrega  TIMESTAMP,
    CONSTRAINT entrega_despues_de_salir CHECK (hora_entrega >= hora_salida)
);

CREATE INDEX pedido_por_cliente    ON pedido (cliente_codigo);
CREATE INDEX pedido_por_repartidor ON pedido (repartidor_codigo, estado);
CREATE INDEX caja_por_linea        ON caja (pedido_numero, pizza_codigo);

CREATE FUNCTION revisar_lineas() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE
    afectado INTEGER := CASE WHEN TG_OP = 'DELETE' THEN OLD.pedido_numero ELSE NEW.pedido_numero END;
    pizzas   INTEGER;
    total    NUMERIC(10, 2);
BEGIN
    SELECT COALESCE(SUM(cantidad), 0), COALESCE(SUM(cantidad * precio_unitario), 0)
      INTO pizzas, total
      FROM linea_pedido
     WHERE pedido_numero = afectado;

    IF pizzas > 10 THEN
        RAISE EXCEPTION 'El pedido % tendría % pizzas y en la mesa solo caben 10.', afectado, pizzas;
    END IF;

    UPDATE pedido SET importe = total WHERE numero = afectado;
    RETURN NULL;
END $$;

CREATE TRIGGER linea_actualiza_pedido
AFTER INSERT OR UPDATE OR DELETE ON linea_pedido
FOR EACH ROW EXECUTE FUNCTION revisar_lineas();

CREATE FUNCTION revisar_caja_nueva() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE
    pedidas INTEGER;
    hechas  INTEGER;
BEGIN
    SELECT cantidad INTO pedidas
      FROM linea_pedido
     WHERE pedido_numero = NEW.pedido_numero AND pizza_codigo = NEW.pizza_codigo;

    SELECT COUNT(*) INTO hechas
      FROM caja
     WHERE pedido_numero = NEW.pedido_numero
       AND pizza_codigo = NEW.pizza_codigo
       AND estado <> 'FRIA';

    IF hechas >= pedidas THEN
        RAISE EXCEPTION 'El pedido % ya tiene terminadas todas las pizzas de ese tipo.', NEW.pedido_numero;
    END IF;
    RETURN NEW;
END $$;

CREATE TRIGGER caja_dentro_de_lo_pedido
BEFORE INSERT ON caja
FOR EACH ROW EXECUTE FUNCTION revisar_caja_nueva();

CREATE FUNCTION revisar_salida() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE
    quien       repartidor%ROWTYPE;
    pedidas     INTEGER;
    despachadas INTEGER;
    encima      INTEGER;
    maximo      INTEGER;
BEGIN
    SELECT r.* INTO quien
      FROM repartidor r JOIN pedido p ON p.repartidor_codigo = r.codigo
     WHERE p.numero = NEW.pedido_numero
       FOR UPDATE OF r;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'El pedido % no tiene repartidor.', NEW.pedido_numero;
    END IF;

    SELECT SUM(cantidad) INTO pedidas FROM linea_pedido WHERE pedido_numero = NEW.pedido_numero;
    SELECT COUNT(*) INTO despachadas
      FROM caja
     WHERE pedido_numero = NEW.pedido_numero AND estado = 'DESPACHADA';
    IF despachadas IS DISTINCT FROM pedidas THEN
        RAISE EXCEPTION 'El pedido % solo puede salir con todas sus cajas.', NEW.pedido_numero;
    END IF;

    SELECT COALESCE(SUM(l.cantidad), 0) INTO encima
      FROM entrega e
      JOIN pedido p ON p.numero = e.pedido_numero
      JOIN linea_pedido l ON l.pedido_numero = p.numero
     WHERE p.repartidor_codigo = quien.codigo AND e.hora_entrega IS NULL;

    maximo := CASE quien.transporte WHEN 'MOTO' THEN 6 ELSE 10 END;
    IF encima + pedidas > maximo THEN
        RAISE EXCEPTION '% puede llevar como máximo % cajas y llevaría %.', quien.nombre, maximo, encima + pedidas;
    END IF;
    RETURN NEW;
END $$;

CREATE TRIGGER salida_con_carga_permitida
BEFORE INSERT ON entrega
FOR EACH ROW EXECUTE FUNCTION revisar_salida();

CREATE VIEW entrega_con_descuento AS
SELECT e.pedido_numero,
       p.cliente_codigo,
       p.repartidor_codigo,
       e.hora_salida,
       e.hora_entrega,
       e.hora_entrega - e.hora_salida AS duracion,
       p.importe,
       d.descuento,
       p.importe - d.descuento AS importe_final
  FROM entrega e
  JOIN pedido p ON p.numero = e.pedido_numero
 CROSS JOIN LATERAL (
       SELECT CASE WHEN e.hora_entrega - e.hora_salida > INTERVAL '60 minutes'
                   THEN ROUND(p.importe * 0.10, 2)
                   ELSE 0.00
              END AS descuento) d;
