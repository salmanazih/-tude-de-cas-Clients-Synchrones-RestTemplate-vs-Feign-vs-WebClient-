import http from 'k6/http';
import { check } from 'k6';

const BASE = __ENV.BASE || 'http://localhost:8090';
const TAILLE_KB = Number(__ENV.SIZE_KB || 1);

// Genere un champ "preferences" de la taille demandee (1 / 10 / 100 KB)
function preferences(tailleOctets) {
  const motif = 'Preferences de sejour : chambre calme, etage eleve. ';
  return motif.repeat(Math.ceil(tailleOctets / motif.length)).slice(0, tailleOctets);
}

const PREFS = preferences(TAILLE_KB * 1024);

export const options = {
  scenarios: {
    charge: {
      executor: 'constant-vus',
      vus: Number(__ENV.VUS || 10),
      duration: __ENV.DURATION || '20s',
      gracefulStop: '5s',
    },
  },
  summaryTrendStats: ['avg', 'min', 'med', 'p(90)', 'p(95)', 'p(99)', 'max'],
  thresholds: {},
  noConnectionReuse: false,
};

export default function () {
  // Cycle complet CRUD : les 4 operations demandees par le sujet.
  const corps = JSON.stringify({
    clientId: 1,
    chambreId: 1,
    dateDebut: '2026-08-01',
    dateFin: '2026-08-05',
    preferences: PREFS,
  });

  const entetes = { 'Content-Type': 'application/json' };

  const creation = http.post(BASE + '/api/v1/reservations', corps, { headers: entetes, tags: { op: 'create' } });
  check(creation, { 'create 2xx': (r) => r.status === 201 || r.status === 200 });
  if (creation.status !== 201 && creation.status !== 200) return;

  const id = creation.json('id');
  const lecture = http.get(BASE + '/api/v1/reservations/' + id, { tags: { op: 'get' } });
  check(lecture, { 'get 2xx': (r) => r.status === 200 });

  const modification = http.put(BASE + '/api/v1/reservations/' + id, JSON.stringify({
    dateDebut: '2026-08-02', dateFin: '2026-08-07', preferences: PREFS
  }), { headers: entetes, tags: { op: 'update' } });
  check(modification, { 'update 2xx': (r) => r.status === 200 });

  const suppression = http.del(BASE + '/api/v1/reservations/' + id, null, { tags: { op: 'delete' } });
  check(suppression, { 'delete 2xx': (r) => r.status === 204 || r.status === 200 });
}
