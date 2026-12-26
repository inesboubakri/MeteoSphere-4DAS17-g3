-- Données FICTIVES de démonstration pour prevision_db.
-- Relançable : rien n'est modifié ni supprimé, seules les lignes absentes sont ajoutées.
-- Démarrer Prévisions une fois avant (Hibernate crée les tables), puis :
--   psql -U postgres -h localhost -d prevision_db -f seed.sql
SET client_encoding = 'UTF8';
BEGIN;

INSERT INTO cities (nom, pays, latitude, longitude, zone_id)
SELECT v.* FROM (VALUES
  ('Tunis',   'Tunisie', 36.80, 10.18, 'TUN'),
  ('Sfax',    'Tunisie', 34.74, 10.76, 'SFX'),
  ('Bizerte', 'Tunisie', 37.27,  9.87, 'BIZ'),
  ('Tozeur',  'Tunisie', 33.92,  8.13, 'TOZ'),
  ('Sousse',  'Tunisie', 35.83, 10.64, 'SOU'),
  ('Djerba',  'Tunisie', 33.81, 10.85, 'DJE')
) AS v(nom, pays, latitude, longitude, zone_id)
WHERE NOT EXISTS (SELECT 1 FROM cities c WHERE c.nom = v.nom);

INSERT INTO weather_conditions (code, libelle, icone)
SELECT v.* FROM (VALUES
  ('SUN', 'Ensoleillé', '☀️'), ('CLOUD', 'Nuageux', '⛅'), ('RAIN', 'Pluvieux', '🌧️'),
  ('FOG', 'Brouillard', '🌫️'), ('SNOW', 'Neige', '❄️'), ('STORM', 'Orage', '⛈️')
) AS v(code, libelle, icone)
WHERE NOT EXISTS (SELECT 1 FROM weather_conditions w WHERE w.code = v.code);

INSERT INTO forecast_models (nom, version, description)
SELECT v.* FROM (VALUES
  ('Open-Meteo',     'v1',  'Prévisions réelles importées toutes les heures'),
  ('OpenWeatherMap', '2.5', 'Second modèle à comparer (données fictives)')
) AS v(nom, version, description)
WHERE NOT EXISTS (SELECT 1 FROM forecast_models m WHERE m.nom = v.nom);

-- Les 24 heures passées, pour le modèle fictif : l'historique ne se mélange pas aux vraies prévisions à venir.
INSERT INTO forecasts (date_emission, date_cible, type_prevision, temperature, humidite, vitesse_vent,
                       pression, precipitation, city_id, model_id, condition_id)
SELECT h - interval '6 hours', h, 'HORAIRE',
       round((17 + (c.id_city % 4) + 4 * sin((extract(hour FROM h) - 9) * pi() / 12))::numeric, 1),
       55 + (extract(hour FROM h)::int * 7 + c.id_city) % 35,
       8 + (extract(hour FROM h)::int * 3 + c.id_city) % 25,
       1012 + extract(hour FROM h)::int % 8,
       CASE WHEN extract(hour FROM h)::int % 8 = 0 THEN 2.4 ELSE 0 END,
       c.id_city, m.id_model, w.id_condition
FROM cities c
CROSS JOIN generate_series(date_trunc('hour', localtimestamp) - interval '24 hours',
                           date_trunc('hour', localtimestamp) - interval '1 hour', interval '1 hour') AS h
JOIN forecast_models m ON m.id_model = (SELECT min(id_model) FROM forecast_models WHERE nom = 'OpenWeatherMap')
JOIN weather_conditions w ON w.id_condition = (
  SELECT min(id_condition) FROM weather_conditions
  WHERE code = CASE WHEN extract(hour FROM h)::int % 8 = 0 THEN 'RAIN'
                    WHEN extract(hour FROM h)::int % 3 = 0 THEN 'CLOUD' ELSE 'SUN' END)
WHERE c.nom IN ('Tunis', 'Sfax', 'Bizerte', 'Tozeur', 'Sousse', 'Djerba')
  AND NOT EXISTS (SELECT 1 FROM forecasts f WHERE f.city_id = c.id_city AND f.model_id = m.id_model);

INSERT INTO forecast_accuracy (date_evaluation, city_id, model_id, erreur_moyenne, taux_precision)
SELECT current_date - 1, c.id_city, m.id_model,
       CASE m.nom WHEN 'Open-Meteo' THEN 1.0 ELSE 1.8 END + (c.id_city % 4) * 0.1,
       CASE m.nom WHEN 'Open-Meteo' THEN 92 ELSE 84 END - (c.id_city % 4)
FROM cities c CROSS JOIN forecast_models m
WHERE c.nom IN ('Tunis', 'Sfax', 'Bizerte', 'Tozeur', 'Sousse', 'Djerba')
  AND m.nom IN ('Open-Meteo', 'OpenWeatherMap')
  AND NOT EXISTS (SELECT 1 FROM forecast_accuracy a WHERE a.city_id = c.id_city AND a.model_id = m.id_model);

INSERT INTO forecast_corrections (city_id, ecart_temperature)
SELECT c.id_city, v.ecart
FROM (VALUES ('Tunis', -0.6), ('Sfax', 0.4), ('Tozeur', 0.8)) AS v(nom, ecart)
JOIN cities c ON c.nom = v.nom
WHERE NOT EXISTS (SELECT 1 FROM forecast_corrections k WHERE k.city_id = c.id_city);

COMMIT;
