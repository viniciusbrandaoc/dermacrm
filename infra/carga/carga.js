// Carga do DermaCRM com k6: login, lista de pacientes e agenda da semana.
// Meta do documento de arquitetura (seção 8): p95 abaixo de 300 ms. Só use o seed fictício (demo).
//   k6 run -e BASE_URL=http://localhost:5173 infra/carga/carga.js
import http from "k6/http";
import { check, sleep } from "k6";

const BASE_URL = __ENV.BASE_URL || "http://localhost:5173"; // o nginx da web encaminha /api
// Usuário da recepção do seed: não exige TOTP. Troque por variável se o seed mudar.
const EMAIL = __ENV.CARGA_EMAIL || "recepcao@demo.dermacrm.local";
const SENHA = __ENV.CARGA_SENHA || "DermaDemo2026";

export const options = {
  scenarios: {
    leitura: {
      executor: "ramping-vus",
      startVUs: 0,
      stages: [
        { duration: "30s", target: 20 },
        { duration: "1m", target: 20 },
        { duration: "15s", target: 0 },
      ],
    },
  },
  thresholds: {
    "http_req_duration{endpoint:pacientes}": ["p(95)<300"],
    "http_req_duration{endpoint:agenda}": ["p(95)<300"],
    "http_req_duration{endpoint:login}": ["p(95)<300"],
    http_req_failed: ["rate<0.01"],
  },
};

const cabecalhos = (token) => ({ headers: { Authorization: `Bearer ${token}`, Accept: "application/json" } });

function entrar() {
  const r = http.post(`${BASE_URL}/api/v1/auth/login`, JSON.stringify({ email: EMAIL, senha: SENHA }), {
    headers: { "Content-Type": "application/json" },
    tags: { endpoint: "login" },
  });
  check(r, { "login 200": (x) => x.status === 200 });
  return r.json("tokenAcesso");
}

// O login tem limite por minuto; faz uma vez e reaproveita o token (15 min) no teste inteiro.
export function setup() {
  const token = entrar();
  if (!token) throw new Error("login falhou: o seed demo está de pé? (make up)");
  // Mede o login em pequena quantidade, sem estourar o limite.
  for (let i = 0; i < 3; i++) entrar();
  return { token };
}

export default function (dados) {
  const agora = new Date();
  const segunda = new Date(agora);
  segunda.setUTCDate(agora.getUTCDate() - ((agora.getUTCDay() + 6) % 7));
  segunda.setUTCHours(0, 0, 0, 0);
  const domingo = new Date(segunda.getTime() + 7 * 24 * 3600 * 1000);

  const pacientes = http.get(`${BASE_URL}/api/v1/pacientes`, {
    ...cabecalhos(dados.token),
    tags: { endpoint: "pacientes" },
  });
  check(pacientes, { "pacientes 200": (x) => x.status === 200 });

  const agenda = http.get(
    `${BASE_URL}/api/v1/agendamentos?inicio=${segunda.toISOString()}&fim=${domingo.toISOString()}`,
    { ...cabecalhos(dados.token), tags: { endpoint: "agenda" } },
  );
  check(agenda, { "agenda 200": (x) => x.status === 200 });

  sleep(1);
}
