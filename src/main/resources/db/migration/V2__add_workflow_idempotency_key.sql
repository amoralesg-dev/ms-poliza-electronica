ALTER TABLE requisicion_evaluacion
    ADD COLUMN workflow_idempotency_key VARCHAR(120) NULL;
