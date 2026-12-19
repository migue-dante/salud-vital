-- Salud Vital - Script DDL (23 tablas)
-- Motor: PostgreSQL 15+ (probado en 16)
-- Convencion: pk_, fk_, uq_, ck_, i_

----------------------------------------------------------------------------
-- 1. LIMPIEZA
----------------------------------------------------------------------------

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


----------------------------------------------------------------------------------
-- 2. TABLAS
----------------------------------------------------------------------------------

-- 1. persona (fecha_nacimiento y sexo permiten nulos porque medicos no los pide)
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
    CONSTRAINT uq_persona_documento UNIQUE (num_documento),
    CONSTRAINT ck_persona_tipo_documento CHECK (tipo_documento IN ('CC', 'TI', 'CE', 'PA', 'RC')),
    CONSTRAINT ck_persona_sexo CHECK (sexo IN ('F', 'M'))
);

-- 2. telefono_persona
CREATE TABLE telefono_persona (
    id_persona  INTEGER      NOT NULL,
    telefono    VARCHAR(20)  NOT NULL,
    CONSTRAINT pk_telefono_persona PRIMARY KEY (id_persona, telefono),
    CONSTRAINT fk_telefono_persona_persona FOREIGN KEY (id_persona) REFERENCES persona (id_persona) ON DELETE CASCADE
);

-- 3. aseguradora
CREATE TABLE aseguradora (
    id_aseguradora  INTEGER GENERATED ALWAYS AS IDENTITY,
    nombre          VARCHAR(60)  NOT NULL,
    nit             VARCHAR(20)  NOT NULL,
    activo          BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_aseguradora PRIMARY KEY (id_aseguradora),
    CONSTRAINT uq_aseguradora_nombre UNIQUE (nombre),
    CONSTRAINT uq_aseguradora_nit UNIQUE (nit)
);

-- 4. telefono_aseguradora
CREATE TABLE telefono_aseguradora (
    id_aseguradora  INTEGER      NOT NULL,
    telefono        VARCHAR(20)  NOT NULL,
    CONSTRAINT pk_telefono_aseguradora PRIMARY KEY (id_aseguradora, telefono),
    CONSTRAINT fk_telefono_aseguradora_aseguradora FOREIGN KEY (id_aseguradora)
        REFERENCES aseguradora (id_aseguradora) ON DELETE CASCADE
);

-- 5. empresa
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

-- 6. convenio
CREATE TABLE convenio (
    id_convenio   INTEGER GENERATED ALWAYS AS IDENTITY,
    id_empresa    INTEGER       NOT NULL,
    nombre        VARCHAR(60)   NOT NULL,
    beneficios    VARCHAR(300),
    fecha_inicio  DATE          NOT NULL,
    fecha_fin     DATE          NOT NULL,
    activo        BOOLEAN       NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_convenio PRIMARY KEY (id_convenio),
    CONSTRAINT fk_convenio_empresa FOREIGN KEY (id_empresa) REFERENCES empresa (id_empresa) ON DELETE RESTRICT,
    CONSTRAINT ck_convenio_fechas CHECK (fecha_fin >= fecha_inicio)
);

-- 7. tipo_consulta
CREATE TABLE tipo_consulta (
    id_tipo_consulta  INTEGER GENERATED ALWAYS AS IDENTITY,
    nombre            VARCHAR(60)    NOT NULL,
    costo_base        NUMERIC(12,2)  NOT NULL,
    activo            BOOLEAN        NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_tipo_consulta PRIMARY KEY (id_tipo_consulta),
    CONSTRAINT uq_tipo_consulta_nombre UNIQUE (nombre),
    CONSTRAINT ck_tipo_consulta_costo CHECK (costo_base >= 0)
);

-- 8. convenio_descuento
CREATE TABLE convenio_descuento (
    id_convenio       INTEGER       NOT NULL,
    id_tipo_consulta  INTEGER       NOT NULL,
    porcentaje        NUMERIC(5,2)  NOT NULL,
    CONSTRAINT pk_convenio_descuento PRIMARY KEY (id_convenio, id_tipo_consulta),
    CONSTRAINT fk_convenio_descuento_convenio FOREIGN KEY (id_convenio) REFERENCES convenio (id_convenio) ON DELETE CASCADE,
    CONSTRAINT fk_convenio_descuento_tipo_consulta FOREIGN KEY (id_tipo_consulta)
        REFERENCES tipo_consulta (id_tipo_consulta) ON DELETE CASCADE,
    CONSTRAINT ck_convenio_descuento_porcentaje CHECK (porcentaje BETWEEN 0 AND 100)
);

