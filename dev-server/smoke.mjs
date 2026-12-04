// Runs the whole board flow against the test server's logic: post, browse, apply,
// accept, hand over the passphrase, close.   node dev-server/smoke.mjs
import assert from 'node:assert/strict';
import { handle, reset } from './server.mjs';

const leader = 'leader-token-0000000000';
const alice = 'alice-token-00000000000';
const bob = 'bob-token-0000000000000';
const gear = { worn: [26382, 26384, 26386, 22325], inv: [20997, 99999999, 'x'] };

reset();
let t = 1_000_000;

assert.equal(handle({ action: 'tags' }, leader, t).tags.find((x) => x.id === 'torva').groups.length, 2, 'armour is checked on body and legs');
assert.throws(() => handle({ action: 'list' }, 'short', t), /token/i);

const { listing } = handle(
  { action: 'create', raid: 'TOB', mode: 'Normal', size: 5, world: 416, leader: 'Leader', tags: ['scythe', 'kc50', 'nope'], gear, passphrase: 'a-b-c-d' },
  leader, t);
assert.deepEqual(listing.tags, ['scythe', 'kc50']);
assert.deepEqual(listing.roles, []);
assert.equal(listing.mine, true);
assert.equal(listing.passphrase, undefined, 'passphrase never appears on the board');
assert.deepEqual(listing.gear.inv, [20997, -1, -1]);

assert.equal(handle({ action: 'list' }, alice, t).listings.length, 1);
assert.equal(handle({ action: 'list', raid: 'COX' }, alice, t).listings.length, 0);
assert.throws(() => handle({ action: 'apply', listingId: listing.id, name: 'Leader', gear }, leader, t), /own listing/);
assert.throws(() => handle({ action: 'apply', listingId: listing.id, name: '', gear }, alice, t), /Log in/);

const a = handle({ action: 'apply', listingId: listing.id, name: 'Alice', gear, kc: 60 }, alice, t).application;
const b = handle({ action: 'apply', listingId: listing.id, name: 'Bob', gear, kc: 3 }, bob, t).application;
assert.equal(handle({ action: 'apply', listingId: listing.id, name: 'Alice', gear }, alice, t).application.id, a.id, 'applying twice is one application');
// The board list is one shared view: no caller details and no gear; gear comes with 'listing'.
const shared = handle({ action: 'list' }, alice, t).listings[0];
assert.equal(shared.myApplication, undefined);
assert.equal(shared.mine, undefined);
assert.equal(shared.gear, undefined);
assert.deepEqual(handle({ action: 'listing', listingId: listing.id }, alice, t).listing.gear.inv, [20997, -1, -1]);
assert.throws(() => handle({ action: 'listing', listingId: 'nope' }, alice, t), /closed/);
assert.equal(handle({ action: 'status' }, alice, t).applications[0].status, 'pending', 'applications come from status');

let hb = handle({ action: 'heartbeat', listingId: listing.id, members: 1, world: 416 }, leader, t);
assert.equal(hb.applications.length, 2);
assert.throws(() => handle({ action: 'heartbeat', listingId: listing.id }, alice, t), /closed/);
assert.throws(() => handle({ action: 'decide', applicationId: a.id, accept: true }, bob, t), /gone/);

assert.equal(handle({ action: 'status' }, alice, t).applications[0].passphrase, undefined);
handle({ action: 'decide', applicationId: a.id, accept: true }, leader, t);
handle({ action: 'decide', applicationId: b.id, accept: false }, leader, t);
assert.equal(handle({ action: 'status' }, alice, t).applications[0].passphrase, 'a-b-c-d');
assert.equal(handle({ action: 'status' }, bob, t).applications[0].status, 'declined');
assert.equal(handle({ action: 'status' }, bob, t).applications[0].passphrase, undefined);

hb = handle({ action: 'heartbeat', listingId: listing.id, members: 2, world: 416 }, leader, t);
assert.equal(hb.applications.length, 1, 'declined applicants drop off the leader view');
assert.equal(handle({ action: 'list' }, bob, t).listings[0].members, 2);

