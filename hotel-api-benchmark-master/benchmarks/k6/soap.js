import http from 'k6/http';
import { check } from 'k6';

const BASE = __ENV.BASE || 'http://localhost:8090';
const TAILLE_KB = Number(__ENV.SIZE_KB || 1);

function preferences(tailleOctets) {
  const motif = 'Preferences de sejour : chambre calme, etage eleve. ';
  return motif.repeat(Math.ceil(tailleOctets / motif.length)).slice(0, tailleOctets);
}
const PREFS = preferences(TAILLE_KB * 1024).replace(/&/g, '&amp;').replace(/</g, '&lt;');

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

const ENTETES = { 'Content-Type': 'text/xml;charset=UTF-8', SOAPAction: '""' };
const NS = 'xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:h="http://etude.ma/hotel/soap"';

function enveloppe(interieur) {
  return '<soapenv:Envelope ' + NS + '><soapenv:Header/><soapenv:Body>' + interieur + '</soapenv:Body></soapenv:Envelope>';
}

export default function () {
  const creation = http.post(BASE + '/ws', enveloppe(
    '<h:CreateReservationRequest>' +
    '<h:clientId>1</h:clientId><h:chambreId>1</h:chambreId>' +
    '<h:dateDebut>2026-08-01</h:dateDebut><h:dateFin>2026-08-05</h:dateFin>' +
    '<h:preferences>' + PREFS + '</h:preferences>' +
    '</h:CreateReservationRequest>'), { headers: ENTETES, tags: { op: 'create' } });
  check(creation, { 'create 2xx': (r) => r.status === 200 });

  const id = /<ns\d*:?id>(\d+)<\/ns\d*:?id>/.exec(creation.body);
  if (!id) return;

  const lecture = http.post(BASE + '/ws', enveloppe(
    '<h:GetReservationRequest><h:id>' + id[1] + '</h:id></h:GetReservationRequest>'),
    { headers: ENTETES, tags: { op: 'get' } });
  check(lecture, { 'get 2xx': (r) => r.status === 200 });

  const modification = http.post(BASE + '/ws', enveloppe(
    '<h:UpdateReservationRequest><h:id>' + id[1] + '</h:id>' +
    '<h:dateDebut>2026-08-02</h:dateDebut><h:dateFin>2026-08-07</h:dateFin>' +
    '<h:preferences>' + PREFS + '</h:preferences></h:UpdateReservationRequest>'),
    { headers: ENTETES, tags: { op: 'update' } });
  check(modification, { 'update 2xx': (r) => r.status === 200 });

  const suppression = http.post(BASE + '/ws', enveloppe(
    '<h:DeleteReservationRequest><h:id>' + id[1] + '</h:id></h:DeleteReservationRequest>'),
    { headers: ENTETES, tags: { op: 'delete' } });
  check(suppression, { 'delete 2xx': (r) => r.status === 200 });
}
