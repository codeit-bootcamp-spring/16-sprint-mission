// Discodeit 부하 테스트
//
// 실행 예 (프로젝트 루트에서):
//   docker run --rm -i -e SCENARIO=smoke grafana/k6 run - < k6/load-test.js
//   docker run --rm -i -e SCENARIO=load -e LIMIT=200 grafana/k6 run - < k6/load-test.js
//
// SCENARIO: smoke(동작 확인) | breakpoint(한계 찾기) | load(단계별 부하) | spike(순간 폭증)
// LIMIT   : breakpoint에서 찾은 한계(초당 요청 수). load와 spike에 필요하다.
// MAX_RATE: breakpoint에서 올릴 최대 초당 요청 수. 기본값 300
import http from 'k6/http';
import { check, fail } from 'k6';

const BASE_URL = __ENV.BASE_URL || 'http://host.docker.internal:8080';
const SCENARIO = __ENV.SCENARIO || 'smoke';
const LIMIT = Number(__ENV.LIMIT);
const MAX_RATE = Number(__ENV.MAX_RATE || 300);

const USER_COUNT = 100;
const PUBLIC_CHANNEL_COUNT = 20;
const PRIVATE_CHANNEL_COUNT = 10;
const MESSAGE_COUNT = 2000;
const PASSWORD = 'k6-password';
const UNKNOWN_ID = '00000000-0000-0000-0000-000000000000';

export const options = buildOptions();

function buildOptions() {
  if (SCENARIO === 'smoke') {
    return {
      setupTimeout: '3m',
      scenarios: { main: { executor: 'constant-vus', vus: 1, duration: '1m', exec: 'smoke' } },
      thresholds: { checks: ['rate==1'] },
    };
  }

  if ((SCENARIO === 'load' || SCENARIO === 'spike') && !(LIMIT > 0)) {
    throw new Error('load와 spike는 LIMIT(초당 요청 수)이 필요합니다. 예: -e LIMIT=200');
  }
  const percent = (value) => Math.max(1, Math.round((LIMIT * value) / 100));

  const profiles = {
    breakpoint: {
      startRate: 10,
      stages: [{ duration: '10m', target: MAX_RATE }],
      thresholds: {
        // p95는 누적값이라 늦게 반응한다. 안전장치로만 쓰고, 한계는 Grafana에서 읽는다.
        'http_req_duration{scenario:main}': [
          { threshold: 'p(95)<1000', abortOnFail: true, delayAbortEval: '30s' },
        ],
        'http_req_failed{scenario:main}': [
          { threshold: 'rate<0.05', abortOnFail: true, delayAbortEval: '30s' },
        ],
      },
    },
    load: {
      startRate: 10,
      stages: [
        { duration: '10s', target: percent(25) },
        { duration: '170s', target: percent(25) },
        { duration: '10s', target: percent(50) },
        { duration: '170s', target: percent(50) },
        { duration: '10s', target: percent(75) },
        { duration: '170s', target: percent(75) },
        { duration: '1m', target: 0 },
      ],
      thresholds: {
        'http_req_duration{scenario:main}': ['p(95)<500'],
        'http_req_failed{scenario:main}': [
          { threshold: 'rate<0.05', abortOnFail: true, delayAbortEval: '30s' },
        ],
      },
    },
    spike: {
      startRate: 10,
      stages: [
        { duration: '10s', target: percent(25) },
        { duration: '110s', target: percent(25) },
        { duration: '10s', target: percent(120) },
        { duration: '50s', target: percent(120) },
        { duration: '10s', target: percent(25) },
        { duration: '170s', target: percent(25) },
      ],
      // 한계를 일부러 넘기는 단계라 중단하지 않고 끝까지 본다.
      thresholds: { 'http_req_failed{scenario:main}': ['rate<0.05'] },
    },
  };

  const profile = profiles[SCENARIO];
  if (!profile) {
    throw new Error(`알 수 없는 SCENARIO: ${SCENARIO}`);
  }
  return {
    setupTimeout: '3m',
    scenarios: {
      // 재시작 직후의 느린 구간이 결과에 섞이지 않게 약한 부하를 먼저 보낸다.
      warmup: {
        executor: 'constant-arrival-rate',
        rate: 10,
        timeUnit: '1s',
        duration: '1m',
        preAllocatedVUs: 20,
        exec: 'mixed',
      },
      main: {
        executor: 'ramping-arrival-rate',
        startTime: '1m',
        startRate: profile.startRate,
        timeUnit: '1s',
        stages: profile.stages,
        preAllocatedVUs: 300,
        exec: 'mixed',
      },
    },
    thresholds: profile.thresholds,
  };
}

// ---------- 준비 데이터 ----------

export function setup() {
  const runId = Date.now().toString(36); // 앱을 재시작하지 않고 다시 실행해도 이름이 겹치지 않게 한다.

  const users = createAll(USER_COUNT, (i) => {
    const username = `k6_${runId}_${i}`;
    return multipart('/api/users', 'userCreateRequest', {
      username,
      email: `${username}@example.com`,
      password: PASSWORD,
    });
  }).map((user) => ({ id: user.id, username: user.username }));

  const publicChannels = createAll(PUBLIC_CHANNEL_COUNT, (i) =>
    json('POST', '/api/channels/public', { name: `k6 채널 ${i}`, description: '부하 테스트용 채널' })
  );
  const privateChannels = createAll(PRIVATE_CHANNEL_COUNT, (i) =>
    json('POST', '/api/channels/private', {
      participantIds: [0, 1, 2, 3, 4].map((n) => users[(i * 5 + n) % USER_COUNT].id),
    })
  );
  const channelIds = publicChannels.concat(privateChannels).map((channel) => channel.id);

  createAll(MESSAGE_COUNT, (i) => messageRequest(channelIds[i % channelIds.length], users[i % USER_COUNT].id));

  const readStatusIds = createAll(USER_COUNT, (i) =>
    json('POST', '/api/readStatuses', {
      userId: users[i].id,
      channelId: publicChannels[i % PUBLIC_CHANNEL_COUNT].id,
      lastReadAt: pastInstant(),
    })
  ).map((readStatus) => readStatus.id);

  return { users, channelIds, readStatusIds };
}