t += 3 * 60 * 1000; // leader stops checking in
assert.equal(handle({ action: 'list' }, alice, t).listings.length, 0, 'stale listing is hidden');
assert.equal(handle({ action: 'status' }, alice, t).applications[0].status, 'closed');
handle({ action: 'heartbeat', listingId: listing.id, members: 2, world: 416 }, leader, t);
assert.equal(handle({ action: 'list' }, alice, t).listings.length, 1, 'a check-in brings it back');

handle({ action: 'close', listingId: listing.id }, alice, t);
assert.equal(handle({ action: 'list' }, alice, t).listings.length, 1, 'only the leader can close');
handle({ action: 'close', listingId: listing.id }, leader, t);
assert.equal(handle({ action: 'list' }, alice, t).listings.length, 0);
assert.equal(handle({ action: 'status' }, alice, t).applications.length, 0);

// Tags by raid, roles, bank items and full parties
{
  const c = handle({ action: 'tags' }, leader, t);
  assert.deepEqual(c.roles.TOB.map((r) => r.id), ['mage', 'ranger', 'melee', 'mfrz']);
  const mk = (extra) => handle({ action: 'create', size: 2, world: 416, leader: 'Leader', gear, passphrase: 'r-o-l-e', tags: [], ...extra }, leader, t).listing;
  assert.deepEqual(mk({ raid: 'TOA', tags: ['shadow', 'scythe', 'ffa', 'kc50', 'tbow'] }).tags, ['shadow', 'ffa', 'kc50'], 'Scythe and Tbow are not Tombs tags');
  assert.deepEqual(mk({ raid: 'TOB', mode: 'Normal', tags: ['fang', 'scythe', 'learners', 'ayak', 'bandos'] }).tags, ['scythe', 'learners', 'ayak', 'bandos'], 'Fang is not a Theatre tag');
  const lv = c.tags.find((x) => x.id === 'bandos');
  assert.equal(lv.options.length, 4, "Bandos+ is met by Bandos, Oathplate, Inquisitor's or Torva");
  assert.equal(lv.note, "Also met by: Oathplate, Inquisitor's, Torva", 'Blood moon is below Bandos');
  assert.equal(c.tags.find((x) => x.id === 'bloodmoon').options.length, 5, 'Blood moon+ is met by Blood moon and everything above');
  assert.equal(c.tags.find((x) => x.id === 'barrows').note.startsWith("Dharok's, Guthan's, Torag's, Verac's count the same"), true);
  assert.equal(c.tags.filter((x) => x.kind === 'item').length, 31, 'every set and weapon');
  assert.equal(c.tags.find((x) => x.id === 'ayak').note, 'Also met by: Shadow');
  assert.equal(c.tags.find((x) => x.id === 'torva').options.length, 1, 'Torva is the top');
  const arma = c.tags.find((x) => x.id === 'armadyl');
  assert.equal(arma.options.length, 4, "Armadyl+ is met by Armadyl, Karil's, Crystal or Masori");
  assert.equal(arma.note, "Karil's counts the same. Also met by: Crystal, Masori");
  assert.ok(!arma.options[1][0].includes(4944), "broken Karil's does not count");
  assert.ok(arma.options[1][0].includes(4943), "degraded Karil's counts");
  const L = mk({ raid: 'TOB', mode: 'Normal', roles: ['mage', 'mfrz', 'nonsense', 'mage'] });
  assert.deepEqual(L.roles, ['mage', 'mfrz']);
  assert.throws(() => handle({ action: 'apply', listingId: L.id, name: 'Alice', gear }, alice, t), /role/);
  assert.throws(() => handle({ action: 'apply', listingId: L.id, name: 'Alice', gear, role: 'ranger' }, alice, t), /role/);
  const A = handle({ action: 'apply', listingId: L.id, name: 'Alice', gear: { ...gear, bank: [20997, 'x'] }, role: 'mage' }, alice, t).application;
  assert.equal(A.role, 'mage');
  assert.deepEqual(A.gear.bank, [20997, -1]);
  const B = handle({ action: 'apply', listingId: L.id, name: 'Bob', gear, role: 'mage' }, bob, t).application;
  handle({ action: 'decide', applicationId: A.id, accept: true }, leader, t);
  assert.throws(() => handle({ action: 'decide', applicationId: B.id, accept: true }, leader, t), /already has that role/);
  let seen = handle({ action: 'list' }, 'someone-else-token-000', t).listings.find((x) => x.id === L.id);
  assert.equal(seen.roleHolders.mage, 'Alice');
  handle({ action: 'joined', applicationId: A.id }, alice, t);
  seen = handle({ action: 'list' }, 'someone-else-token-000', t).listings.find((x) => x.id === L.id);
  assert.equal(seen, undefined, 'a full party leaves the board');
  assert.equal(handle({ action: 'heartbeat', listingId: L.id, members: 1 }, leader, t).listing.full, true, 'its leader still sees it');
  assert.ok(handle({ action: 'status' }, bob, t).applications.find((x) => x.listingId === L.id).listing, 'so do its applicants, through status');
  handle({ action: 'kick', applicationId: A.id }, leader, t);
  assert.ok(handle({ action: 'list' }, 'someone-else-token-000', t).listings.find((x) => x.id === L.id), 'back once a place opens');
  handle({ action: 'close', listingId: L.id }, leader, t);
}

