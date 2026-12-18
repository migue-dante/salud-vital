-- =====================================================================
-- Salud Vital · Script DDL: crea las 23 tablas de la base salud_vital
-- Motor: PostgreSQL 15 o superior (probado en PostgreSQL 16).
-- Fuente: bd/ESQUEMA.md (las 23 fichas) y el MER corregido de la Entrega 1.
--
-- Cómo se corre: en pgAdmin, conectado a la base salud_vital, abrir este
-- archivo en el Query Tool y ejecutarlo completo (F5). Se puede correr
-- muchas veces: el bloque 1 borra todo antes de crear.
-- Después se corren 04_vistas.sql y 02_datos_prueba.sql.
--
-- Estructura del archivo:
--   1. Bloque de limpieza: borra vistas y tablas en orden inverso.
--   2. Las 23 tablas, en orden de dependencias (una tabla se crea
--      después de las tablas a las que apunta con sus llaves foráneas).
--   3. Índices.
--
-- Convenciones de nombres (para leer los errores sin adivinar):
--   pk_<tabla>            llave primaria
--   fk_<tabla>_<destino>  llave foránea
--   uq_<tabla>_<qué>      valor único (UNIQUE)
--   ck_<tabla>_<columna>  regla CHECK
--   i_<tabla>_<columnas>  índice
-- Java (util/MensajesBD) busca estos nombres en los errores de
-- PostgreSQL para mostrar un mensaje claro en vez del error técnico.
--
-- Tipos usados y por qué:
--   INTEGER GENERATED ALWAYS AS IDENTITY: la base pone el id (1, 2, 3...).
--     "ALWAYS" no deja que un INSERT escriba el id a mano, así el contador
--     nunca se desincroniza. Java lo recibe con getGeneratedKeys.
--   VARCHAR(n): texto con tope de n caracteres (el tope es una regla).
--   NUMERIC(12,2): dinero exacto en pesos con 2 decimales. Nunca REAL o
--     DOUBLE, que redondean en binario (0.1 + 0.2 no da 0.3 exacto).
--   NUMERIC(5,2): porcentajes de 0.00 a 100.00.
--   DATE, TIME, TIMESTAMP: fecha, hora y fecha con hora, sin zona horaria
--     (el centro médico está en una sola ciudad).
--   BOOLEAN: activo sí o no. Los catálogos, médicos y usuarios no se
--     borran: se desactivan, para no romper el historial que los usa.
--
-- Sin disparadores (triggers): las reglas que caben en la base van como
-- PRIMARY KEY, FOREIGN KEY, UNIQUE, CHECK y NOT NULL; las demás las
-- valida Java dentro de transacciones (lista al final de ESQUEMA.md).
-- =====================================================================


-- =====================================================================
-- 1. LIMPIEZA
-- Primero las vistas (dependen de las tablas) y luego las tablas en el
-- orden inverso al de creación: no se puede borrar una tabla mientras
-- otra la referencie con una llave foránea. IF EXISTS evita el error la
-- primera vez, cuando todavía no hay nada.
-- =====================================================================

DROP VIEW IF EXISTS v_deudas;
DROP VIEW IF EXISTS v_factura_total;
DROP VIEW IF EXISTS v_atencion_detalle;
DROP VIEW IF EXISTS v_citas_detalle;
DROP VIEW IF EXISTS v_medicos_especialidad;

DROP TABLE IF EXISTS factura;
DROP TABLE IF EXISTS cargo;
DROP TABLE IF EXISTS atencion;
DROP TABLE IF EXISTS turno;
DROP TABLE IF EXISTS cita;
DROP TABLE IF EXISTS horario_medico;
DROP TABLE IF EXISTS medico_especialidad;
DROP TABLE IF EXISTS usuario;
DROP TABLE IF EXISTS medico;
DROP TABLE IF EXISTS empleado;
DROP TABLE IF EXISTS paciente_convenio;
DROP TABLE IF EXISTS paciente_afiliado;
DROP TABLE IF EXISTS paciente;
DROP TABLE IF EXISTS servicio_adicional;
DROP TABLE IF EXISTS especialidad;
DROP TABLE IF EXISTS convenio_descuento;
DROP TABLE IF EXISTS tipo_consulta;
DROP TABLE IF EXISTS convenio;
DROP TABLE IF EXISTS empresa;
DROP TABLE IF EXISTS telefono_aseguradora;
DROP TABLE IF EXISTS aseguradora;
DROP TABLE IF EXISTS telefono_persona;
DROP TABLE IF EXISTS persona;


