const CAMPAGNE = [
  { charge: '100 VUs', taille: '1 KB',   rest: 13558, soap: 8319,  graphql: 11632, grpc: 790 },
  { charge: '100 VUs', taille: '10 KB',  rest: 11028, soap: 6108,  graphql: 11030, grpc: 195 },
  { charge: '100 VUs', taille: '100 KB', rest: 2818,  soap: 2190,  graphql: 3885,  grpc: 40 },
];

function barre(valeur, max) {
  const pct = Math.max(2, Math.round((valeur / max) * 100));
  return "<div style='display:flex;align-items:center;gap:8px'>" +
         "<div style='height:8px;width:" + pct + "%;background:linear-gradient(90deg,#38bdf8,#a78bfa);border-radius:9px'></div>" +
         "<span>" + valeur + "</span></div>";
}

async function charger() {
  const [etat, tailles] = await Promise.all([
    fetch('/api/bench/status').then(r => r.json()),
    fetch('/api/bench/payload-sizes').then(r => r.json()),
  ]);

  const cartes = [
    { label: 'Reservations en base', value: etat.reservations, unite: 'H2' },
    { label: 'Memoire utilisee', value: etat.heapUsedMb + ' / ' + etat.heapMaxMb, unite: 'MB' },
    { label: 'Java', value: etat.javaVersion, unite: etat.host },
    { label: 'Protocoles actifs', value: Object.keys(etat.protocols).length, unite: 'sur 4' },
  ];
  document.getElementById('kpis').innerHTML = cartes.map(c =>
    "<div class='kpi'><div class='label'>" + c.label + "</div><div class='value'>" +
    c.value + " <small>" + c.unite + "</small></div></div>").join('');

  const infos = {
    REST:    { transport: 'HTTP/1.1 + JSON',   endpoint: '/api/v1/reservations' },
    SOAP:    { transport: 'HTTP/1.1 + XML',    endpoint: '/ws' },
    GraphQL: { transport: 'HTTP/1.1 + JSON',   endpoint: '/graphql' },
    gRPC:    { transport: 'HTTP/2 binaire',    endpoint: 'localhost:9090' },
  };
  document.querySelector('#protos tbody').innerHTML = Object.entries(etat.protocols).map(([nom, p]) => {
    const sain = p.status === 'UP';
    return "<tr><td>" + nom + "</td><td>" + infos[nom].transport + "</td>" +
      "<td class='" + (sain ? 'ok' : 'bad') + "'>" + (p.status || 'n/a') + "</td>" +
      "<td>" + (p.wsdl || infos[nom].endpoint) + "</td></tr>";
  }).join('');

  document.querySelector('#tailles tbody').innerHTML = tailles.map(t =>
    "<tr><td>" + t.tailleVisee + "</td><td>" + t.restRequete + " o</td><td>" + t.soapRequete +
    " o</td><td>" + t.graphqlRequete + " o</td><td>" + t.grpcRequete + " o</td></tr>").join('');

  const max = Math.max(...CAMPAGNE.flatMap(c => [c.rest, c.soap, c.graphql, c.grpc]));
  document.querySelector('#campagne tbody').innerHTML = CAMPAGNE.map(c =>
    "<tr><td>" + c.charge + "</td><td>" + c.taille + "</td>" +
    "<td>" + barre(c.rest, max) + "</td><td>" + barre(c.soap, max) + "</td>" +
    "<td>" + barre(c.graphql, max) + "</td><td>" + barre(c.grpc, max) + "</td></tr>").join('') +
    "<tr><td colspan='6' style='color:#8fa3c4;font-family:Segoe UI'>" +
    "Valeurs en req/s. gRPC limite a 100 connexions (voir LIMITES-MATERIELLES.md).</td></tr>";
}

document.getElementById('refresh').addEventListener('click', charger);

document.getElementById('gql-envoyer').addEventListener('click', async () => {
  const requete = document.getElementById('gql').value;
  const reponse = await fetch('/graphql', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ query: requete })
  });
  const json = await reponse.json();
  document.getElementById('gql-resultat').textContent = JSON.stringify(json, null, 2);
});

charger();