// Withdraw by listing id
{
  const L = handle({ action: 'create', raid: 'TOB', mode: 'Normal', size: 3, world: 416, leader: 'Leader', tags: [], gear, passphrase: 'w-d-r-w' }, leader, t).listing;
  handle({ action: 'apply', listingId: L.id, name: 'Alice', gear }, alice, t);
  handle({ action: 'withdraw', listingId: L.id }, bob, t);
  assert.equal(handle({ action: 'heartbeat', listingId: L.id, members: 1 }, leader, t).applications.length, 1, 'another player cannot withdraw it');
  handle({ action: 'withdraw', listingId: L.id }, alice, t);
  assert.equal(handle({ action: 'heartbeat', listingId: L.id, members: 1 }, leader, t).applications.length, 0);
  handle({ action: 'close', listingId: L.id }, leader, t);
}

// Worlds
{
  const w = (world) => handle({ action: 'create', raid: 'TOB', mode: 'Normal', size: 3, world, leader: 'Leader', tags: [], gear, passphrase: 'w-o-r-l-d' }, leader, t).listing;
  assert.equal(w(416).region, 'US East');
  assert.equal(w(420).region, 'US West');
  assert.equal(w(303).region, 'Germany');
  assert.equal(w(302).region, 'United Kingdom');
  assert.equal(w(387).region, 'Australia');
  assert.throws(() => w(299), /world/);
  assert.throws(() => w(undefined), /world/);
  const kept = w(416);
  assert.equal(handle({ action: 'heartbeat', listingId: kept.id, members: 1, world: 303 }, leader, t).listing.world, 416, 'the world stays what the leader set');
  assert.equal(Object.keys(handle({ action: 'tags' }, leader, t).worlds).length > 300, true);
  handle({ action: 'close', listingId: kept.id }, leader, t);
}