-- =====================================================================
-- 2. TABLAS
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. persona
-- MER: entidad PERSONA, supertipo de PACIENTE y EMPLEADO.
-- Atributos compuestos: nombre (4 partes) y dirección (calle, barrio,
-- ciudad) se guardan como una columna por componente (1FN: valores
-- atómicos). La edad es derivada: se calcula con fecha_nacimiento.
-- fecha_nacimiento y sexo aceptan nulos porque el formulario de médicos
-- no los pide (decisión abierta 1); Java los exige a los pacientes.
-- ---------------------------------------------------------------------
CREATE TABLE persona (
    id_persona        INTEGER GENERATED ALWAYS AS IDENTITY,
    tipo_documento    VARCHAR(2)   NOT NULL,
    num_documento     VARCHAR(20)  NOT NULL,
    primer_nombre     VARCHAR(40)  NOT NULL,
    segundo_nombre    VARCHAR(40),
    primer_apellido   VARCHAR(40)  NOT NULL,
    segundo_apellido  VARCHAR(40),
    fecha_nacimiento  DATE,
    sexo              CHAR(1),
    email             VARCHAR(100),
    calle             VARCHAR(100),
    barrio            VARCHAR(60),
    ciudad            VARCHAR(60),
    CONSTRAINT pk_persona PRIMARY KEY (id_persona),
    -- El número de documento no se repite (llave candidata). Se usa una
    -- llave sustituta (id_persona) como primaria porque el documento puede
    -- corregirse y una llave primaria no debería cambiar.
    CONSTRAINT uq_persona_documento UNIQUE (num_documento),
    CONSTRAINT ck_persona_tipo_documento CHECK (tipo_documento IN ('CC', 'TI', 'CE', 'PA', 'RC')),
    CONSTRAINT ck_persona_sexo CHECK (sexo IN ('F', 'M'))
);

-- ---------------------------------------------------------------------
-- 2. telefono_persona
-- MER: atributo multivaluado "teléfono" de PERSONA.
-- Regla: un multivaluado va en una tabla aparte con la llave del dueño
-- más el valor; la llave primaria es la pareja (así una persona no
-- repite el mismo número). Guardarlos en una sola columna separados por
-- coma rompería la 1FN.
-- ---------------------------------------------------------------------
CREATE TABLE telefono_persona (
    id_persona  INTEGER      NOT NULL,
    telefono    VARCHAR(20)  NOT NULL,
    CONSTRAINT pk_telefono_persona PRIMARY KEY (id_persona, telefono),
    CONSTRAINT fk_telefono_persona_persona FOREIGN KEY (id_persona) REFERENCES persona (id_persona)
);

-- ---------------------------------------------------------------------
-- 3. aseguradora
-- MER: entidad ASEGURADORA (catálogo, HU-15).
-- ---------------------------------------------------------------------
CREATE TABLE aseguradora (
    id_aseguradora  INTEGER GENERATED ALWAYS AS IDENTITY,
    nombre          VARCHAR(60)  NOT NULL,
    nit             VARCHAR(20)  NOT NULL,
    activo          BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_aseguradora PRIMARY KEY (id_aseguradora),
    CONSTRAINT uq_aseguradora_nombre UNIQUE (nombre),
    CONSTRAINT uq_aseguradora_nit UNIQUE (nit)
);

-- ---------------------------------------------------------------------
-- 4. telefono_aseguradora
-- MER: atributo multivaluado "teléfono" de ASEGURADORA (misma regla que
-- telefono_persona).
-- ---------------------------------------------------------------------
CREATE TABLE telefono_aseguradora (
    id_aseguradora  INTEGER      NOT NULL,
    telefono        VARCHAR(20)  NOT NULL,
    CONSTRAINT pk_telefono_aseguradora PRIMARY KEY (id_aseguradora, telefono),
    CONSTRAINT fk_telefono_aseguradora_aseguradora FOREIGN KEY (id_aseguradora)
        REFERENCES aseguradora (id_aseguradora)
);

