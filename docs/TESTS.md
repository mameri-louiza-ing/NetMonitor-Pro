# Plan de validation
Le compte rendu RESULTATS_TESTS.txt provient du script scripts/test_e2e.py, exécuté contre le JAR autonome sur Java 21, H2, et Chromium 131. Les captures PNG sont de vraies captures du navigateur pendant ce test, et 07_rapport_demo.pdf est l'impression du rapport. La capture 08 rend le compte rendu réellement produit lisible.
## Périmètre
- Authentification, mot de passe erroné, autorisation lecture seule, CSRF, déconnexion.
- CRUD équipements, validation ultérieure, unicité IP, historique, collecte.
- Cycle de vie des incidents, export CSV, usage du frontend, rapport PDF.
- Les données utilisées sont simulées; les tests n'établissent pas le bon fonctionnement sur matériel réseau réel, sous Windows, avec PostgreSQL ou Docker, ni la sécurité d'une mise en production.
## Reproduction
Dans un répertoire propre, démarrer le JAR en mode demo (voir README). Installer Python 3 et Playwright, indiquer le chemin de Chromium via CHROMIUM, puis exécuter python scripts/test_e2e.py. Arrêter l'instance de test ensuite.