-- 9. especialidad
CREATE TABLE especialidad (
    id_especialidad  INTEGER GENERATED ALWAYS AS IDENTITY,
    nombre           VARCHAR(60)   NOT NULL,
    descripcion      VARCHAR(300),
    activo           BOOLEAN       NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_especialidad PRIMARY KEY (id_especialidad),
    CONSTRAINT uq_especialidad_nombre UNIQUE (nombre)
);

-- 10. servicio_adicional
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

-- 11. paciente
CREATE TABLE paciente (
    id_persona      INTEGER      NOT NULL,
    categoria       VARCHAR(20)  NOT NULL,
    fecha_registro  DATE         NOT NULL DEFAULT CURRENT_DATE,
    id_codeudor     INTEGER,
    CONSTRAINT pk_paciente PRIMARY KEY (id_persona),
    CONSTRAINT fk_paciente_persona FOREIGN KEY (id_persona) REFERENCES persona (id_persona) ON DELETE RESTRICT,
    CONSTRAINT fk_paciente_codeudor FOREIGN KEY (id_codeudor) REFERENCES paciente (id_persona) ON DELETE RESTRICT,
    CONSTRAINT ck_paciente_categoria CHECK (categoria IN ('afiliado', 'particular', 'convenio')),
    CONSTRAINT ck_paciente_codeudor CHECK (id_codeudor <> id_persona) -- nadie es su propio codeudor
);

-- 12. paciente_afiliado
CREATE TABLE paciente_afiliado (
    id_persona        INTEGER      NOT NULL,
    id_aseguradora    INTEGER      NOT NULL,
    num_afiliacion    VARCHAR(20)  NOT NULL,
    fecha_afiliacion  DATE         NOT NULL,
    CONSTRAINT pk_paciente_afiliado PRIMARY KEY (id_persona),
    CONSTRAINT fk_paciente_afiliado_paciente FOREIGN KEY (id_persona) REFERENCES paciente (id_persona) ON DELETE RESTRICT,
    CONSTRAINT fk_paciente_afiliado_aseguradora FOREIGN KEY (id_aseguradora)
        REFERENCES aseguradora (id_aseguradora) ON DELETE RESTRICT
);

-- 13. paciente_convenio
CREATE TABLE paciente_convenio (
    id_persona   INTEGER  NOT NULL,
    id_convenio  INTEGER  NOT NULL,
    CONSTRAINT pk_paciente_convenio PRIMARY KEY (id_persona),
    CONSTRAINT fk_paciente_convenio_paciente FOREIGN KEY (id_persona) REFERENCES paciente (id_persona) ON DELETE RESTRICT,
    CONSTRAINT fk_paciente_convenio_convenio FOREIGN KEY (id_convenio) REFERENCES convenio (id_convenio) ON DELETE RESTRICT
);

-- 14. empleado
CREATE TABLE empleado (
    id_persona          INTEGER        NOT NULL,
    fecha_contratacion  DATE           NOT NULL,
    salario             NUMERIC(12,2),
    activo              BOOLEAN        NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_empleado PRIMARY KEY (id_persona),
    CONSTRAINT fk_empleado_persona FOREIGN KEY (id_persona) REFERENCES persona (id_persona) ON DELETE RESTRICT,
    CONSTRAINT ck_empleado_salario CHECK (salario >= 0)
);

-- 15. medico
CREATE TABLE medico (
    id_persona         INTEGER      NOT NULL,
    registro_medico    VARCHAR(20)  NOT NULL,
    anios_experiencia  SMALLINT     NOT NULL DEFAULT 0,
    id_supervisor      INTEGER,
    CONSTRAINT pk_medico PRIMARY KEY (id_persona),
    CONSTRAINT fk_medico_empleado FOREIGN KEY (id_persona) REFERENCES empleado (id_persona) ON DELETE RESTRICT,
    CONSTRAINT fk_medico_supervisor FOREIGN KEY (id_supervisor) REFERENCES medico (id_persona) ON DELETE RESTRICT,
    CONSTRAINT uq_medico_registro UNIQUE (registro_medico),
    CONSTRAINT ck_medico_anios CHECK (anios_experiencia >= 0),
    CONSTRAINT ck_medico_supervisor CHECK (id_supervisor <> id_persona) -- nadie es su propio supervisor
);

-- 16. usuario
CREATE TABLE usuario (
    id_usuario       INTEGER GENERATED ALWAYS AS IDENTITY,
    id_persona       INTEGER       NOT NULL,
    nombre_usuario   VARCHAR(30)   NOT NULL,
    contrasena_hash  VARCHAR(255)  NOT NULL,
    rol              VARCHAR(20)   NOT NULL,
    activo           BOOLEAN       NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_usuario PRIMARY KEY (id_usuario),
    CONSTRAINT fk_usuario_empleado FOREIGN KEY (id_persona) REFERENCES empleado (id_persona) ON DELETE RESTRICT,
    CONSTRAINT uq_usuario_empleado UNIQUE (id_persona),
    CONSTRAINT uq_usuario_nombre UNIQUE (nombre_usuario),
    CONSTRAINT ck_usuario_rol CHECK (rol IN ('recepcionista', 'administrador', 'director'))
);

