CREATE TABLE IF NOT EXISTS ss.ss_evaluacion_retroalimentacion (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    postulacion_id  UUID        NOT NULL,
    tipo_evaluador  VARCHAR(20) NOT NULL
                                CHECK (tipo_evaluador IN ('ESTUDIANTE', 'ENTIDAD')),
    criterio1       SMALLINT    NOT NULL CHECK (criterio1 BETWEEN 1 AND 5),
    criterio2       SMALLINT    NOT NULL CHECK (criterio2 BETWEEN 1 AND 5),
    criterio3       SMALLINT    NOT NULL CHECK (criterio3 BETWEEN 1 AND 5),
    comentario      TEXT,
    fecha_registro  TIMESTAMP   NOT NULL DEFAULT NOW(),
    anonimizado     BOOLEAN     NOT NULL DEFAULT FALSE,

    CONSTRAINT uq_evaluacion_postulacion_tipo UNIQUE (postulacion_id, tipo_evaluador)
);