// Members and removing them
{
  const L = handle({ action: 'create', raid: 'TOB', mode: 'Normal', size: 3, world: 416, leader: 'Leader', tags: [], gear, passphrase: 'k-i-c-k' }, leader, t).listing;
  const A = handle({ action: 'apply', listingId: L.id, name: 'Alice', gear, kc: 9 }, alice, t).application;
  const B = handle({ action: 'apply', listingId: L.id, name: 'Bob', gear, kc: 9 }, bob, t).application;
  assert.equal(handle({ action: 'joined', applicationId: A.id }, alice, t).application.status, 'pending', 'cannot join before being accepted');
  handle({ action: 'decide', applicationId: A.id, accept: true }, leader, t);
  handle({ action: 'decide', applicationId: B.id, accept: true }, leader, t);
  assert.throws(() => handle({ action: 'decide', applicationId: A.id, accept: false }, leader, t), /already/);
  assert.throws(() => handle({ action: 'joined', applicationId: A.id }, bob, t), /gone/);
  assert.equal(handle({ action: 'joined', applicationId: A.id }, alice, t).application.status, 'joined');
  let seen = handle({ action: 'list' }, bob, t).listings[0];
  assert.deepEqual(seen.memberNames, ['Leader', 'Alice']);
  assert.equal(seen.members, 2);
  assert.throws(() => handle({ action: 'kick', applicationId: A.id }, bob, t), /gone/);
  handle({ action: 'kick', applicationId: A.id }, leader, t);
  handle({ action: 'kick', applicationId: B.id }, leader, t);
  seen = handle({ action: 'list' }, bob, t).listings[0];
  assert.deepEqual(seen.memberNames, ['Leader']);
  const st = handle({ action: 'status' }, alice, t).applications[0];
  assert.equal(st.status, 'kicked');
  assert.equal(st.passphrase, undefined, 'a removed player no longer gets the party details');
  handle({ action: 'withdraw', applicationId: A.id }, alice, t);
  assert.equal(handle({ action: 'apply', listingId: L.id, name: 'Alice', gear }, alice, t).application.status, 'kicked', 'a removed player cannot apply again');
  assert.equal(handle({ action: 'heartbeat', listingId: L.id, members: 1, world: 416 }, leader, t).applications.length, 0);
  handle({ action: 'close', listingId: L.id }, leader, t);
}

// Raid-specific details
const cat = handle({ action: 'tags' }, leader, t);
assert.equal(cat.invocations.length, 44);
assert.equal(cat.invocations.reduce((n, i) => n + i.level, 0), 770, 'every invocation added up');
assert.equal(handle({ action: 'create', raid: 'TOA', size: 3, world: 416, leader: 'Leader', tags: [], gear, passphrase: 'a-b-c-d', invocations: cat.invocations.map((i) => i.id).reverse() }, leader, t).listing.raidLevel <= 600, true);
assert.deepEqual(cat.raids.TFA, ['Normal']);
const post = (extra) => handle({ action: 'create', size: 3, world: 416, leader: 'Leader', tags: [], gear, passphrase: 'a-b-c-d', ...extra }, leader, t).listing;

const cox = post({ raid: 'COX', mode: 'Normal', layout: ['tekton', 'crabs', 'nonsense', 'vasa'], invocations: ['insanity'] });
assert.deepEqual(cox.layout, ['tekton', 'crabs', 'vasa']);
assert.deepEqual(cox.invocations, []);
assert.deepEqual(post({ raid: 'COX', mode: 'Challenge Mode', layout: ['tekton'] }).layout, [], 'challenge mode has no layout');

const toa = post({ raid: 'TOA', mode: 'Entry', invocations: ['hardcore_run', 'try_again', 'pathmaster', 'walk_the_path', 'insanity', 'overclocked', 'made_up'] });
assert.deepEqual(toa.invocations, ['try_again', 'walk_the_path', 'pathmaster', 'overclocked'], 'one per exclusive group; insanity needs overclocked 2');
assert.equal(toa.raidLevel, 5 + 50 + 50 + 10);
assert.equal(toa.mode, 'Entry');
assert.equal(post({ raid: 'TOA', invocations: ['pathmaster', 'walk_the_path', 'no_help_needed', 'insanity', 'overclocked', 'overclocked_2', 'dehydration', 'hardcore_run', 'sprint_for_it', 'double_trouble'] }).mode, 'Expert');
assert.equal(post({ raid: 'TOA', invocations: ['pathmaster', 'walk_the_path', 'no_help_needed', 'on_a_diet'] }).mode, 'Normal');
assert.equal(post({ raid: 'TFA', mode: 'Normal' }).mode, 'Normal');
assert.throws(() => post({ raid: 'TFA', mode: 'Hard Mode' }), /mode/);