-- ---------------------------------------------------------------------
-- 5. empresa
-- MER: entidad EMPRESA (catálogo). En la pantalla de catálogos el
-- "nombre" es la razón social y el "detalle" es el NIT.
-- ---------------------------------------------------------------------
CREATE TABLE empresa (
    id_empresa    INTEGER GENERATED ALWAYS AS IDENTITY,
    razon_social  VARCHAR(100)  NOT NULL,
    nit           VARCHAR(20)   NOT NULL,
    contacto      VARCHAR(100),
    activo        BOOLEAN       NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_empresa PRIMARY KEY (id_empresa),
    CONSTRAINT uq_empresa_razon_social UNIQUE (razon_social),
    CONSTRAINT uq_empresa_nit UNIQUE (nit)
);

-- ---------------------------------------------------------------------
-- 6. convenio
-- MER: entidad CONVENIO y relación TIENE_CONVENIO (EMPRESA 1 : N CONVENIO).
-- Regla 1:N: la llave foránea va en el lado N (cada convenio es de una
-- empresa; una empresa puede tener varios convenios en el tiempo).
-- "Vigente" no se guarda: se calcula (activo y hoy entre las dos fechas).
-- Si se guardara, habría que actualizarlo todos los días.
-- ---------------------------------------------------------------------
CREATE TABLE convenio (
    id_convenio   INTEGER GENERATED ALWAYS AS IDENTITY,
    id_empresa    INTEGER       NOT NULL,
    nombre        VARCHAR(60)   NOT NULL,
    beneficios    VARCHAR(300),
    fecha_inicio  DATE          NOT NULL,
    fecha_fin     DATE          NOT NULL,
    activo        BOOLEAN       NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_convenio PRIMARY KEY (id_convenio),
    CONSTRAINT fk_convenio_empresa FOREIGN KEY (id_empresa) REFERENCES empresa (id_empresa),
    CONSTRAINT ck_convenio_fechas CHECK (fecha_fin >= fecha_inicio)
);

-- ---------------------------------------------------------------------
-- 7. tipo_consulta
-- MER: entidad TIPO_CONSULTA (catálogo con tarifa, HU-13 y HU-15).
-- costo_base es la tarifa de HOY. Lo que se cobró en el pasado queda
-- congelado en factura.costo_consulta.
-- ---------------------------------------------------------------------
CREATE TABLE tipo_consulta (
    id_tipo_consulta  INTEGER GENERATED ALWAYS AS IDENTITY,
    nombre            VARCHAR(60)    NOT NULL,
    costo_base        NUMERIC(12,2)  NOT NULL,
    activo            BOOLEAN        NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_tipo_consulta PRIMARY KEY (id_tipo_consulta),
    CONSTRAINT uq_tipo_consulta_nombre UNIQUE (nombre),
    CONSTRAINT ck_tipo_consulta_costo CHECK (costo_base >= 0)
);

-- ---------------------------------------------------------------------
-- 8. convenio_descuento
-- MER: relación TIENE_DESCUENTO (CONVENIO N : M TIPO_CONSULTA) con el
-- atributo porcentaje.
-- Regla N:M: tabla nueva con las dos llaves foráneas; juntas forman la
-- llave primaria. El atributo de la relación (porcentaje) depende de la
-- pareja completa (convenio, tipo), no de una sola: por eso cumple 2FN.
-- ---------------------------------------------------------------------
CREATE TABLE convenio_descuento (
    id_convenio       INTEGER       NOT NULL,
    id_tipo_consulta  INTEGER       NOT NULL,
    porcentaje        NUMERIC(5,2)  NOT NULL,
    CONSTRAINT pk_convenio_descuento PRIMARY KEY (id_convenio, id_tipo_consulta),
    CONSTRAINT fk_convenio_descuento_convenio FOREIGN KEY (id_convenio) REFERENCES convenio (id_convenio),
    CONSTRAINT fk_convenio_descuento_tipo_consulta FOREIGN KEY (id_tipo_consulta)
        REFERENCES tipo_consulta (id_tipo_consulta),
    CONSTRAINT ck_convenio_descuento_porcentaje CHECK (porcentaje BETWEEN 0 AND 100)
);

-- ---------------------------------------------------------------------
-- 9. especialidad
-- MER: entidad ESPECIALIDAD (catálogo).
-- ---------------------------------------------------------------------
CREATE TABLE especialidad (
    id_especialidad  INTEGER GENERATED ALWAYS AS IDENTITY,
    nombre           VARCHAR(60)   NOT NULL,
    descripcion      VARCHAR(300),
    activo           BOOLEAN       NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_especialidad PRIMARY KEY (id_especialidad),
    CONSTRAINT uq_especialidad_nombre UNIQUE (nombre)
);

