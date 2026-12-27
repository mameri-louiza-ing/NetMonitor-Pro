\# NetMonitor Pro



\*\*Plateforme web de supervision des infrastructures réseau et de gestion des incidents\*\*



Java 21 · React · API REST · JDBC · H2 · PostgreSQL (option) · SNMP4J



\## 1. Présentation du projet



NetMonitor Pro est une application web de supervision réseau multi-sites conçue pour centraliser l'inventaire des équipements, visualiser leurs performances et détecter les anomalies de fonctionnement.



Ce projet s'inscrit à l'intersection du \*\*génie logiciel et des réseaux informatiques\*\*. Il met en pratique la conception d'une architecture applicative, le développement d'une API REST, la persistance des données, la sécurité des accès, les tests et la visualisation d'indicateurs réseau.



\## 2. Objectifs



\- Centraliser la gestion des équipements réseau répartis sur plusieurs sites.

\- Suivre la disponibilité et l'évolution des performances des équipements.

\- Détecter les dépassements de seuil et faciliter le traitement des incidents.

\- Fournir une interface de supervision intuitive et des rapports exploitables.

\- Mettre en œuvre une architecture logicielle modulaire, documentée et testable.



\## 3. Fonctionnalités principales



| Module | Fonctionnalités |

|---|---|

| Tableau de bord | Indicateurs de disponibilité, état du parc, incidents actifs et graphiques d'évolution |

| Gestion des équipements | Ajout, modification, suppression, recherche et filtrage des routeurs, commutateurs, serveurs et points d'accès |

| Supervision | Collecte planifiée, historique des mesures CPU, mémoire, trafic et latence en mode démonstration |

| Gestion des incidents | Détection automatique, classification, prise en charge et clôture des incidents |

| Authentification | Gestion des sessions, protection CSRF, rôles administrateur et observateur |

| Rapports | Export CSV des incidents et impression d'un rapport de supervision en PDF |



En mode démonstration, l'application génère les mesures de performance de manière autonome. Les données sont collectées toutes les 30 secondes et l'interface les actualise toutes les 5 secondes.



\## 4. Technologies utilisées



| Couche | Technologies |

|---|---|

| Frontend | React 19, Vite, JavaScript, CSS, Lucide React |

| Backend validé | Java 21, HTTP Server du JDK, API REST |

| Accès aux données | JDBC |

| Base de données | H2 embarquée (testée), PostgreSQL (configuration optionnelle) |

| Supervision réseau | Java InetAddress, SNMP4J (mode réel expérimental) |

| Sécurité | Sessions HTTP, PBKDF2-HMAC-SHA256, contrôle d'accès et CSRF |

| Tests | Python, Playwright, Chromium, vérifications HTTP et navigateur |

| Déploiement | JAR autonome, scripts Windows/Linux, configuration Docker Compose |



Une variante du backend basée sur \*\*Spring Boot, Spring Data JPA et Spring Security\*\* est également disponible dans le dossier `backend/`. Sa compilation et ses tests JUnit restent à vérifier. La version autonome est celle utilisée pour la démonstration et les résultats présentés ici.



\## 5. Architecture logicielle



L'application repose sur une séparation entre l'interface utilisateur, les services applicatifs, la collecte des métriques et la couche de persistance.



```mermaid

flowchart TD

&#x20;   U\["Administrateur / Observateur"] --> F\["Frontend React"]

&#x20;   F <-->|"API REST - JSON"| A\["Backend Java 21"]

&#x20;   A --> M\["Gestion des équipements"]

&#x20;   A --> C\["Service de collecte"]

&#x20;   A --> I\["Gestion des incidents"]

&#x20;   A --> R\["Rapports et exports"]

&#x20;   M --> B\[("Base de données H2 / PostgreSQL")]

&#x20;   C --> B

&#x20;   I --> B

&#x20;   R --> B

&#x20;   C --> D\["Générateur de données - mode démo"]

&#x20;   C --> N\["Équipements réseau autorisés - mode réel"]

```



\### Organisation du dépôt



```text

NetMonitor-Pro/

├── backend/                  # Variante Spring Boot

├── frontend/                 # Interface React

├── portable/                 # Backend Java autonome, dépendances et JAR

├── database/                 # Schéma SQL

├── docs/                     # Conception, API, tests et captures

│   └── captures/

├── scripts/                  # Reconstruction et tests

├── Dockerfile

├── docker-compose.yml

├── Lancer-NetMonitor.bat

└── README.md

```



\*\*Documentation technique :\*\* \[Conception et règles de gestion](docs/CONCEPTION.md) · \[API REST](docs/API.md) · \[Schéma de la base de données](database/schema.sql)



\## 6. Captures d'écran de l'application



\### Tableau de bord



Visualisation de la disponibilité des équipements, des indicateurs de supervision et de l'historique des performances.



!\[Tableau de bord NetMonitor Pro](docs/captures/02\_tableau\_de\_bord.png)



\### Authentification



Interface de connexion sécurisée avec distinction des rôles administrateur et observateur.



!\[Écran de connexion](docs/captures/01\_connexion.png)



\### Gestion des équipements



