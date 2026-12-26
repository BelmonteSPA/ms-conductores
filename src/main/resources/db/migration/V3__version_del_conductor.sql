-- Dos cambios a la vez sobre el mismo conductor: Hibernate compara este numero antes de guardar (@Version)
ALTER TABLE conductores ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
