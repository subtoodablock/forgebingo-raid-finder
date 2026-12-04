// Checks the real board end to end, as the plugin calls it, then removes what it made.
//   node dev-server/live-smoke.mjs https://<project>.supabase.co/functions/v1/raid-finder-api
import assert from 'node:assert/strict';
import { randomUUID } from 'node:crypto';

const url = process.argv[2];
if (!url) throw new Error('pass the board address');
const tok = () => 'smoke-' + randomUUID();
const leader = tok();
const alice = tok();

async function call(token, body, method = 'POST') {
  const res = await fetch(url, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token ? { 'X-Rpf-Token': token } : {}) },
    body: method === 'POST' ? JSON.stringify(body) : undefined,
  });
  return { status: res.status, body: await res.json().catch(() => null) };
}

let listingId;
try {
  // Guard rails.
  assert.equal((await call(leader, null, 'GET')).status, 405, 'GET refused');
  assert.equal((await call(null, { action: 'list' })).status, 401, 'no token refused');
  assert.equal((await call(leader, { action: 'nope' })).status, 400, 'unknown action refused');

  // Reference data.
  const tags = await call(leader, { action: 'tags' });
  assert.equal(tags.status, 200);
  assert.equal(tags.body.invocations.length, 44);
  assert.equal(Object.keys(tags.body.worlds).length, 353);

  // A full cycle with two throwaway players.
  const made = await call(leader, { action: 'create', raid: 'TOB', mode: 'Normal', size: 3, world: 416, leader: 'SmokeLeader',
    tags: ['scythe', 'ffa'], roles: ['mage'], gear: { worn: [22325], inv: [] }, passphrase: 'smoke-test-party' });
  assert.equal(made.status, 200, JSON.stringify(made.body));
  listingId = made.body.listing.id;
  assert.equal(made.body.listing.region, 'US East');
  assert.equal(made.body.listing.passphrase, undefined, 'no passphrase on the board');

  // The board is one shared copy, refreshed every few seconds: short listings, no gear.
  await new Promise((r) => setTimeout(r, 6000));
  const board = await call(alice, { action: 'list' });
  const seen = board.body.listings.find((l) => l.id === listingId);
  assert.ok(seen, 'the new listing is on the board');
  assert.equal(seen.gear, undefined, 'no gear in the list');
  assert.ok(!seen.mine && !seen.myApplication, 'the list is the same for everyone');
  const opened = await call(alice, { action: 'listing', listingId });
  assert.deepEqual(opened.body.listing.gear.worn, [22325], 'gear when a party is opened');
  assert.equal((await call(alice, { action: 'listing', listingId: 'nope' })).status, 404);

  const app = await call(alice, { action: 'apply', listingId, name: 'SmokeAlice', role: 'mage', gear: { worn: [], inv: [] } });
  assert.equal(app.status, 200, JSON.stringify(app.body));
  const hb = await call(leader, { action: 'heartbeat', listingId, members: 1 });
  assert.equal(hb.body.applications.length, 1);
  assert.equal((await call(alice, { action: 'decide', applicationId: app.body.application.id, accept: true })).status, 404,
    'only the leader decides');
  assert.equal((await call(leader, { action: 'decide', applicationId: app.body.application.id, accept: true })).status, 200);
  const st = await call(alice, { action: 'status' });
  assert.equal(st.body.applications[0].passphrase, 'smoke-test-party', 'passphrase once accepted');
  assert.equal((await call(alice, { action: 'joined', applicationId: app.body.application.id })).body.application.status, 'joined');
  assert.equal((await call(leader, { action: 'kick', applicationId: app.body.application.id })).body.application.status, 'kicked');
  console.log('live board OK');
} finally {
  if (listingId) {
    const closed = await call(leader, { action: 'close', listingId });
    console.log('cleanup:', closed.status === 200 ? 'test listing removed' : 'could not remove the test listing ' + listingId);
  }
}