-- ---------------------------------------------------------------------
-- 10. servicio_adicional
-- MER: entidad SERVICIO_ADICIONAL (laboratorio, rayos X, fisioterapia,
-- vacunación...). precio_vigente es el precio de HOY; el que se cobró
-- queda congelado en cargo.precio_aplicado.
-- ---------------------------------------------------------------------
CREATE TABLE servicio_adicional (
    id_servicio     INTEGER GENERATED ALWAYS AS IDENTITY,
    nombre          VARCHAR(60)    NOT NULL,
    categoria       VARCHAR(30),
    precio_vigente  NUMERIC(12,2)  NOT NULL,
    activo          BOOLEAN        NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_servicio_adicional PRIMARY KEY (id_servicio),
    CONSTRAINT uq_servicio_adicional_nombre UNIQUE (nombre),
    CONSTRAINT ck_servicio_adicional_precio CHECK (precio_vigente >= 0)
);

-- ---------------------------------------------------------------------
-- 11. paciente
-- MER: PACIENTE, subtipo de PERSONA (especialización total y solapada:
-- una persona puede ser paciente y empleado a la vez).
-- Regla de especialización: el subtipo usa la MISMA llave del supertipo,
-- que es a la vez llave primaria y llave foránea (1:1 con persona).
-- PACIENTE también es supertipo de AFILIADO, PARTICULAR y CONVENIO
-- (corrección 3 de la Entrega 1): "categoria" es el discriminador.
-- CODEUDA (PACIENTE 1 : N PACIENTE) es una relación recursiva: llave
-- foránea a la misma tabla, con nulos (no todos tienen codeudor).
-- ---------------------------------------------------------------------
CREATE TABLE paciente (
    id_persona      INTEGER      NOT NULL,
    categoria       VARCHAR(20)  NOT NULL,
    fecha_registro  DATE         NOT NULL,
    id_codeudor     INTEGER,
    CONSTRAINT pk_paciente PRIMARY KEY (id_persona),
    CONSTRAINT fk_paciente_persona FOREIGN KEY (id_persona) REFERENCES persona (id_persona),
    CONSTRAINT fk_paciente_codeudor FOREIGN KEY (id_codeudor) REFERENCES paciente (id_persona),
    CONSTRAINT ck_paciente_categoria CHECK (categoria IN ('afiliado', 'particular', 'convenio')),
    -- Nadie es su propio codeudor.
    CONSTRAINT ck_paciente_codeudor CHECK (id_codeudor <> id_persona)
);

-- ---------------------------------------------------------------------
-- 12. paciente_afiliado
-- MER: subtipo AFILIADO de PACIENTE + relación ESTA_ASEGURADO
-- (AFILIADO N : 1 ASEGURADORA). Solo los afiliados tienen aseguradora y
-- número de afiliación; por eso esos datos viven aquí y no en paciente
-- (si estuvieran en paciente, serían nulos para particulares y convenio).
-- ---------------------------------------------------------------------
CREATE TABLE paciente_afiliado (
    id_persona        INTEGER      NOT NULL,
    id_aseguradora    INTEGER      NOT NULL,
    num_afiliacion    VARCHAR(20)  NOT NULL,
    fecha_afiliacion  DATE         NOT NULL,
    CONSTRAINT pk_paciente_afiliado PRIMARY KEY (id_persona),
    CONSTRAINT fk_paciente_afiliado_paciente FOREIGN KEY (id_persona) REFERENCES paciente (id_persona),
    CONSTRAINT fk_paciente_afiliado_aseguradora FOREIGN KEY (id_aseguradora)
        REFERENCES aseguradora (id_aseguradora)
);

-- ---------------------------------------------------------------------
-- 13. paciente_convenio
-- MER: subtipo CONVENIO de PACIENTE + relación PERTENECE_CONVENIO
-- (N : 1 con CONVENIO). PARTICULAR no tiene datos propios, así que no
-- lleva tabla: le basta categoria = 'particular'.
-- Que la categoría coincida con la subtabla lo valida Java
-- (PacienteService), porque un CHECK no puede mirar otra tabla.
-- ---------------------------------------------------------------------
CREATE TABLE paciente_convenio (
    id_persona   INTEGER  NOT NULL,
    id_convenio  INTEGER  NOT NULL,
    CONSTRAINT pk_paciente_convenio PRIMARY KEY (id_persona),
    CONSTRAINT fk_paciente_convenio_paciente FOREIGN KEY (id_persona) REFERENCES paciente (id_persona),
    CONSTRAINT fk_paciente_convenio_convenio FOREIGN KEY (id_convenio) REFERENCES convenio (id_convenio)
);

