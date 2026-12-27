# API REST
Toutes les actions (sauf GET /api/csrf et POST /login) nécessitent une session. Les mutations nécessitent un jeton CSRF et le rôle admin.
| Méthode | Route | Fonction |
|---|---|---|
| GET | /api/csrf | Jeton |
| POST | /login | Authentification (form-urlencoded username/password) |
| POST | /logout | Déconnexion |
| GET | /api/session | Session et mode |
| GET | /api/summary | Compteurs |
| GET | /api/devices | Inventaire |
| POST | /api/devices | Créer |
| PUT | /api/devices/{id} | Modifier |
| DELETE | /api/devices/{id} | Supprimer |
| GET | /api/devices/{id}/metrics?limit=48 | Historique |
| POST | /api/collect | Collecte |
| GET | /api/incidents | Incidents |
| PATCH | /api/incidents/{id} | Prise en charge ou clôture |
| GET | /api/reports/incidents.csv | Export |

Exemple corps JSON ajout : {"name":"RTR-LAB","ip":"192.168.10.1","type":"Routeur","site":"Laboratoire","enabled":true}
Corps état incident : {"state":"ACK"} ou {"state":"RESOLVED"}.
