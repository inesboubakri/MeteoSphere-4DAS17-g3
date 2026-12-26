MERGE (tunis:Destination {id: 'dest-tunis'})
SET tunis.nom = 'Tunis', tunis.pays = 'Tunisie', tunis.latitude = 36.8065, tunis.longitude = 10.1815,
    tunis.type = 'VILLE', tunis.description = 'Capitale historique entre mer et médina'

MERGE (djerba:Destination {id: 'dest-djerba'})
SET djerba.nom = 'Djerba', djerba.pays = 'Tunisie', djerba.latitude = 33.8076, djerba.longitude = 10.8451,
    djerba.type = 'PLAGE', djerba.description = 'Île méditerranéenne ensoleillée idéale au printemps'

MERGE (tozeur:Destination {id: 'dest-tozeur'})
SET tozeur.nom = 'Tozeur', tozeur.pays = 'Tunisie', tozeur.latitude = 33.9197, tozeur.longitude = 8.1335,
    tozeur.type = 'DESERT', tozeur.description = 'Oasis saharienne et porte du désert'

MERGE (c1:DestinationClimate {id: 'clim-tunis-12'})
SET c1.mois = 12, c1.temperatureMoyenne = 13.0, c1.pluieMoyenne = 48.0, c1.ensoleillement = 5.2, c1.scoreSaison = 6.5
MERGE (c1)-[:CLIMATE_FOR]->(tunis)

MERGE (c2:DestinationClimate {id: 'clim-djerba-5'})
SET c2.mois = 5, c2.temperatureMoyenne = 23.5, c2.pluieMoyenne = 6.0, c2.ensoleillement = 10.1, c2.scoreSaison = 9.5
MERGE (c2)-[:CLIMATE_FOR]->(djerba)

MERGE (c3:DestinationClimate {id: 'clim-djerba-1'})
SET c3.mois = 1, c3.temperatureMoyenne = 13.5, c3.pluieMoyenne = 25.0, c3.ensoleillement = 6.4, c3.scoreSaison = 6.2
MERGE (c3)-[:CLIMATE_FOR]->(djerba)

MERGE (a1:Activity {id: 'act-medina'})
SET a1.nom = 'Visite de la Médina de Tunis', a1.type = 'EXTERIEUR',
    a1.temperatureMinIdeale = 12.0, a1.temperatureMaxIdeale = 30.0, a1.ventMax = 35.0, a1.pluieMax = 3.0,
    a1.description = 'Balade dans les souks et monuments classés UNESCO'

MERGE (a2:Activity {id: 'act-bardo'})
SET a2.nom = 'Musée National du Bardo', a2.type = 'INTERIEUR',
    a2.temperatureMinIdeale = 0.0, a2.temperatureMaxIdeale = 45.0, a2.ventMax = 100.0, a2.pluieMax = 100.0,
    a2.description = 'Alternative culturelle couverte en cas de pluie'

MERGE (a3:Activity {id: 'act-plage'})
SET a3.nom = 'Baignade et sports nautiques', a3.type = 'EXTERIEUR',
    a3.temperatureMinIdeale = 22.0, a3.temperatureMaxIdeale = 36.0, a3.ventMax = 30.0, a3.pluieMax = 1.0,
    a3.description = 'Activité balnéaire sur les plages de Djerba'

MERGE (trip:Trip {id: 'trip-tunisie-1'})
SET trip.userId = '2', trip.titre = 'Découverte de la Tunisie',
    trip.dateDebut = date('2026-12-26'), trip.dateFin = date('2026-12-30'),
    trip.statut = 'PLANIFIE', trip.nbVoyageurs = 2, trip.scoreMeteo = 80.0

MERGE (stop1:TripStop {id: 'stop-tunisie-1'})
SET stop1.arrivee = date('2026-12-26'), stop1.depart = date('2026-12-28'), stop1.ordre = 1
MERGE (stop1)-[:BELONGS_TO_TRIP]->(trip)
MERGE (stop1)-[:AT_DESTINATION]->(tunis)

MERGE (ta1:TripActivity {id: 'ta-tunisie-1'})
SET ta1.jour = date('2026-12-27'), ta1.heure = localtime('10:00'), ta1.statut = 'PLANIFIEE'
MERGE (ta1)-[:FOR_STOP]->(stop1)
MERGE (ta1)-[:USES_ACTIVITY]->(a1)
MERGE (ta1)-[:RAIN_ALTERNATIVE]->(a2)

MERGE (p1:PackingItem {id: 'pack-tunisie-1'})
SET p1.objet = 'Lunettes de soleil', p1.categorie = 'PROTECTION_SOLAIRE',
    p1.raisonMeteo = 'Ensoleillement méditerranéen', p1.coche = false
