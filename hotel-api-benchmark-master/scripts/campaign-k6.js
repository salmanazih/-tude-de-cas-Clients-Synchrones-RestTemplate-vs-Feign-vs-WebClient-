/**
 * Campagne k6 : REST, SOAP, GraphQL.
 * Matrice : 1/10/100 KB x 10/100/500/1000 VUs, 20 s par palier.
 * Sortie : results/campaign-k6.json
 */
const { execFileSync } = require('child_process');
const fs = require('fs');
const path = require('path');

const BASE = path.resolve(__dirname, '..');
const K6 = process.env.K6_BIN || 'k6';
const OUT = path.join(BASE, 'results', 'raw');
fs.mkdirSync(OUT, { recursive: true });

const PROTOCOLES = [
  { nom: 'REST', script: 'benchmarks/k6/rest.js' },
  { nom: 'GraphQL', script: 'benchmarks/k6/graphql.js' },
  { nom: 'SOAP', script: 'benchmarks/k6/soap.js' },
];
const VUS = [10, 100, 500, 1000];
const TAILLES = [1, 10, 100];
const DUREE = process.env.DUREE || '20s';

function mesurer(proto, vus, taille) {
  const f = path.join(OUT, `${proto.nom.toLowerCase()}_vus${vus}_kb${taille}.json`);
  const args = ['run', '--quiet', '--summary-export', f,
    '-e', `VUS=${vus}`, '-e', `DURATION=${DUREE}`, '-e', `SIZE_KB=${taille}`, proto.script];
  try {
    execFileSync(K6, args, { cwd: BASE, stdio: 'pipe', timeout: 900000 });
  } catch (e) { /* code retour != 0 si des checks echouent ; le resume est ecrit */ }
  return fs.existsSync(f) ? JSON.parse(fs.readFileSync(f, 'utf8')) : null;
}

function extraire(j) {
  if (!j || !j.metrics) return null;
  const m = j.metrics;
  const n = (v) => (typeof v === 'number' ? +v.toFixed(2) : null);
  const d = m.http_req_duration || {};
  return {
    rps: n((m.http_reqs || {}).rate),
    avgMs: n(d.avg), medMs: n(d.med), p95Ms: n(d['p(95)']), p99Ms: n(d['p(99)']), maxMs: n(d.max),
    erreursPct: (m['http_req_failed'] || {}).value !== undefined
      ? +((m['http_req_failed'].value) * 100).toFixed(2) : null,
  };
}

const resultats = [];
for (const taille of TAILLES) {
  for (const proto of PROTOCOLES) {
    for (const vus of VUS) {
      const r = extraire(mesurer(proto, vus, taille));
      resultats.push({ protocole: proto.nom, tailleKb: taille, vus, ...(r || {}) });
      console.log(`${proto.nom.padEnd(8)} ${String(taille).padStart(3)}KB ${String(vus).padStart(4)} VUs -> ` +
        (r ? `${String(r.rps).padStart(9)} req/s  p95=${r.p95Ms} ms` : 'ECHEC'));
    }
  }
}
fs.writeFileSync(path.join(BASE, 'results', 'campaign-k6.json'), JSON.stringify(resultats, null, 2));
console.log('-> results/campaign-k6.json');