-- ---------------------------------------------------------------------
-- 14. empleado
-- MER: EMPLEADO, subtipo de PERSONA (misma regla que paciente).
-- Corrección 4: recepcionista y administrador ya no son tablas; son
-- empleados con un usuario cuyo rol lo dice (usuario.rol).
-- salario acepta nulos porque ningún formulario lo pide (decisión 2).
-- ---------------------------------------------------------------------
CREATE TABLE empleado (
    id_persona          INTEGER        NOT NULL,
    fecha_contratacion  DATE           NOT NULL,
    salario             NUMERIC(12,2),
    activo              BOOLEAN        NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_empleado PRIMARY KEY (id_persona),
    CONSTRAINT fk_empleado_persona FOREIGN KEY (id_persona) REFERENCES persona (id_persona),
    CONSTRAINT ck_empleado_salario CHECK (salario >= 0)
);

-- ---------------------------------------------------------------------
-- 15. medico
-- MER: MEDICO, subtipo de EMPLEADO (especialización parcial: no todo
-- empleado es médico). SUPERVISA (MEDICO 1 : N MEDICO) es recursiva,
-- igual que CODEUDA.
-- ---------------------------------------------------------------------
CREATE TABLE medico (
    id_persona         INTEGER      NOT NULL,
    registro_medico    VARCHAR(20)  NOT NULL,
    anios_experiencia  SMALLINT     NOT NULL,
    id_supervisor      INTEGER,
    CONSTRAINT pk_medico PRIMARY KEY (id_persona),
    CONSTRAINT fk_medico_empleado FOREIGN KEY (id_persona) REFERENCES empleado (id_persona),
    CONSTRAINT fk_medico_supervisor FOREIGN KEY (id_supervisor) REFERENCES medico (id_persona),
    CONSTRAINT uq_medico_registro UNIQUE (registro_medico),
    CONSTRAINT ck_medico_anios CHECK (anios_experiencia >= 0),
    CONSTRAINT ck_medico_supervisor CHECK (id_supervisor <> id_persona)
);

-- ---------------------------------------------------------------------
-- 16. usuario
-- MER: entidad USUARIO y relación TIENE_USUARIO (EMPLEADO 1 : 1 USUARIO).
-- Regla 1:1: llave foránea en un lado + UNIQUE, para que un empleado no
-- tenga dos usuarios. El rol es atributo (corrección 4).
-- La contraseña NUNCA se guarda: se guarda su hash PBKDF2 (con sal), que
-- genera Java (seguridad.PasswordUtil). Ni el DBA puede leer la clave.
-- ---------------------------------------------------------------------
CREATE TABLE usuario (
    id_usuario       INTEGER GENERATED ALWAYS AS IDENTITY,
    id_persona       INTEGER       NOT NULL,
    nombre_usuario   VARCHAR(30)   NOT NULL,
    contrasena_hash  VARCHAR(255)  NOT NULL,
    rol              VARCHAR(20)   NOT NULL,
    activo           BOOLEAN       NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_usuario PRIMARY KEY (id_usuario),
    CONSTRAINT fk_usuario_empleado FOREIGN KEY (id_persona) REFERENCES empleado (id_persona),
    CONSTRAINT uq_usuario_empleado UNIQUE (id_persona),
    CONSTRAINT uq_usuario_nombre UNIQUE (nombre_usuario),
    CONSTRAINT ck_usuario_rol CHECK (rol IN ('recepcionista', 'administrador', 'director'))
);

-- ---------------------------------------------------------------------
-- 17. medico_especialidad
-- MER: relación TIENE_ESPECIALIDAD (MEDICO N : M ESPECIALIDAD).
-- Regla N:M: tabla nueva cuya llave primaria es la pareja de llaves.
-- ---------------------------------------------------------------------
CREATE TABLE medico_especialidad (
    id_medico        INTEGER  NOT NULL,
    id_especialidad  INTEGER  NOT NULL,
    CONSTRAINT pk_medico_especialidad PRIMARY KEY (id_medico, id_especialidad),
    CONSTRAINT fk_medico_especialidad_medico FOREIGN KEY (id_medico) REFERENCES medico (id_persona),
    CONSTRAINT fk_medico_especialidad_especialidad FOREIGN KEY (id_especialidad)
        REFERENCES especialidad (id_especialidad)
);

