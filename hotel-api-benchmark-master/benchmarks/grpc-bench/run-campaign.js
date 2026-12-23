/**
 * Lance la campagne gRPC (meme matrice que k6) et fusionne dans results/campaign-grpc.json
 */
const { execFileSync } = require('child_process');
const fs = require('fs');
const path = require('path');

const ROOT = path.resolve(__dirname, '..', '..');
const JAVA = process.env.JAVA_BIN;
const CLASSES = path.join(__dirname, 'target', 'classes');
const CP = CLASSES + ';' + path.join(ROOT, 'target', 'classes') + ';' +
  fs.readFileSync(path.join(ROOT, 'target', 'cp.txt'), 'utf8').trim();

const VUS = [10, 100, 500, 1000];
const TAILLES = [1, 10, 100];
const DUREE = process.env.DUREE || '20';

const resultats = [];
for (const taille of TAILLES) {
  for (const vus of VUS) {
    try {
      const sortie = execFileSync(JAVA, ['-Xms512m', '-Xmx512m', '-cp', CP, 'GrpcBench',
        String(vus), DUREE, String(taille)], { encoding: 'utf8', timeout: 600000 });
      const ligne = JSON.parse(sortie.trim().split('\n').pop());
      resultats.push(ligne);
      console.log(`gRPC ${String(taille).padStart(3)}KB ${String(vus).padStart(4)} VUs -> ${String(ligne.rps).padStart(9)} req/s p95=${ligne.p95Ms} ms err=${ligne.erreurs}`);
    } catch (e) {
      console.log(`gRPC ${taille}KB ${vus} VUs -> ECHEC ${e.message.slice(0, 120)}`);
    }
  }
}
fs.writeFileSync(path.join(ROOT, 'results', 'campaign-grpc.json'), JSON.stringify(resultats, null, 2));
console.log('-> results/campaign-grpc.json');
