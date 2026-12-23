/**
 * Campagne gRPC via ghz.
 * Limite a 10 et 100 connexions : au-dela la machine sature (voir LIMITES-MATERIELLES.md).
 * Sortie : results/campaign-grpc.json
 */
const { execFileSync } = require('child_process');
const fs = require('fs');
const path = require('path');

const BASE = path.resolve(__dirname, '..');
const GHZ = process.env.GHZ_BIN || 'ghz';
const PROTO = path.join(BASE, 'src', 'main', 'proto', 'hotel.proto');
const DATA = path.join(BASE, 'benchmarks', 'ghz');
const OUT = path.join(BASE, 'results', 'raw');
fs.mkdirSync(OUT, { recursive: true });

const CONNEXIONS = [10, 100];
const TAILLES = [1, 10, 100];
const DUREE = process.env.DUREE || '20';

function mesurer(conn, taille) {
  const f = path.join(OUT, `grpc_vus${conn}_kb${taille}.json`);
  const args = ['--insecure', '--proto', PROTO,
    '--call', 'hotel.ReservationService/Create',
    '--data-file', path.join(DATA, `create-${taille}kb.json`),
    '-c', String(conn), '-z', DUREE + 's', '-o', f, '--format', 'json', 'localhost:9090'];
  // prechauffage (JIT + pool + canaux HTTP/2)
  try { execFileSync(GHZ, args.slice(0, -2).concat(['-z', '3s']), { stdio: 'pipe' }); } catch (e) {}
  try {
    execFileSync(GHZ, args, { stdio: 'pipe', timeout: 900000, maxBuffer: 64 * 1024 * 1024 });
  } catch (e) {}
  return fs.existsSync(f) ? JSON.parse(fs.readFileSync(f, 'utf8')) : null;
}

function extraire(j) {
  if (!j) return null;
  const lat = j.latencyDistribution || [];
  const v = (p) => { const e = lat.find(x => x.percentage === p); return e ? +(e.latency / 1e6).toFixed(2) : null; };
  const codes = j.statusCodeDistribution || {};
  const total = Object.values(codes).reduce((a, b) => a + b, 0) || j.count;
  return {
    rps: +j.rps.toFixed(1),
    avgMs: +(j.average / 1e6).toFixed(2),
    medMs: v(50), p95Ms: v(95), p99Ms: v(99),
    maxMs: +(j.slowest / 1e6).toFixed(2),
    erreursPct: total ? +(((total - (codes.OK || 0)) / total) * 100).toFixed(2) : null,
  };
}

const resultats = [];
for (const taille of TAILLES) {
  for (const conn of CONNEXIONS) {
    const r = extraire(mesurer(conn, taille));
    resultats.push({ protocole: 'gRPC', tailleKb: taille, vus: conn, ...(r || {}) });
    console.log(`gRPC     ${String(taille).padStart(3)}KB ${String(conn).padStart(4)} conn -> ` +
      (r ? `${String(r.rps).padStart(9)} req/s  p95=${r.p95Ms} ms` : 'ECHEC'));
  }
}
fs.writeFileSync(path.join(BASE, 'results', 'campaign-grpc.json'), JSON.stringify(resultats, null, 2));
console.log('-> results/campaign-grpc.json');