-- ---------------------------------------------------------------------
-- 18. horario_medico
-- MER: entidad débil HORARIO_MEDICO con relación identificadora
-- TIENE_HORARIO. Regla de entidad débil: su llave primaria es la llave
-- del dueño (id_medico) + su llave parcial (dia_semana, hora_inicio).
-- Un médico puede tener dos franjas el mismo día (mañana y tarde).
-- dia_semana: 1 = lunes ... 7 = domingo, igual que DayOfWeek en Java y
-- EXTRACT(ISODOW FROM fecha) en PostgreSQL.
-- Que dos franjas del mismo día no se crucen lo valida Java
-- (MedicoService.guardar): un CHECK solo ve una fila a la vez.
-- ---------------------------------------------------------------------
CREATE TABLE horario_medico (
    id_medico    INTEGER   NOT NULL,
    dia_semana   SMALLINT  NOT NULL,
    hora_inicio  TIME      NOT NULL,
    hora_fin     TIME      NOT NULL,
    CONSTRAINT pk_horario_medico PRIMARY KEY (id_medico, dia_semana, hora_inicio),
    CONSTRAINT fk_horario_medico_medico FOREIGN KEY (id_medico) REFERENCES medico (id_persona),
    CONSTRAINT ck_horario_medico_dia CHECK (dia_semana BETWEEN 1 AND 7),
    CONSTRAINT ck_horario_medico_horas CHECK (hora_fin > hora_inicio)
);

-- ---------------------------------------------------------------------
-- 19. cita
-- MER: entidad CITA con TIENE_CITA (PACIENTE 1:N), CITA_CON (MEDICO 1:N)
-- y CITA_ES_DE_TIPO (TIPO_CONSULTA 1:N): tres llaves foráneas en el lado N.
-- Corrección 5: ya no guarda qué recepcionista la registró.
-- Estados: programada -> en curso -> finalizada; programada -> cancelada
-- o no asistio. Que solo ocurran esos pasos lo controla Java
-- (EstadoCita.puedePasarA) y cada UPDATE pide el estado anterior en su
-- WHERE ("solo si está programada").
-- ---------------------------------------------------------------------
CREATE TABLE cita (
    id_cita             INTEGER GENERATED ALWAYS AS IDENTITY,
    id_paciente         INTEGER       NOT NULL,
    id_medico           INTEGER       NOT NULL,
    id_tipo_consulta    INTEGER       NOT NULL,
    fecha               DATE          NOT NULL,
    hora_programada     TIME          NOT NULL,
    estado              VARCHAR(20)   NOT NULL,
    hora_llegada        TIME,
    fecha_creacion      TIMESTAMP     NOT NULL,
    fecha_cancelacion   TIMESTAMP,
    motivo_cancelacion  VARCHAR(300),
    CONSTRAINT pk_cita PRIMARY KEY (id_cita),
    CONSTRAINT fk_cita_paciente FOREIGN KEY (id_paciente) REFERENCES paciente (id_persona),
    CONSTRAINT fk_cita_medico FOREIGN KEY (id_medico) REFERENCES medico (id_persona),
    CONSTRAINT fk_cita_tipo_consulta FOREIGN KEY (id_tipo_consulta) REFERENCES tipo_consulta (id_tipo_consulta),
    CONSTRAINT ck_cita_estado CHECK (estado IN ('programada', 'en curso', 'finalizada', 'cancelada', 'no asistio')),
    -- Una cita cancelada siempre dice cuándo y por qué.
    CONSTRAINT ck_cita_cancelacion CHECK (
        estado <> 'cancelada'
        OR (fecha_cancelacion IS NOT NULL AND motivo_cancelacion IS NOT NULL)
    )
);

