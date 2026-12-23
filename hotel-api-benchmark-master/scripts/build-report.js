/**
 * Fusionne les 2 campagnes et regenere results/RAPPORT.md.
 */
const fs = require('fs');
const path = require('path');

const BASE = path.resolve(__dirname, '..');
const RES = path.join(BASE, 'results');
const lire = (f) => (fs.existsSync(path.join(RES, f)) ? JSON.parse(fs.readFileSync(path.join(RES, f), 'utf8')) : []);
const tous = [...lire('campaign-k6.json'), ...lire('campaign-grpc.json')];
fs.writeFileSync(path.join(RES, 'campaign-all.json'), JSON.stringify(tous, null, 2));

const val = (proto, taille, vus, champ) => {
  const r = tous.find(x => x.protocole === proto && x.tailleKb === taille && x.vus === vus);
  return r && r[champ] !== undefined && r[champ] !== null ? r[champ] : '-';
};

let md = '# Resultats de la campagne de mesure\n\n';
md += 'Mesures reelles : k6 (REST, SOAP, GraphQL) et ghz (gRPC), 20 s par palier.\n\n';
md += '## Latence p95 (ms) a 100 utilisateurs simultanes\n\n';
md += '| Taille | REST | SOAP | GraphQL | gRPC |\n|---|---|---|---|---|\n';
for (const t of [1, 10, 100]) {
  md += `| ${t} KB | ${val('REST', t, 100, 'p95Ms')} | ${val('SOAP', t, 100, 'p95Ms')} | ${val('GraphQL', t, 100, 'p95Ms')} | ${val('gRPC', t, 100, 'p95Ms')} |\n`;
}
md += '\n## Debit (req/s)\n\n| Charge | Taille | REST | SOAP | GraphQL | gRPC |\n|---|---|---|---|---|---|\n';
for (const t of [1, 10, 100]) {
  for (const v of [10, 100, 500, 1000]) {
    md += `| ${v} | ${t} KB | ${val('REST', t, v, 'rps')} | ${val('SOAP', t, v, 'rps')} | ${val('GraphQL', t, v, 'rps')} | ${val('gRPC', t, v, 'rps')} |\n`;
  }
}
fs.writeFileSync(path.join(RES, 'RAPPORT-GENERE.md'), md);
console.log('-> results/RAPPORT-GENERE.md (' + tous.length + ' mesures)');