MERGE (p1)-[:PACKED_FOR_TRIP]->(trip);

// ===================== Plus de données fictives (relançable sans doublon) =====================

UNWIND [
  ['bizerte', 'Bizerte', 37.27, 9.87, 'PLAGE', 'Vieux port et plages du nord'],
  ['sfax', 'Sfax', 34.74, 10.76, 'VILLE', 'Médina vivante et cuisine de la mer'],
  ['sousse', 'Sousse', 35.83, 10.64, 'PLAGE', 'Perle du Sahel, entre plage et médina'],
  ['douz', 'Douz', 33.45, 9.02, 'DESERT', 'La porte du Sahara'],
  ['ain-draham', 'Aïn Draham', 36.78, 8.69, 'MONTAGNE', 'Forêts de chênes et air frais'],
  ['tabarka', 'Tabarka', 36.95, 8.76, 'PLAGE', 'Côte rocheuse, corail et plongée'],
  ['sidi-bou-said', 'Sidi Bou Saïd', 36.87, 10.34, 'VILLE', 'Village bleu et blanc face à la mer']
] AS l
MERGE (d:Destination {id: 'dest-' + l[0]})
SET d.nom = l[1], d.pays = 'Tunisie', d.latitude = l[2], d.longitude = l[3], d.type = l[4], d.description = l[5];

// Climat de janvier, avril, juillet et octobre selon le type : mois, température, pluie, soleil, score sur 10
UNWIND [
  ['VILLE', [[1, 12.0, 60.0, 5.0, 6.0], [4, 17.5, 38.0, 8.0, 8.8], [7, 28.5, 3.0, 11.5, 7.0], [10, 21.5, 55.0, 7.0, 8.0]]],
  ['PLAGE', [[1, 12.5, 55.0, 5.5, 5.0], [4, 17.0, 32.0, 8.2, 7.5], [7, 27.5, 2.0, 12.0, 9.6], [10, 22.0, 50.0, 7.0, 7.8]]],
  ['DESERT', [[1, 11.5, 9.0, 7.5, 8.5], [4, 21.5, 11.0, 9.5, 9.0], [7, 34.0, 1.0, 12.0, 3.5], [10, 24.0, 9.0, 8.5, 9.4]]],
  ['MONTAGNE', [[1, 6.5, 190.0, 4.0, 5.5], [4, 13.0, 110.0, 7.0, 8.6], [7, 25.0, 8.0, 11.5, 8.8], [10, 17.0, 120.0, 6.0, 7.2]]]
] AS t
MATCH (d:Destination {type: t[0]})
UNWIND t[1] AS m
MERGE (c:DestinationClimate {id: 'clim-' + substring(d.id, 5) + '-' + toString(m[0])})
SET c.mois = m[0], c.temperatureMoyenne = m[1], c.pluieMoyenne = m[2], c.ensoleillement = m[3], c.scoreSaison = m[4]
MERGE (c)-[:CLIMATE_FOR]->(d);

UNWIND [
  ['dromadaire', 'Balade à dos de dromadaire', 'EXTERIEUR', 12.0, 30.0, 30.0, 1.0, 'Coucher de soleil sur les dunes'],
  ['randonnee', 'Randonnée en forêt', 'EXTERIEUR', 8.0, 26.0, 35.0, 2.0, 'Sentiers entre chênes et cascades'],
  ['plongee', 'Plongée', 'EXTERIEUR', 20.0, 34.0, 20.0, 1.0, 'Récifs et grottes sous-marines'],
  ['port', 'Promenade au vieux port', 'EXTERIEUR', 10.0, 32.0, 35.0, 3.0, 'Quais, barques et cafés'],
  ['hammam', 'Hammam traditionnel', 'INTERIEUR', 0.0, 45.0, 100.0, 100.0, 'Détente au chaud, idéal par mauvais temps'],
  ['musee', 'Visite du musée local', 'INTERIEUR', 0.0, 45.0, 100.0, 100.0, 'Histoire et traditions de la région']
] AS l
MERGE (a:Activity {id: 'act-' + l[0]})
SET a.nom = l[1], a.type = l[2], a.temperatureMinIdeale = l[3], a.temperatureMaxIdeale = l[4],
    a.ventMax = l[5], a.pluieMax = l[6], a.description = l[7];