function createAll(count, toRequest) {
  const created = [];
  for (let start = 0; start < count; start += 20) {
    const requests = [];
    for (let i = start; i < Math.min(start + 20, count); i++) {
      requests.push(toRequest(i));
    }
    for (const response of http.batch(requests)) {
      if (response.status !== 201) {
        fail(`준비 데이터 생성 실패: ${response.request.url} ${response.status} ${response.body}`);
      }
      created.push(response.json());
    }
  }
  return created;
}

// ---------- 요청 ----------

function params(name, status, headers) {
  return {
    headers: headers || {},
    tags: { name }, // URL의 id마다 통계가 나뉘지 않게 한다.
    timeout: '10s',
    responseCallback: http.expectedStatuses(status), // 의도한 400, 404는 실패로 세지 않는다.
  };
}

function json(method, path, body, status = 201, name = `${method} ${path}`) {
  return {
    method,
    url: BASE_URL + path,
    body: JSON.stringify(body),
    params: params(name, status, { 'Content-Type': 'application/json' }),
  };
}

function multipart(path, part, body, status = 201, name = `POST ${path}`) {
  return {
    method: 'POST',
    url: BASE_URL + path,
    // JSON 파트에 Content-Type이 없으면 415로 거절된다.
    body: { [part]: http.file(JSON.stringify(body), `${part}.json`, 'application/json') },
    params: params(name, status),
  };
}

function get(path, name, status = 200) {
  return { method: 'GET', url: BASE_URL + path, body: null, params: params(name, status) };
}

function messageRequest(channelId, authorId) {
  return multipart('/api/messages', 'messageCreateRequest', {
    content: `k6 메시지 ${Math.random().toString(36).slice(2)}`,
    channelId,
    authorId,
  });
}

// 컨테이너와 Mac의 시계가 조금 달라도 미래 시각으로 거절되지 않게 1분 전을 쓴다.
function pastInstant() {
  return new Date(Date.now() - 60 * 1000).toISOString();
}

function pick(items) {
  return items[Math.floor(Math.random() * items.length)];
}

// weight의 합은 100이다.
const REQUESTS = [
  {
    weight: 35,
    status: 200,
    build: (data) => get(`/api/messages?channelId=${pick(data.channelIds)}`, 'GET /api/messages'),
  },
  {
    weight: 20,
    status: 201,
    build: (data) => messageRequest(pick(data.channelIds), pick(data.users).id),
  },
  {
    weight: 15,
    status: 200,
    build: (data) => get(`/api/channels?userId=${pick(data.users).id}`, 'GET /api/channels'),
  },
  { weight: 10, status: 200, build: () => get('/api/users', 'GET /api/users') },
  {
    weight: 8,
    status: 200,
    build: (data) =>
      json('PATCH', `/api/readStatuses/${pick(data.readStatusIds)}`, { newLastReadAt: pastInstant() }, 200,
        'PATCH /api/readStatuses/{id}'),
  },
  {
    weight: 5,
    status: 200,
    build: (data) =>
      json('PATCH', `/api/users/${pick(data.users).id}/userStatus`, { newLastActiveAt: pastInstant() }, 200,
        'PATCH /api/users/{id}/userStatus'),
  },
  {
    weight: 2,
    status: 200,
    build: (data) =>
      json('POST', '/api/auth/login', { username: pick(data.users).username, password: PASSWORD }, 200),
  },
  // 아래 세 가지는 의도한 오류다.
  {
    weight: 2,
    status: 400,
    build: (data) =>
      json('POST', '/api/auth/login', { username: pick(data.users).username, password: 'wrong' }, 400,
        'POST /api/auth/login (틀린 비밀번호)'),
  },
  {
    weight: 1,
    status: 400,
    build: (data) =>
      multipart('/api/messages', 'messageCreateRequest',
        { content: ' ', channelId: pick(data.channelIds), authorId: pick(data.users).id }, 400,
        'POST /api/messages (빈 내용)'),
  },
  {
    weight: 2,
    status: 404,
    build: () => get(`/api/messages?channelId=${UNKNOWN_ID}`, 'GET /api/messages (없는 채널)', 404),
  },
];

function send(entry, data) {
  const request = entry.build(data);
  const response = http.request(request.method, request.url, request.body, request.params);
  check(
    response,
    { '예상한 상태 코드': (r) => r.status === entry.status },
    { name: request.params.tags.name }
  );
  if (SCENARIO === 'smoke' && response.status !== entry.status) {
    console.error(`${request.params.tags.name}: ${response.status} (예상 ${entry.status}) ${response.body}`);
  }
}

// 한 번 실행할 때 요청을 하나만 보내므로 초당 실행 수가 곧 초당 요청 수다.
export function mixed(data) {
  let point = Math.random() * 100;
  for (const entry of REQUESTS) {
    point -= entry.weight;
    if (point < 0) {
      send(entry, data);
      return;
    }
  }
}

// 모든 종류의 요청을 차례로 한 번씩 보낸다.
export function smoke(data) {
  REQUESTS.forEach((entry) => send(entry, data));
}
