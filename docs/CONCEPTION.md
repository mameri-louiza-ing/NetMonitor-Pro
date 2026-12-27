# NetMonitor Pro — conception
## 1. Cahier des charges
Centraliser l'inventaire et les relevés de plusieurs sites; signaler les seuils dépassés; suivre les incidents; exporter l'historique. Le prototype privilégie une architecture modulaire et une interface francophone.
Acteurs : administrateur (CRUD, collecte, traitement), observateur (consultation et export).
Critères : authentification avant consultation, accès lecture seule pour viewer, IP unique, validation IPv4 canonique, seuils CPU ≥ 80 %, mémoire ≥ 85 %, latence ≥ 100 ms; valeur indisponible affichée « — »; événements critiques pour équipement injoignable. Ne pas confondre disponibilité estimée et SLA.
## 2. Architecture
```mermaid
flowchart LR
  U[Administrateur / observateur] --> R[React SPA]
  R -->|REST JSON, cookie session + CSRF| C[Java REST API]
  C --> S[Service de supervision]
  C --> DB[(H2 local / PostgreSQL)]
  S --> DB
  S -->|Mode démo| SIM[Générateur déterministe]
  S -->|Mode réel : réseau local autorisé| NET[Disponibilité / SNMP CPU]
```
Le navigateur interroge les API toutes les 5 s; collecte planifiée toutes les 30 s. Le mode démo ne contacte aucun équipement. Le mode réel ne collecte que les IP privées, loopback ou link-local déclarées.
## 3. Modèle conceptuel
```mermaid
erDiagram
 DEVICE ||--o{ METRIC : produit
 DEVICE ||--o{ INCIDENT : concerne
 DEVICE { bigint id PK
 string ip UK
 string name
 string type
 string site
 string status
 boolean enabled }
 METRIC { bigint id PK
 bigint deviceId
 datetime recordedAt
 double cpu
 double memory
 double traffic
 double latency }
 INCIDENT { bigint id PK
 bigint deviceId
 string type
 string severity
 string state
 datetime openedAt
 datetime closedAt }
```
La version autonome utilise des clés étrangères ON DELETE CASCADE; la variante Spring assure la suppression des relevés et incidents lors de la suppression d'un équipement dans la transaction applicative. Il ne s'agit pas d'un système d'archivage d'audit immuable.
## 4. Cas d'utilisation
- Consulter le tableau de bord, une série de relevés, l'inventaire et les incidents.
- Ajouter/modifier/supprimer un équipement; désactiver sa supervision.
- Lancer une collecte immédiate; traiter ou clôturer une alerte.
- Exporter les incidents au format CSV; imprimer le rapport en PDF via le navigateur.
## 5. Cycle des incidents
Le collecteur crée un incident ouvert si la condition est détectée et qu'aucun incident actif de ce type n'existe pour le même équipement. L'administrateur peut le prendre en charge puis le clôturer. La condition disparue clôture automatiquement un incident actif; une condition persistante peut ouvrir un nouvel incident après clôture manuelle.
## 6. Sécurité et limites
Sessions HTTP, mots de passe PBKDF2 (version autonome), CSRF, rôles ADMIN/VIEWER; pas de secret réel fourni. Le profil local écoute sur 127.0.0.1. Pour un environnement partagé : TLS, authentification institutionnelle, comptes individuels, limitation de débit, gestion de secrets, SNMPv3 et rétention des historiques restent à prévoir. La mesure de disponibilité Java peut être filtrée par le pare-feu. Le SNMPv2c en lecture seule ne doit être utilisé que dans un laboratoire isolé autorisé. Les mesures CPU (première entrée hrProcessorLoad) ne sont disponibles que si l'agent expose cette MIB; mémoire et trafic réels restent non mesurés.