// Voyages : userId 2 = amine, 1 = ahmed. Sans score : cliquer sur « Évaluer la météo »
UNWIND [
  ['desert', '2', 'Hiver au désert', '2026-12-27', '2027-01-02', 'PLANIFIE', 3, null],
  ['sousse', '2', 'Week-end à Sousse', '2026-12-28', '2026-12-30', 'PLANIFIE', 2, null],
  ['foret', '2', 'Printemps à Aïn Draham', '2027-04-09', '2027-04-12', 'BROUILLON', 4, null],
  ['ete', '2', 'Été à Djerba', '2026-08-03', '2026-08-09', 'TERMINE', 5, 91.0],
  ['sfax', '1', 'Mission à Sfax', '2026-12-28', '2026-12-29', 'PLANIFIE', 1, null],
  ['bizerte', '1', 'Réveillon à Bizerte', '2026-12-30', '2027-01-01', 'PLANIFIE', 2, null]
] AS l
MERGE (t:Trip {id: 'trip-' + l[0]})
SET t.userId = l[1], t.titre = l[2], t.dateDebut = date(l[3]), t.dateFin = date(l[4]),
    t.statut = l[5], t.nbVoyageurs = l[6], t.scoreMeteo = l[7];

UNWIND [
  ['desert-1', 'desert', 'tozeur', '2026-12-27', '2026-12-30', 1],
  ['desert-2', 'desert', 'djerba', '2026-12-30', '2027-01-02', 2],
  ['sousse-1', 'sousse', 'sousse', '2026-12-28', '2026-12-30', 1],
  ['foret-1', 'foret', 'ain-draham', '2027-04-09', '2027-04-12', 1],
  ['ete-1', 'ete', 'djerba', '2026-08-03', '2026-08-09', 1],
  ['sfax-1', 'sfax', 'sfax', '2026-12-28', '2026-12-29', 1],
  ['bizerte-1', 'bizerte', 'bizerte', '2026-12-30', '2027-01-01', 1]
] AS l
MATCH (t:Trip {id: 'trip-' + l[1]}), (d:Destination {id: 'dest-' + l[2]})
MERGE (s:TripStop {id: 'stop-' + l[0]})
SET s.arrivee = date(l[3]), s.depart = date(l[4]), s.ordre = l[5]
MERGE (s)-[:BELONGS_TO_TRIP]->(t)
MERGE (s)-[:AT_DESTINATION]->(d);

UNWIND [
  ['desert-1', 'desert-1', 'dromadaire', 'musee', '2026-12-28', '16:00', 'CONFIRMEE'],
  ['desert-2', 'desert-1', 'hammam', null, '2026-12-29', '18:00', 'PLANIFIEE'],
  ['desert-3', 'desert-2', 'port', 'hammam', '2026-12-31', '10:30', 'PLANIFIEE'],
  ['sousse-1', 'sousse-1', 'port', 'musee', '2026-12-29', '11:00', 'PLANIFIEE'],
  ['foret-1', 'foret-1', 'randonnee', 'hammam', '2027-04-10', '09:00', 'PLANIFIEE'],
  ['ete-1', 'ete-1', 'plongee', 'musee', '2026-08-05', '08:30', 'CONFIRMEE'],
  ['sfax-1', 'sfax-1', 'musee', null, '2026-12-28', '15:00', 'PLANIFIEE'],
  ['bizerte-1', 'bizerte-1', 'port', 'hammam', '2026-12-31', '17:00', 'PLANIFIEE']
] AS l
MATCH (s:TripStop {id: 'stop-' + l[1]}), (a:Activity {id: 'act-' + l[2]})
OPTIONAL MATCH (b:Activity {id: 'act-' + l[3]})
MERGE (ta:TripActivity {id: 'ta-' + l[0]})
SET ta.jour = date(l[4]), ta.heure = localtime(l[5]), ta.statut = l[6]
MERGE (ta)-[:FOR_STOP]->(s)
MERGE (ta)-[:USES_ACTIVITY]->(a)
FOREACH (plan IN CASE WHEN b IS NULL THEN [] ELSE [b] END | MERGE (ta)-[:RAIN_ALTERNATIVE]->(plan));

UNWIND [
  ['desert-1', 'desert', 'Gourde isotherme', 'SANTE', 'Air très sec', false],
  ['desert-2', 'desert', 'Veste chaude', 'VETEMENTS', 'Nuits froides au désert', true],
  ['sousse-1', 'sousse', 'Coupe-vent', 'VETEMENTS', 'Vent en bord de mer', false],
  ['foret-1', 'foret', 'Chaussures de randonnée', 'VETEMENTS', 'Sentiers humides', false],
  ['ete-1', 'ete', 'Crème solaire', 'PROTECTION_SOLAIRE', 'Fort ensoleillement', true]
] AS l
MATCH (t:Trip {id: 'trip-' + l[1]})
MERGE (p:PackingItem {id: 'pack-' + l[0]})
SET p.objet = l[2], p.categorie = l[3], p.raisonMeteo = l[4], p.coche = l[5]
MERGE (p)-[:PACKED_FOR_TRIP]->(t);