-- 17. medico_especialidad
CREATE TABLE medico_especialidad (
    id_medico        INTEGER  NOT NULL,
    id_especialidad  INTEGER  NOT NULL,
    CONSTRAINT pk_medico_especialidad PRIMARY KEY (id_medico, id_especialidad),
    CONSTRAINT fk_medico_especialidad_medico FOREIGN KEY (id_medico) REFERENCES medico (id_persona) ON DELETE CASCADE,
    CONSTRAINT fk_medico_especialidad_especialidad FOREIGN KEY (id_especialidad)
        REFERENCES especialidad (id_especialidad) ON DELETE CASCADE
);

-- 18. horario_medico (dia_semana: 1 = lunes ... 7 = domingo)
CREATE TABLE horario_medico (
    id_medico    INTEGER   NOT NULL,
    dia_semana   SMALLINT  NOT NULL,
    hora_inicio  TIME      NOT NULL,
    hora_fin     TIME      NOT NULL,
    CONSTRAINT pk_horario_medico PRIMARY KEY (id_medico, dia_semana, hora_inicio),
    CONSTRAINT fk_horario_medico_medico FOREIGN KEY (id_medico) REFERENCES medico (id_persona) ON DELETE CASCADE,
    CONSTRAINT ck_horario_medico_dia CHECK (dia_semana BETWEEN 1 AND 7),
    CONSTRAINT ck_horario_medico_horas CHECK (hora_fin > hora_inicio)
);

-- 19. cita
CREATE TABLE cita (
    id_cita             INTEGER GENERATED ALWAYS AS IDENTITY,
    id_paciente         INTEGER       NOT NULL,
    id_medico           INTEGER       NOT NULL,
    id_tipo_consulta    INTEGER       NOT NULL,
    fecha               DATE          NOT NULL,
    hora_programada     TIME          NOT NULL,
    estado              VARCHAR(20)   NOT NULL DEFAULT 'programada',
    hora_llegada        TIME,
    fecha_creacion      TIMESTAMP     NOT NULL DEFAULT LOCALTIMESTAMP(0),
    fecha_cancelacion   TIMESTAMP,
    motivo_cancelacion  VARCHAR(300),
    CONSTRAINT pk_cita PRIMARY KEY (id_cita),
    CONSTRAINT fk_cita_paciente FOREIGN KEY (id_paciente) REFERENCES paciente (id_persona) ON DELETE RESTRICT,
    CONSTRAINT fk_cita_medico FOREIGN KEY (id_medico) REFERENCES medico (id_persona) ON DELETE RESTRICT,
    CONSTRAINT fk_cita_tipo_consulta FOREIGN KEY (id_tipo_consulta) REFERENCES tipo_consulta (id_tipo_consulta) ON DELETE RESTRICT,
    CONSTRAINT ck_cita_estado CHECK (estado IN ('programada', 'en curso', 'finalizada', 'cancelada', 'no asistio')),
    CONSTRAINT ck_cita_cancelacion CHECK (
        estado <> 'cancelada'
        OR (fecha_cancelacion IS NOT NULL AND motivo_cancelacion IS NOT NULL)
    )
);

-- 20. turno (el numero se reinicia cada dia)
CREATE TABLE turno (
    id_turno          INTEGER GENERATED ALWAYS AS IDENTITY,
    id_paciente       INTEGER      NOT NULL,
    id_medico         INTEGER      NOT NULL,
    id_tipo_consulta  INTEGER      NOT NULL,
    fecha             DATE         NOT NULL,
    num_turno         SMALLINT     NOT NULL,
    hora_asignacion   TIME         NOT NULL,
    estado            VARCHAR(20)  NOT NULL DEFAULT 'en espera',
    CONSTRAINT pk_turno PRIMARY KEY (id_turno),
    CONSTRAINT fk_turno_paciente FOREIGN KEY (id_paciente) REFERENCES paciente (id_persona) ON DELETE RESTRICT,
    CONSTRAINT fk_turno_medico FOREIGN KEY (id_medico) REFERENCES medico (id_persona) ON DELETE RESTRICT,
    CONSTRAINT fk_turno_tipo_consulta FOREIGN KEY (id_tipo_consulta) REFERENCES tipo_consulta (id_tipo_consulta) ON DELETE RESTRICT,
    CONSTRAINT uq_turno_numero UNIQUE (fecha, num_turno),
    CONSTRAINT ck_turno_numero CHECK (num_turno > 0),
    CONSTRAINT ck_turno_estado CHECK (estado IN ('en espera', 'atendido', 'cancelado'))
);

