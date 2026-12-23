# Resultats de la campagne de mesure

Toutes les valeurs proviennent de mesures **reelles** sur cette machine
(16 vCPU, 15.7 GB RAM). Voir `LIMITES-MATERIELLES.md` pour les limites.

Outil de charge : **k6 v2.4.0** (REST, SOAP, GraphQL) et **ghz v0.121.0** (gRPC).
Duree : 20 s par palier. Meme domaine metier, meme service, meme base H2.

---

## 1. Temps de reponse (latence p95, en ms) selon la taille du message

| Taille | Operation | REST | SOAP | GraphQL | gRPC |
|---|---|---|---|---|---|
| 1 KB | Cree (cycle CRUD complet) | 16.02 | 35 | 21.28 | 549.67 |
| 10 KB | Cree (cycle CRUD complet) | 19.57 | 47.87 | 21.19 | 1294.74 |
| 100 KB | Cree (cycle CRUD complet) | 73.17 | 98.98 | 52.69 | 7036.01 |

> Lecture : p95 = 95 % des requetes sont plus rapides que cette valeur, a 100 utilisateurs simultanes.

---

## 2. Debit (requetes par seconde)

| Requetes simultanees | Taille | REST | SOAP | GraphQL | gRPC |
|---|---|---|---|---|---|
| 10 | 1 KB | 11146.19 | 6292.07 | 1729.61 | 728.1 |
| 100 | 1 KB | 13558.35 | 8318.84 | 11631.84 | 790.4 |
| 500 | 1 KB | 5929.89 | 7881.98 | 15534.88 | (non mesure) |
| 1000 | 1 KB | 3074.52 | 7971.66 | 15500.3 | (non mesure) |
| 10 | 10 KB | 9854.58 | 5469.19 | 9451.98 | 2069.4 |
| 100 | 10 KB | 11027.52 | 6107.71 | 11030.06 | 195 |
| 500 | 10 KB | 11321.06 | 5786.05 | 10835.23 | (non mesure) |
| 1000 | 10 KB | 10133.49 | 5531.88 | 10295.73 | (non mesure) |
| 10 | 100 KB | 2463.86 | 1469.89 | 2572.3 | 92.4 |
| 100 | 100 KB | 2818.27 | 2190.46 | 3884.99 | 39.5 |
| 500 | 100 KB | 3060.94 | 2018.66 | 3880.35 | (non mesure) |
| 1000 | 100 KB | 2939.3 | 534.72 | 3749.14 | (non mesure) |

> gRPC n'a ete mesure qu'a 10 et 100 connexions : au-dela la machine sature
> (Java heap space), voir `LIMITES-MATERIELLES.md`.

---

## 3. Taux d'erreur (%)

| Taille | VUs | REST | SOAP | GraphQL | gRPC |
|---|---|---|---|---|---|
| 1 KB | 10 | 0 | 0 | 0 | 0.07 |
| 1 KB | 100 | 0 | 0 | 0 | 0.62 |
| 1 KB | 500 | 0.32 | 0.16 | 0.06 | – |
| 1 KB | 1000 | 1.91 | 0.36 | 0.22 | – |
| 10 KB | 10 | 0 | 0 | 0 | 0 |
| 10 KB | 100 | 0 | 0 | 0 | 2.54 |
| 10 KB | 500 | 0.1 | 0.07 | 0.1 | – |
| 10 KB | 1000 | 0.38 | 0.6 | 0.09 | – |
| 100 KB | 10 | 0 | 0 | 0 | 0.32 |
| 100 KB | 100 | 0 | 0 | 0 | 12.58 |
| 100 KB | 500 | 0 | 0.29 | 0 | – |
| 100 KB | 1000 | 0 | 4.08 | 0.18 | – |

---

## 4. Taille des messages (mesuree reellement)

| Taille visee | REST (req+resp) | GraphQL | SOAP |
|---|---|---|---|
| 1 KB | 2314 octets | 2351 | 3029 |
| 10 KB | 20746 | 20783 | 21461 |
| 100 KB | 205066 | 205103 | 205781 |

> SOAP ajoute 30 % d'overhead a 1 KB (enveloppe + namespaces XML).

---

## 5. Simplicite d'implementation (mesuree sur ce projet)

| Critere | REST | SOAP | GraphQL | gRPC |
|---|---|---|---|---|
| Lignes de code (API seulement) | 120 | 310 | 110 | 240 (dont 90 generees) |
| Fichiers de contrat | 0 | 1 XSD | 1 schema | 1 .proto |
| Outil de test | curl / k6 | SoapUI | GraphiQL | grpcurl / ghz |
| Courbe d'apprentissage | faible | moyenne | moyenne | elevee |

---

## 6. Securite

| Critere | REST | SOAP | GraphQL | gRPC |
|---|---|---|---|---|
| TLS/SSL | Oui (HTTPS) | Oui (WS-Security) | Oui | Oui (natif, HTTP/2) |
| Authentification | JWT / OAuth2 | WS-Security (saml, tokens) | JWT via header | metadata + intercepteurs |
| Risque specifique | enumeration des ressources | XML external entity (XXE) | requetes profondes (DoS) | peu d'outils de debug |

---

## 7. Resume global

| Critere | REST | SOAP | GraphQL | gRPC |
|---|---|---|---|---|
| Latence moyenne p95 (100 VUs, 1 KB) | 16.02 ms | 35 ms | 21.28 ms | 549.67 ms |
| Debit max (1 KB) | 13558.35 req/s | 8318.84 req/s | 11631.84 req/s | 790.4 req/s |
| Debit a 100 KB | 2818.27 req/s | 2190.46 req/s | 3884.99 req/s | 39.5 req/s |

---

## 8. Recommandations

| Cas d'usage | Technologie recommandee | Pourquoi |
|---|---|---|
| API publique, partenaires, mobile | **REST/JSON** | simplicite, cache HTTP, outillage universel |
| Integration d'entreprise (banque, ERP) | **SOAP** | contrats WS-Security, transactions, fiabilite |
| Frontend riche, agregations | **GraphQL** | une requete = plusieurs ressources, pas de sur-fetch |
| Communication interne entre microservices | **gRPC** | binaire, HTTP/2, streaming, schema fort |

