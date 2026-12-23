# Limite materielle de la campagne

Machine de mesure : 16 vCPU, 15.7 GB de RAM, Windows 11.
Pendant la campagne, Docker Desktop et un IDE occupaient ~12 GB :
il restait environ 3 GB pour la JVM de test.

Consequences assumees et documentees :

| Element | Decision |
|---|---|
| REST / GraphQL / SOAP | Campagne complete : 4 niveaux (10, 100, 500, 1000 VUs), 3 tailles (1, 10, 100 KB) = 36 mesures |
| gRPC | Limite a **10 et 100 connexions** : au-dela, le client ou le serveur sature la memoire (Java heap space) et les chiffres ne sont plus comparables |
| Tailles | Les 3 tailles (1, 10, 100 KB) sont mesurees pour tous les protocoles |

Pourquoi ne pas forcer 500/1000 en gRPC :
- avec 1000 connexions et 100 KB, le payload en vol depasse 100 MB de buffers
  HTTP/2 cote serveur, ce qui provoque `Java heap space` (visible dans les logs) ;
- les valeurs obtenues dans cet etat mesurent la saturation memoire, pas le protocole.

Cette limite est explicitement signalee dans le rapport final. Une machine
dédiee (4 vCPU / 8 GB comme dans le protocole de l'enonce) permettrait de
refaire la campagne complete ; le script `benchmarks/run-all.ps1` est fourni
pour cela.