-- 21. atencion (hora_fin NULL indica que sigue abierta)
CREATE TABLE atencion (
    id_atencion    INTEGER GENERATED ALWAYS AS IDENTITY,
    id_cita        INTEGER,
    id_turno       INTEGER,
    hora_inicio    TIME          NOT NULL,
    hora_fin       TIME,
    observaciones  VARCHAR(300),
    CONSTRAINT pk_atencion PRIMARY KEY (id_atencion),
    CONSTRAINT fk_atencion_cita FOREIGN KEY (id_cita) REFERENCES cita (id_cita) ON DELETE RESTRICT,
    CONSTRAINT fk_atencion_turno FOREIGN KEY (id_turno) REFERENCES turno (id_turno) ON DELETE RESTRICT,
    CONSTRAINT uq_atencion_cita UNIQUE (id_cita),
    CONSTRAINT uq_atencion_turno UNIQUE (id_turno),
    CONSTRAINT ck_atencion_origen CHECK (
        (id_cita IS NOT NULL AND id_turno IS NULL)
        OR (id_cita IS NULL AND id_turno IS NOT NULL)
    ),
    CONSTRAINT ck_atencion_horas CHECK (hora_fin IS NULL OR hora_fin >= hora_inicio)
);

-- 22. cargo (precio_aplicado congela el valor cobrado en el momento)
CREATE TABLE cargo (
    id_cargo         INTEGER GENERATED ALWAYS AS IDENTITY,
    id_atencion      INTEGER        NOT NULL,
    id_servicio      INTEGER        NOT NULL,
    fecha_hora       TIMESTAMP      NOT NULL DEFAULT LOCALTIMESTAMP(0),
    cantidad         SMALLINT       NOT NULL,
    precio_aplicado  NUMERIC(12,2)  NOT NULL,
    CONSTRAINT pk_cargo PRIMARY KEY (id_cargo),
    CONSTRAINT fk_cargo_atencion FOREIGN KEY (id_atencion) REFERENCES atencion (id_atencion) ON DELETE RESTRICT,
    CONSTRAINT fk_cargo_servicio FOREIGN KEY (id_servicio) REFERENCES servicio_adicional (id_servicio) ON DELETE RESTRICT,
    CONSTRAINT ck_cargo_cantidad CHECK (cantidad > 0),
    CONSTRAINT ck_cargo_precio CHECK (precio_aplicado >= 0)
);

-- 23. factura (el total se calcula en la vista v_factura_total)
CREATE TABLE factura (
    id_factura            INTEGER GENERATED ALWAYS AS IDENTITY,
    num_factura           VARCHAR(20)    NOT NULL,
    id_atencion           INTEGER        NOT NULL,
    fecha_emision         DATE           NOT NULL DEFAULT CURRENT_DATE,
    costo_consulta        NUMERIC(12,2)  NOT NULL,
    porcentaje_descuento  NUMERIC(5,2)   NOT NULL DEFAULT 0,
    estado_pago           VARCHAR(20)    NOT NULL DEFAULT 'pendiente',
    metodo_pago           VARCHAR(20),
    fecha_pago            DATE,
    CONSTRAINT pk_factura PRIMARY KEY (id_factura),
    CONSTRAINT fk_factura_atencion FOREIGN KEY (id_atencion) REFERENCES atencion (id_atencion) ON DELETE RESTRICT,
    CONSTRAINT uq_factura_numero UNIQUE (num_factura),
    CONSTRAINT uq_factura_atencion UNIQUE (id_atencion),
    CONSTRAINT ck_factura_costo CHECK (costo_consulta >= 0),
    CONSTRAINT ck_factura_porcentaje CHECK (porcentaje_descuento BETWEEN 0 AND 100),
    CONSTRAINT ck_factura_estado_pago CHECK (estado_pago IN ('pagada', 'pendiente')),
    CONSTRAINT ck_factura_metodo_pago CHECK (metodo_pago IN ('efectivo', 'tarjeta', 'transferencia')),
    CONSTRAINT ck_factura_pago CHECK (
        (estado_pago = 'pagada' AND metodo_pago IS NOT NULL AND fecha_pago IS NOT NULL)
        OR (estado_pago = 'pendiente' AND metodo_pago IS NULL AND fecha_pago IS NULL)
    )
);


--------------------------------------------------------------------------------------
-- 3. INDICES
--------------------------------------------------------------------------------------
CREATE INDEX i_cita_medico_fecha ON cita (id_medico, fecha);
CREATE INDEX i_cita_paciente ON cita (id_paciente);
CREATE INDEX i_cargo_atencion ON cargo (id_atencion);

-- Evita dos citas activas del mismo medico a la misma hora sin bloquear canceladas
CREATE UNIQUE INDEX uq_cita_medico_activa ON cita (id_medico, fecha, hora_programada)
    WHERE estado IN ('programada', 'en curso');