Inventaire centralisé des équipements, état de disponibilité, recherche et opérations de gestion.



!\[Inventaire des équipements](docs/captures/04\_equipements.png)



\### Ajout d'un équipement



Formulaire de configuration et d'activation de la supervision.



!\[Formulaire d'ajout](docs/captures/03\_formulaire\_ajout.png)



\### Gestion des incidents



Suivi des alertes, de leur gravité et de leur état de traitement.



!\[Gestion des incidents](docs/captures/05\_incidents.png)



\### Rapports de supervision



Synthèse des indicateurs, export CSV et impression en PDF.



!\[Rapport de supervision](docs/captures/06\_rapport.png)



\[Consulter un exemple de rapport PDF](docs/captures/07\_rapport\_demo.pdf)



\## 7. Résultats des tests



\*\*22 vérifications réussies\*\* sur la version autonome Java 21, React et H2, en mode démonstration.



| Domaine testé | Vérifications |

|---|---|

| Authentification et sécurité | Connexion, refus des identifiants invalides, contrôle des rôles, CSRF et déconnexion |

| Gestion des équipements | Ajout, modification, suppression, validation IPv4 et refus des adresses dupliquées |

| Supervision | Collecte, historique, indicateurs et alertes |

| Incidents et rapports | Prise en charge, clôture, export CSV et rapport PDF |

| Interface web | Navigation, opérations de gestion et absence d'exception JavaScript détectée |



!\[Résultats des tests exécutés](docs/captures/08\_resultats\_tests.png)



\- \[Compte rendu des tests](docs/RESULTATS\_TESTS.txt)

\- \[Plan de validation](docs/TESTS.md)

\- \[Script de tests reproductibles](scripts/test\_e2e.py)



Les mesures présentées sont simulées. Ces tests ne constituent pas une validation de la variante Spring Boot, de PostgreSQL, de Docker ou de la collecte sur des équipements réseau réels.



\## 8. Installation et exécution



\### Prérequis



\- Java 21 ou supérieur.

\- Un navigateur web.



La version autonome contient le JAR et les bibliothèques nécessaires. Il n'est pas nécessaire d'installer Maven, Node.js ou PostgreSQL pour lancer la démonstration.



\### Cloner le dépôt



```bash

git clone https://github.com/mameri-louiza-ing/NetMonitor-Pro.git

cd NetMonitor-Pro

```



\### Démarrage sous Windows



Double-cliquer sur `Lancer-NetMonitor.bat`, ou exécuter dans PowerShell :



```powershell

.\\Lancer-NetMonitor.bat

```



Puis ouvrir \[http://localhost:8080](http://localhost:8080).



\### Démarrage sous Linux ou macOS



```bash

bash scripts/run.sh

```



\### Accès à la démonstration locale



| Rôle | Nom d'utilisateur | Mot de passe de démonstration |

|---|---|---|

| Administrateur | `admin` | `NetMonitor-demo!2026` |

| Observateur | `viewer` | `Viewer-demo!2026` |



Ces identifiants sont réservés au mode de démonstration local. Ne pas les utiliser pour un déploiement public. La base de données H2 est stockée dans le dossier local `data/`, exclu du dépôt Git.



<details>

<summary>Reconstruire le projet à partir du code source</summary>



Installer le JDK 21 et Node.js LTS avec npm, puis exécuter :



```powershell

.\\scripts\\rebuild.bat

```



Ou sous Linux/macOS :



```bash

bash scripts/rebuild.sh

```



Les scripts reconstruisent le frontend et le JAR autonome. La variante Spring Boot peut être ouverte séparément dans IntelliJ IDEA via `backend/pom.xml` et nécessite une validation supplémentaire avec Maven.



</details>



<details>

<summary>Configurer PostgreSQL et Docker</summary>



Créer une base PostgreSQL `netmonitor`, puis configurer les variables d'environnement :



```powershell

$env:DB\_URL="jdbc:postgresql://localhost:5432/netmonitor"

$env:DB\_USER="netmonitor"

$env:DB\_PASSWORD="<mot-de-passe>"

.\\Lancer-NetMonitor.bat

```



Pour Docker Compose, copier `.env.example` en `.env`, choisir des mots de passe forts et distincts, puis exécuter :



```bash

docker compose up --build

```



Ces configurations sont fournies mais n'ont pas été testées lors de la validation présentée dans ce dépôt.



</details>



<details>

<summary>Mode réel et limites de la supervision</summary>



Le mode réel est expérimental et doit être utilisé uniquement sur des équipements de laboratoire dont la supervision est autorisée. Avant le lancement, définir `NETMONITOR\_MODE=real` et changer les deux mots de passe via les variables `NETMONITOR\_PASSWORD` et `NETMONITOR\_VIEWER\_PASSWORD`.



Le test de disponibilité repose sur Java InetAddress. La récupération du CPU avec SNMP4J est facultative et dépend de l'agent SNMP. La mémoire et le trafic ne sont pas mesurés en mode réel dans cette version. Aucune validation sur du matériel réseau réel n'est revendiquée.



</details>



\---



\*\*NetMonitor Pro\*\* — Projet de génie logiciel appliqué à la supervision des réseaux informatiques.