// Every invocation's raid level, as listed on the OSRS Wiki (checked 2026-12-03).
const WIKI = { 'Try Again': 5, Persistence: 10, 'Softcore Run': 15, 'Hardcore Run': 25, 'Walk for It': 10, 'Jog for It': 15, 'Run for It': 20,
  'Sprint for It': 25, 'Need Some Help?': 15, 'Need Less Help?': 25, 'No Help Needed': 40, 'Walk the Path': 50, Pathseeker: 15,
  Pathfinder: 40, Pathmaster: 50, 'Quiet Prayers': 20, 'Deadly Prayers': 20, 'On a Diet': 15, Dehydration: 30, 'Overly Draining': 15,
  'Lively Larvae': 5, 'More Overlords': 15, 'Blowing Mud': 10, 'Medic!': 15, 'Aerial Assault': 10, 'Not Just a Head': 15,
  'Arterial Spray': 10, 'Blood Thinners': 5, 'Upset Stomach': 15, 'Double Trouble': 20, 'Keep Back': 10, 'Stay Vigilant': 15,
  'Feeling Special?': 20, 'Mind the Gap!': 10, 'Gotta Have Faith': 10, 'Jungle Japes': 5, 'Shaking Things Up': 10, Boulderdash: 10,
  'Ancient Haste': 10, Acceleration: 10, Penetration: 10, Overclocked: 10, 'Overclocked 2': 10, Insanity: 50 };
assert.deepEqual(Object.fromEntries(cat.invocations.map((i) => [i.label, i.level])), WIKI);
assert.deepEqual(post({ raid: 'TOA', invocations: ['arterial_spray', 'blood_thinners'] }).invocations, [], 'Zebak blood invocations need Not Just a Head');
assert.equal(post({ raid: 'TOA', invocations: ['not_just_a_head', 'arterial_spray', 'blood_thinners'] }).raidLevel, 30);

// Finished runs: closing because the raid started counts for the leader and everyone who
// joined; a listing nobody joined, or a second run within 15 minutes, does not.
{
  reset();
  const lead = 'runs-leader-0000000000';
  const al = 'runs-alice-00000000000';
  const mins = (m) => t + m * 60 * 1000;
  const l = handle({ action: 'create', raid: 'TOB', mode: 'Normal', size: 3, world: 416, leader: 'RunLeader', tags: ['teaching'],
    gear, passphrase: 'r-u-n-s' }, lead, t).listing;
  assert.deepEqual(l.tags, ['teaching']);
  assert.equal(l.leaderRuns, 0);
  const app = handle({ action: 'apply', listingId: l.id, name: 'RunAlice', learner: true }, al, t).application;
  assert.equal(app.learner, true);
  assert.equal(app.runs, 0);
  handle({ action: 'decide', applicationId: app.id, accept: true }, lead, t);
  handle({ action: 'joined', applicationId: app.id }, al, t);
  handle({ action: 'close', listingId: l.id, started: true }, lead, mins(3));
  const again = handle({ action: 'create', raid: 'TOB', mode: 'Normal', size: 3, world: 416, leader: 'RunLeader', gear, passphrase: 'r-u-n-s' }, lead, mins(5)).listing;
  assert.equal(again.leaderRuns, 1, 'a run for the leader');
  handle({ action: 'close', listingId: again.id, started: true }, lead, mins(9));
  const third = handle({ action: 'create', raid: 'TOB', mode: 'Normal', size: 3, world: 416, leader: 'RunLeader', gear, passphrase: 'r-u-n-s' }, lead, mins(10)).listing;
  assert.equal(third.leaderRuns, 1, 'nobody joined, so no run');
  const app2 = handle({ action: 'apply', listingId: third.id, name: 'RunAlice' }, al, mins(10)).application;
  assert.equal(app2.runs, 1, 'a run for the joined player');
  assert.equal(app2.learner, false);
}

console.log('board flow OK');
