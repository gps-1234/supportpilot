import http from 'k6/http';
import { check, sleep } from 'k6';

const TOKEN = __ENV.TOKEN; // pass with: k6 run -e TOKEN=$TOKEN tickets.js

export const options = {
  stages: [
    { duration: '30s', target: 20 },
    { duration: '1m', target: 50 },
    { duration: '30s', target: 0 },
  ],
};

export default function () {
  const res = http.post(
    'http://localhost:8081/api/tickets',
    JSON.stringify({
      customerEmail: 'loadtest@example.com',
      subject: 'Refund question',
      body: 'How long do I have to request a refund?',
    }),
    { headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${TOKEN}` } }
  );
  check(res, { 'status is 202': (r) => r.status === 202 });
  sleep(1);
}