-- ---------------------------------------------------------------------
-- 20. turno
-- MER: entidad TURNO (paciente que llega sin cita, HU-09) con
-- TIENE_TURNO, TURNO_CON y TURNO_ES_DE_TIPO (1:N).
-- El número de turno vuelve a empezar en 1 cada día: por eso lo único
-- es la pareja (fecha, num_turno), no num_turno solo.
-- ---------------------------------------------------------------------
CREATE TABLE turno (
    id_turno          INTEGER GENERATED ALWAYS AS IDENTITY,
    id_paciente       INTEGER      NOT NULL,
    id_medico         INTEGER      NOT NULL,
    id_tipo_consulta  INTEGER      NOT NULL,
    fecha             DATE         NOT NULL,
    num_turno         SMALLINT     NOT NULL,
    hora_asignacion   TIME         NOT NULL,
    estado            VARCHAR(20)  NOT NULL,
    CONSTRAINT pk_turno PRIMARY KEY (id_turno),
    CONSTRAINT fk_turno_paciente FOREIGN KEY (id_paciente) REFERENCES paciente (id_persona),
    CONSTRAINT fk_turno_medico FOREIGN KEY (id_medico) REFERENCES medico (id_persona),
    CONSTRAINT fk_turno_tipo_consulta FOREIGN KEY (id_tipo_consulta) REFERENCES tipo_consulta (id_tipo_consulta),
    CONSTRAINT uq_turno_numero UNIQUE (fecha, num_turno),
    CONSTRAINT ck_turno_numero CHECK (num_turno > 0),
    CONSTRAINT ck_turno_estado CHECK (estado IN ('en espera', 'atendido', 'cancelado'))
);

-- ---------------------------------------------------------------------
-- 21. atencion
-- MER: entidad ATENCION (la consulta que de verdad ocurre) con
-- PROVIENE_DE_CITA y PROVIENE_DE_TURNO, las dos 1:1 y parciales.
-- Regla 1:1 parcial: llave foránea opcional (acepta nulos) + UNIQUE.
-- UNIQUE deja varias filas con NULL, así que muchas atenciones pueden
-- venir de turno (id_cita nulo) sin chocar.
-- La fecha no se repite aquí: es la de su cita o su turno (si se
-- guardara también aquí, sería una dependencia transitiva).
-- La duración es derivada (hora_fin - hora_inicio): no se guarda.
-- ---------------------------------------------------------------------
CREATE TABLE atencion (
    id_atencion    INTEGER GENERATED ALWAYS AS IDENTITY,
    id_cita        INTEGER,
    id_turno       INTEGER,
    hora_inicio    TIME          NOT NULL,
    hora_fin       TIME,
    observaciones  VARCHAR(300),
    CONSTRAINT pk_atencion PRIMARY KEY (id_atencion),
    CONSTRAINT fk_atencion_cita FOREIGN KEY (id_cita) REFERENCES cita (id_cita),
    CONSTRAINT fk_atencion_turno FOREIGN KEY (id_turno) REFERENCES turno (id_turno),
    CONSTRAINT uq_atencion_cita UNIQUE (id_cita),
    CONSTRAINT uq_atencion_turno UNIQUE (id_turno),
    -- Viene de una cita o de un turno, nunca de los dos ni de ninguno.
    CONSTRAINT ck_atencion_origen CHECK (
        (id_cita IS NOT NULL AND id_turno IS NULL)
        OR (id_cita IS NULL AND id_turno IS NOT NULL)
    ),
    -- Mientras hora_fin sea NULL la atención sigue abierta.
    CONSTRAINT ck_atencion_horas CHECK (hora_fin IS NULL OR hora_fin >= hora_inicio)
);

-- ---------------------------------------------------------------------
-- 22. cargo
-- MER: entidad CARGO (un servicio adicional cargado a una atención) con
-- TIENE_CARGO (ATENCION 1:N) y CORRESPONDE_A (SERVICIO_ADICIONAL 1:N).
-- Tiene id propio para poder cargar el mismo servicio dos veces en la
-- misma atención (HU-10 caso 3). precio_aplicado congela el precio del
-- momento: si mañana sube el servicio, esta cuenta no cambia (no es
-- redundante con precio_vigente porque depende del cargo, no del servicio).
-- ---------------------------------------------------------------------
CREATE TABLE cargo (
    id_cargo         INTEGER GENERATED ALWAYS AS IDENTITY,
    id_atencion      INTEGER        NOT NULL,
    id_servicio      INTEGER        NOT NULL,
    fecha_hora       TIMESTAMP      NOT NULL,
    cantidad         SMALLINT       NOT NULL,
    precio_aplicado  NUMERIC(12,2)  NOT NULL,
    CONSTRAINT pk_cargo PRIMARY KEY (id_cargo),
    CONSTRAINT fk_cargo_atencion FOREIGN KEY (id_atencion) REFERENCES atencion (id_atencion),
    CONSTRAINT fk_cargo_servicio FOREIGN KEY (id_servicio) REFERENCES servicio_adicional (id_servicio),
    CONSTRAINT ck_cargo_cantidad CHECK (cantidad > 0),
    CONSTRAINT ck_cargo_precio CHECK (precio_aplicado >= 0)
);

