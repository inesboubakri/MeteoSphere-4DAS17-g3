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
SET ta1.jour = date('2026-12-27'), ta1.heure = time('10:00'), ta1.statut = 'PLANIFIEE'
MERGE (ta1)-[:FOR_STOP]->(stop1)
MERGE (ta1)-[:USES_ACTIVITY]->(a1)
MERGE (ta1)-[:RAIN_ALTERNATIVE]->(a2)

MERGE (p1:PackingItem {id: 'pack-tunisie-1'})
SET p1.objet = 'Lunettes de soleil', p1.categorie = 'PROTECTION_SOLAIRE',
    p1.raisonMeteo = 'Ensoleillement méditerranéen', p1.coche = false
MERGE (p1)-[:PACKED_FOR_TRIP]->(trip)
