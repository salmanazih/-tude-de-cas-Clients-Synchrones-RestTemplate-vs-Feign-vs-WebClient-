import http from 'k6/http';
import { check } from 'k6';

const BASE = __ENV.BASE || 'http://localhost:8090';
const TAILLE_KB = Number(__ENV.SIZE_KB || 1);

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

function graphql(query, variables, op) {
  return http.post(BASE + '/graphql',
    JSON.stringify({ query, variables }),
    { headers: { 'Content-Type': 'application/json' }, tags: { op } });
}

export default function () {
  const creation = graphql(
    'mutation($i: ReservationInput!){ createReservation(input:$i){ id } }',
    { i: { clientId: '1', chambreId: '1', dateDebut: '2026-08-01', dateFin: '2026-08-05', preferences: PREFS } },
    'create');
  check(creation, { 'create 2xx': (r) => r.status === 200 });
  const id = creation.json('data.createReservation.id');
  if (!id) return;

  const lecture = graphql('query($id: ID!){ reservation(id:$id){ id clientNom dateDebut } }', { id }, 'get');
  check(lecture, { 'get 2xx': (r) => r.status === 200 });

  const modification = graphql(
    'mutation($id: ID!, $i: ReservationInput!){ updateReservation(id:$id, input:$i){ id dateFin } }',
    { id, i: { dateDebut: '2026-08-02', dateFin: '2026-08-07', preferences: PREFS } },
    'update');
  check(modification, { 'update 2xx': (r) => r.status === 200 });

  const suppression = graphql('mutation($id: ID!){ deleteReservation(id:$id) }', { id }, 'delete');
  check(suppression, { 'delete 2xx': (r) => r.status === 200 });
}