-- ---------------------------------------------------------------------
-- 23. factura
-- MER: entidad FACTURA con TIENE_FACTURA (ATENCION 1 : 1 FACTURA).
-- Una deuda es una factura con estado_pago = 'pendiente' (HU-12).
-- El total NO se guarda (atributo derivado [total] del MER):
--   total = costo_consulta - costo_consulta * porcentaje_descuento / 100
--           + suma(cantidad * precio_aplicado) de los cargos de la atención
-- Se calcula en la vista v_factura_total (04_vistas.sql). Guardarlo
-- obligaría a mantenerlo igual a la suma de los cargos a mano.
-- costo_consulta y porcentaje_descuento sí se guardan: son los valores del
-- día en que se facturó (dependen de la factura, no del catálogo).
-- ---------------------------------------------------------------------
CREATE TABLE factura (
    id_factura            INTEGER GENERATED ALWAYS AS IDENTITY,
    num_factura           VARCHAR(20)    NOT NULL,
    id_atencion           INTEGER        NOT NULL,
    fecha_emision         DATE           NOT NULL,
    costo_consulta        NUMERIC(12,2)  NOT NULL,
    porcentaje_descuento  NUMERIC(5,2)   NOT NULL,
    estado_pago           VARCHAR(20)    NOT NULL,
    metodo_pago           VARCHAR(20),
    fecha_pago            DATE,
    CONSTRAINT pk_factura PRIMARY KEY (id_factura),
    CONSTRAINT fk_factura_atencion FOREIGN KEY (id_atencion) REFERENCES atencion (id_atencion),
    CONSTRAINT uq_factura_numero UNIQUE (num_factura),
    CONSTRAINT uq_factura_atencion UNIQUE (id_atencion),
    CONSTRAINT ck_factura_costo CHECK (costo_consulta >= 0),
    CONSTRAINT ck_factura_porcentaje CHECK (porcentaje_descuento BETWEEN 0 AND 100),
    CONSTRAINT ck_factura_estado_pago CHECK (estado_pago IN ('pagada', 'pendiente')),
    CONSTRAINT ck_factura_metodo_pago CHECK (metodo_pago IN ('efectivo', 'tarjeta', 'transferencia')),
    -- Pagada: con método y fecha de pago. Pendiente: sin ninguno de los dos.
    CONSTRAINT ck_factura_pago CHECK (
        (estado_pago = 'pagada' AND metodo_pago IS NOT NULL AND fecha_pago IS NOT NULL)
        OR (estado_pago = 'pendiente' AND metodo_pago IS NULL AND fecha_pago IS NULL)
    )
);


-- =====================================================================
-- 3. ÍNDICES
-- Las llaves primarias y los UNIQUE ya crean su índice solos. Estos son
-- para las búsquedas que más se repiten. Un índice acelera las lecturas
-- (como el índice de un libro) pero hace un poco más lentas las
-- escrituras, por eso no se pone en todas las columnas.
-- =====================================================================

-- Disponibilidad y choque de horario: "citas del médico X el día Y".
CREATE INDEX i_cita_medico_fecha ON cita (id_medico, fecha);

-- Reporte de citas por paciente (HU-19) y deuda del paciente.
CREATE INDEX i_cita_paciente ON cita (id_paciente);

-- Cargos de una atención (pantalla de atención y total de la factura).
CREATE INDEX i_cargo_atencion ON cargo (id_atencion);

-- Un médico no puede tener dos citas ACTIVAS a la misma fecha y hora
-- (decisión abierta 3). No sirve un UNIQUE normal sobre
-- (id_medico, fecha, hora_programada), porque una cita cancelada no debe
-- bloquear esa hora para otro paciente. Un índice único PARCIAL solo
-- cuenta las filas que cumplen el WHERE.
-- Java ya revisa el choque dentro de la transacción de agendar
-- (CitaService), pero si dos recepcionistas agendan la misma hora al
-- mismo tiempo, las dos revisiones pueden pasar antes de que cualquiera
-- haga COMMIT. Este índice hace que la segunda falle siempre; Java
-- (MensajesBD) muestra "ese médico ya tiene una cita a esa hora".
CREATE UNIQUE INDEX uq_cita_medico_activa ON cita (id_medico, fecha, hora_programada)
    WHERE estado IN ('programada', 'en curso');
