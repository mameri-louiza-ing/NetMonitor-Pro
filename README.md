# NetMonitor Pro
Application web de supervision réseau — projet de génie logiciel.
L'application propose un inventaire multi-sites, la mesure de disponibilité, des relevés de performance, la détection et le suivi d'incidents, un tableau de bord, des rôles utilisateurs et des rapports.

## Démarrage immédiat sous Windows
1. Décompresser le ZIP dans un dossier local (par exemple `C:\Projects\NetMonitor-Pro`).
2. Vérifier `java -version` : Java 21 minimum.
3. Double-cliquer sur **Lancer-NetMonitor.bat** (laisser la fenêtre ouverte).
4. Ouvrir **http://localhost:8080** dans le navigateur.
5. Connexion : **admin / NetMonitor-demo!2026**. Lecture seule : **viewer / Viewer-demo!2026**.
6. Arrêter avec Ctrl+C dans la console. La base H2 est sauvegardée dans `data/`.
Aucune installation de Node, Maven ou PostgreSQL n'est nécessaire pour ce lancement. Les binaires Java et React sont fournis. Ne pas exposer les identifiants de démonstration sur un réseau public.

## Architecture et choix technique
- **Version exécutable validée :** Java 21 (HTTP Server JDK), API REST, JDBC, H2 par défaut, pilote PostgreSQL inclus, SNMP4J, React 19 / Vite.
- **Variante Spring Boot :** le dossier `backend/` contient les sources Spring Boot, Spring Data JPA, Spring Security et les tests JUnit. Cette variante n'a pas pu être compilée ni testée dans l'environnement de livraison (résolution des dépendances Maven). Utiliser la version autonome pour la démonstration et les résultats de test.
- Le code React est partagé entre les deux variantes. Sa compilation est déjà incluse.
- La version autonome utilise des sessions, CSRF et PBKDF2-HMAC-SHA256; les données sont réellement persistées en base H2. La variante Spring utilise BCrypt.

## Modifier et reconstruire (équipe de développement)
Java 21 JDK, Node.js LTS et npm sont nécessaires. Ouvrir le dossier racine dans IntelliJ IDEA ou VS Code.
`scripts\rebuild.bat` sous Windows / `bash scripts/rebuild.sh` sous Linux ou macOS.
Le script reconstruit le frontend puis le JAR autonome. Sur le poste de développement, Internet est requis pour télécharger les dépendances npm.
Pour expérimenter la variante Spring Boot : ouvrir `backend/pom.xml` dans IntelliJ, télécharger les dépendances Maven, puis `mvn test` et `mvn spring-boot:run`. Il faudra vérifier cette variante avant utilisation.

## PostgreSQL (option)
Le profil autonome lit `DB_URL`, `DB_USER`, `DB_PASSWORD`; la base doit exister, les tables sont créées au démarrage. Exemple PowerShell :
```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/netmonitor"
$env:DB_USER="netmonitor"
$env:DB_PASSWORD="<mot-de-passe>"
.\Lancer-NetMonitor.bat
```
Docker : copier `.env.example` en `.env`, choisir des mots de passe distincts et forts, exécuter `docker compose up --build`. Le port est publié sur localhost. PostgreSQL et Docker sont configurés mais non testés lors de cette livraison.

## Mode démonstration et mode réel
Par défaut, huit équipements et 24 relevés par équipement sont insérés dans une base vide; les adresses 192.0.2.x sont réservées à la documentation et ne sont jamais interrogées en mode démo. Toutes les valeurs du tableau de bord démo sont **simulées**.
Collecte automatique toutes les 30 s; l'interface actualise les données toutes les 5 s par polling REST.
Mode réel : sur un laboratoire autorisé uniquement, définir les variables suivantes avant le lancement :
```powershell
$env:NETMONITOR_MODE="real"
$env:NETMONITOR_PASSWORD="<mot-de-passe-administrateur>"
$env:NETMONITOR_VIEWER_PASSWORD="<mot-de-passe-observateur>"
# Optionnel : communauté SNMPv2c lecture seule, réseau de laboratoire isolé
$env:NETMONITOR_SNMP_COMMUNITY="<communaute-laboratoire>"
.\Lancer-NetMonitor.bat
```
Le mode réel démarre une base H2 séparée; ajouter manuellement les IP privées/loopback/link-local autorisées. Les IP publiques ne sont pas interrogées. Pour PostgreSQL, utiliser une base distincte par mode. Java InetAddress.isReachable réalise un test de disponibilité qui peut être filtré. SNMP4J lit facultativement la première entrée hrProcessorLoad (si disponible). Mémoire et trafic sont indisponibles en mode réel et affichés « — ». Pas de mesure SNMP sur équipement réel vérifiée lors de cette livraison. Les alertes s'affichent dans le logiciel, sans envoi de mail/SMS.

## Documentation et preuves
- `docs/CONCEPTION.md` : cahier des charges, diagrammes Mermaid, règles de gestion.
- `docs/API.md` : documentation des routes.
- `docs/RESULTATS_TESTS.txt` : compte rendu des tests exécutés.
- `docs/captures/` : captures réalisées à partir de la version autonome sur données demo.
- `scripts/test_e2e.py` : test API et navigateur reproductible (Python 3, Playwright, Chromium). Utiliser une instance de test fraîche, car il crée/modifie/supprime des équipements et traite des incidents. Adapter CHROMIUM si besoin.
- `database/schema.sql` : schéma PostgreSQL de référence.
- Ne pas présenter les relevés simulés comme des mesures d'équipements réels.
