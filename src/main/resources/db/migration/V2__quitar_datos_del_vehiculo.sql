-- La patente, el modelo y la capacidad estaban repetidos: ahora viven solo en ms-vehiculos
ALTER TABLE conductores DROP COLUMN patente;
ALTER TABLE conductores DROP COLUMN modelo_vehiculo;
ALTER TABLE conductores DROP COLUMN capacidad_pasajeros;
