// Local test server for the ForgeBingo Raid Finder board. Keeps everything in memory.
// It answers the same requests the real server will, so the plugin can be built
// and tested without touching any live database.
//
//   node dev-server/server.mjs          (listens on http://127.0.0.1:8787)
//
// Every request is a POST with a JSON body {"action": "...", ...} and an
// X-Rpf-Token header that identifies the caller.
import http from 'node:http';
import { randomUUID } from 'node:crypto';
import { WORLDS } from './worlds.mjs';

const PORT = Number(process.env.PORT || 8787);
const STALE_MS = 2 * 60 * 1000; // hide a listing when its leader stops checking in
const MAX_OPEN_APPLICATIONS = 5;

export const RAIDS = {
  COX: ['Normal', 'Challenge Mode'],
  TOB: ['Entry', 'Normal', 'Hard Mode'],
  TOA: ['Entry', 'Normal', 'Expert'],
  TFA: ['Normal'],
};

// Chambers of Xeric rooms a leader can put in a layout, in the order they are met.
export const ROOMS = [
  { id: 'tekton', label: 'Tekton', kind: 'combat' },
  { id: 'vasa', label: 'Vasa', kind: 'combat' },
  { id: 'guardians', label: 'Guardians', kind: 'combat' },
  { id: 'mystics', label: 'Mystics', kind: 'combat' },
  { id: 'shamans', label: 'Shamans', kind: 'combat' },
  { id: 'muttadiles', label: 'Muttadiles', kind: 'combat' },
  { id: 'vanguards', label: 'Vanguards', kind: 'combat' },
  { id: 'vespula', label: 'Vespula', kind: 'combat' },
  { id: 'crabs', label: 'Crabs', kind: 'puzzle' },
  { id: 'ice_demon', label: 'Ice Demon', kind: 'puzzle' },
  { id: 'tightrope', label: 'Tightrope', kind: 'puzzle' },
  { id: 'thieving', label: 'Thieving', kind: 'puzzle' },
];
const ROOM_IDS = new Set(ROOMS.map((r) => r.id));
const MAX_LAYOUT_ROOMS = 12;

// Tombs of Amascut invocations, in the order the game shows them.
const inv = (group, rows) => rows.map(([label, level]) => ({
  id: label.toLowerCase().replace(/[^a-z0-9]+/g, '_').replace(/^_|_$/g, ''), label, level, group,
}));
export const INVOCATIONS = [
  ...inv('attempts', [['Try Again', 5], ['Persistence', 10], ['Softcore Run', 15], ['Hardcore Run', 25]]),
  ...inv('time', [['Walk for It', 10], ['Jog for It', 15], ['Run for It', 20], ['Sprint for It', 25]]),
  ...inv('help', [['Need Some Help?', 15], ['Need Less Help?', 25], ['No Help Needed', 40]]),
  ...inv('walk', [['Walk the Path', 50]]),
  ...inv('paths', [['Pathseeker', 15], ['Pathfinder', 40], ['Pathmaster', 50]]),
  ...inv('prayer', [['Quiet Prayers', 20], ['Deadly Prayers', 20]]),
  ...inv('restoration', [['On a Diet', 15], ['Dehydration', 30], ['Overly Draining', 15]]),
  ...inv('kephri', [['Lively Larvae', 5], ['More Overlords', 15], ['Blowing Mud', 10], ['Medic!', 15], ['Aerial Assault', 10]]),
  ...inv('zebak', [['Not Just a Head', 15], ['Arterial Spray', 10], ['Blood Thinners', 5], ['Upset Stomach', 15]]),
  ...inv('akkha', [['Double Trouble', 20], ['Keep Back', 10], ['Stay Vigilant', 15], ['Feeling Special?', 20]]),
  ...inv('baba', [['Mind the Gap!', 10], ['Gotta Have Faith', 10], ['Jungle Japes', 5], ['Shaking Things Up', 10], ['Boulderdash', 10]]),
  ...inv('wardens', [['Ancient Haste', 10], ['Acceleration', 10], ['Penetration', 10], ['Overclocked', 10], ['Overclocked 2', 10], ['Insanity', 50]]),
];
// Only one invocation from each of these groups can be on at a time.
export const EXCLUSIVE_GROUPS = ['attempts', 'time', 'help', 'paths'];
// These need another invocation switched on first.
export const REQUIRES = {
  overclocked_2: 'overclocked', insanity: 'overclocked_2',
  arterial_spray: 'not_just_a_head', blood_thinners: 'not_just_a_head',
};

/** Keeps only real invocations that can be on together. */
function cleanInvocations(v) {
  const asked = new Set(Array.isArray(v) ? v.filter((x) => typeof x === 'string') : []);
  const taken = new Set();
  const out = [];
  for (const i of INVOCATIONS) {
    if (!asked.has(i.id)) continue;
    if (EXCLUSIVE_GROUPS.includes(i.group)) {
      if (taken.has(i.group)) continue;
      taken.add(i.group);
    }
    out.push(i.id);
  }
  return out.filter((id) => !REQUIRES[id] || (out.includes(REQUIRES[id]) && (!REQUIRES[REQUIRES[id]] || out.includes(REQUIRES[REQUIRES[id]]))));
}
const raidLevel = (ids) => INVOCATIONS.filter((i) => ids.includes(i.id)).reduce((n, i) => n + i.level, 0);
const toaMode = (level) => (level >= 300 ? 'Expert' : level >= 150 ? 'Normal' : 'Entry');

// Gear comes in levels: a requirement is met by that level or any level above it
// (a party asking for Bandos takes Oathplate or Torva, not Blood moon; one asking for Eye of Ayak takes Shadow).
// Each level lists its pieces; a piece is met by any one of its item ids (ornament,
// degraded and uncharged versions count; broken ones do not).
const LADDERS = [
  // Armour is checked on body and legs: every set has both, helmets vary (Bandos has none).
  // Order from the OSRS Wiki's offensive bonuses, with the owner's calls: Blood moon is
  // below Bandos, and Karil's counts the same as Armadyl.
  { group: 'Melee armour', levels: [
    { id: 'rune', label: 'Rune', sets: [
      { label: 'Rune', pieces: [[1127, 2615, 2623, 2653, 2661, 2669, 3481, 12460, 12470, 12480, 23209, 23212, 23215, 23218, 23221],
        [1079, 1093, 2617, 2625, 2655, 2663, 2671, 3476, 3477, 3478, 3479, 3480, 3483, 3485, 12462, 12464, 12472, 12474, 12482, 12484]] },
      { label: 'Granite', pieces: [[10564], [6809]] }] },
    { id: 'dragon', label: 'Dragon', sets: [
      { label: 'Dragon', pieces: [[21892, 22242, 3140, 12414], [4087, 12415, 4585, 12416]] }] },
    { id: 'barrows', label: 'Barrows', sets: [
      { label: "Dharok's", pieces: [[4720, 4892,4893,4894,4895], [4722, 4898,4899,4900,4901]] },
      { label: "Guthan's", pieces: [[4728, 4916,4917,4918,4919], [4730, 4922,4923,4924,4925]] },
      { label: "Torag's", pieces: [[4749, 4964,4965,4966,4967], [4751, 4970,4971,4972,4973]] },
      { label: "Verac's", pieces: [[4757, 4988,4989,4990,4991], [4759, 4994,4995,4996,4997]] }] },
    { id: 'obsidian', label: 'Obsidian', sets: [{ label: 'Obsidian', pieces: [[21301], [21304]] }] },
    { id: 'bloodmoon', label: 'Blood moon', sets: [{ label: 'Blood moon', pieces: [[29022, 29043], [29025, 29045]] }] },
    { id: 'bandos', label: 'Bandos', sets: [{ label: 'Bandos', pieces: [[11832, 26718], [11834, 26719]] }] },
    { id: 'oathplate', label: 'Oathplate', sets: [
      { label: 'Oathplate', pieces: [[30753], [30756]] },
      { label: "Inquisitor's", pieces: [[24420], [24421]] }] },
    { id: 'torva', label: 'Torva', sets: [{ label: 'Torva', pieces: [[26384, 28256, 30303], [26386, 28258, 30304]] }] },
  ] },
  { group: 'Ranged armour', levels: [
    { id: 'dhide', label: "Black d'hide", sets: [
      { label: "Black d'hide", pieces: [[2503, 12381, 12385], [2497, 12383, 12387]] },
      { label: "Blessed d'hide", pieces: [[10370, 10386, 10378, 12500, 12508, 12492], [10372, 10388, 10380, 12502, 12510, 12494]] }] },
    { id: 'eclipse', label: 'Eclipse moon', sets: [{ label: 'Eclipse moon', pieces: [[29004, 29031], [29007, 29033]] }] },
    { id: 'armadyl', label: 'Armadyl', sets: [
      { label: 'Armadyl', pieces: [[11828, 26715], [11830, 26716]] },
      { label: "Karil's", pieces: [[4736, 4940,4941,4942,4943], [4738, 4946,4947,4948,4949]] }] },
    { id: 'crystal', label: 'Crystal', sets: [
      { label: 'Crystal', pieces: [[23975, 27697, 27709, 27721, 27733, 27745, 27757, 27769], [23979, 27701, 27713, 27725, 27737, 27749, 27761, 27773]] }] },
    { id: 'masori', label: 'Masori', sets: [{ label: 'Masori', pieces: [[27229, 27238], [27232, 27241]] }] },
  ] },
  { group: 'Magic armour', levels: [
    { id: 'lunar', label: 'Lunar', sets: [{ label: 'Lunar', pieces: [[9097], [9098]] }] },
    { id: 'mystic', label: 'Mystic', sets: [{ label: 'Mystic', pieces: [[4091, 4101, 4111, 23050], [4093, 4103, 4113, 23053]] }] },
    { id: 'infinity', label: 'Infinity', sets: [
      { label: 'Infinity', pieces: [[6916, 12420, 12458], [6924, 12421, 12459]] },
      { label: 'Bloodbark', pieces: [[25404], [25416]] }] },
    { id: 'dagonhai', label: "Dagon'hai", sets: [{ label: "Dagon'hai", pieces: [[24291, 27125], [24294, 27127]] }] },
    { id: 'ahrims', label: "Ahrim's", sets: [
      { label: "Ahrim's", pieces: [[4712, 4868,4869,4870,4871, 30447, 30521, 30527, 30533, 30539], [4714, 4874,4875,4876,4877, 30449, 30523, 30529, 30535, 30541]] },
      { label: 'Blue moon', pieces: [[29013, 29037], [29016, 29039]] }] },
    { id: 'virtus', label: 'Virtus', sets: [{ label: 'Virtus', pieces: [[26243, 30439], [26245, 30441]] }] },
    { id: 'ancestral', label: 'Ancestral', sets: [{ label: 'Ancestral', pieces: [[21021, 24666], [21024, 24668]] }] },
  ] },
  { group: 'Magic weapon', levels: [
    { id: 'sang', label: 'Sang', sets: [{ label: 'Sang', pieces: [[22323, 22481, 25731, 25733]] }] },
    { id: 'ayak', label: 'Eye of Ayak', sets: [{ label: 'Eye of Ayak', pieces: [[31113, 31115]] }] },
    { id: 'shadow', label: 'Shadow', sets: [{ label: 'Shadow', pieces: [[27275, 27277]] }] },
  ] },
  { group: 'Ranged weapon', levels: [
    { id: 'bofa', label: 'Bofa', sets: [{ label: 'Bofa', pieces: [[25862, 25865, 25867, 25884, 25886, 25888, 25890, 25892, 25894, 25896, 33021]] }] },
    { id: 'tbow', label: 'Tbow', raids: ['COX', 'TOB', 'TFA'], sets: [{ label: 'Tbow', pieces: [[20997]] }] },
  ] },
];

/** One tag per level: met by any set on that level or on any higher level, in full. */
function ladderTags() {
  const out = [];
  for (const ladder of LADDERS) {
    ladder.levels.forEach((lvl, i) => {
      const higher = ladder.levels.slice(i + 1);
      const top = higher.length === 0;
      // A level named after its group ("Barrows") lists every set; otherwise the other sets.
      const others = (lvl.label === lvl.sets[0].label ? lvl.sets.slice(1) : lvl.sets).map((s) => s.label);
      const notes = [];
      if (others.length) notes.push(others.join(', ') + (others.length === 1 ? ' counts' : ' count') + ' the same');
      if (!top) notes.push('Also met by: ' + higher.flatMap((h) => h.sets.map((s) => s.label)).join(', '));
      out.push({
        id: lvl.id, label: top ? lvl.label : lvl.label + '+', kind: 'item', group: ladder.group,
        ...(lvl.raids ? { raids: lvl.raids } : {}),
        groups: lvl.sets[0].pieces,
        options: [lvl, ...higher].flatMap((l) => l.sets.map((s) => s.pieces)),
        ...(notes.length ? { note: notes.join('. ') } : {}),
      });
    });
  }
  return out;
}

// Sets whose strength is a set effect or tanking, not damage: matched exactly.
const SPECIAL_SETS = [
  { id: 'void', label: 'Void', kind: 'item', group: 'Special sets', note: 'Normal or elite void top and robe',
    groups: [[8839, 24177], [8840, 24179]], options: [[[8839, 24177], [8840, 24179]], [[13072, 24178], [13073, 24180]]] },
  { id: 'elitevoid', label: 'Elite void', kind: 'item', group: 'Special sets', groups: [[13072, 24178], [13073, 24180]] },
  { id: 'justiciar', label: 'Justiciar', kind: 'item', group: 'Special sets', note: 'Tank set', groups: [[22327], [22328]] },
];

// kind: "item" (checked against items), "kc" (checked against kill count),
// "manual" (the leader judges) or "info" (just says how the party runs).
// groups: the item tag's own pieces (each met by any one of its ids).
// options: for gear levels, the pieces of this level and of every higher one;
// meeting any one of them in full meets the tag.
// raids: where the tag is offered; missing means every raid. The Fractured Archive
// gets every item tag until its gear needs are known.
export const TAGS = [
  { id: 'ffa', label: 'FFA', kind: 'info' },
  { id: 'splits', label: 'Splits', kind: 'info' },
  { id: 'learners', label: 'Learners welcome', kind: 'info' },
  { id: 'teaching', label: 'Teaching run', kind: 'info' },
  { id: 'experienced', label: 'Experienced only', kind: 'info' },
  { id: 'bis', label: 'BIS', kind: 'manual', group: 'Gear' },
  ...ladderTags(),
  ...SPECIAL_SETS,
  // Weapons that are best in different places, so not a ladder: exact items only.
  { id: 'scythe', label: 'Scythe', kind: 'item', group: 'Weapons', raids: ['COX', 'TOB', 'TFA'], groups: [[22325, 22486, 25736, 25738, 25739, 25741]] },
  { id: 'fang', label: 'Fang', kind: 'item', group: 'Weapons', raids: ['TOA', 'TFA'], groups: [[26219, 27246]] },
  { id: 'zcb', label: 'ZCB', kind: 'item', group: 'Weapons', groups: [[26374]] },
  { id: 'kc25', label: '25+ KC', kind: 'kc', kc: 25, group: 'Kill count' },
  { id: 'kc50', label: '50+ KC', kind: 'kc', kc: 50, group: 'Kill count' },
  { id: 'kc100', label: '100+ KC', kind: 'kc', kc: 100, group: 'Kill count' },
  { id: 'kc250', label: '250+ KC', kind: 'kc', kc: 250, group: 'Kill count' },
];
const tagFits = (id, raid) => {
  const tag = TAGS.find((x) => x.id === id);
  return !!tag && (!tag.raids || tag.raids.includes(raid));
};

// Roles a leader can ask for, by raid. Each applicant picks one.
export const ROLES = {
  COX: [{ id: 'mage', label: 'Mage' }, { id: 'ranger', label: 'Ranger' }, { id: 'melee', label: 'Melee' }, { id: 'prep', label: 'Prep' }],
  TOB: [{ id: 'mage', label: 'Mage' }, { id: 'ranger', label: 'Ranger' }, { id: 'melee', label: 'Melee' }, { id: 'mfrz', label: 'Melee freeze' }],
  TOA: [{ id: 'mage', label: 'Mage' }, { id: 'ranger', label: 'Ranger' }, { id: 'melee', label: 'Melee' }],
  TFA: [{ id: 'mage', label: 'Mage' }, { id: 'ranger', label: 'Ranger' }, { id: 'melee', label: 'Melee' }],
};

const listings = new Map(); // id -> listing
const applications = new Map(); // id -> application
// Finished runs by token: { runs, lastRunAt }.
const runs = new Map();
const runsOf = (token) => runs.get(token)?.runs ?? 0;

class Refused extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}
const refuse = (status, message) => {
  throw new Refused(status, message);
};

const cleanName = (v) => {
  const s = String(v ?? '').trim();
  if (!/^[A-Za-z0-9 _-]{1,12}$/.test(s)) refuse(400, 'Log in to the game first.');
  return s;
};
const cleanIds = (v, max) =>
  Array.isArray(v) ? v.slice(0, max).map((n) => (Number.isInteger(n) && n > 0 && n < 100000 ? n : -1)) : [];
// bank: only the banked items that match a tag, which is all the plugin sends.
const cleanGear = (g) => ({ worn: cleanIds(g?.worn, 14), inv: cleanIds(g?.inv, 28), bank: cleanIds(g?.bank, 60) });
const cleanInt = (v, lo, hi, fallback) => (Number.isInteger(v) && v >= lo && v <= hi ? v : fallback);

function sweep(now) {
  for (const [id, l] of listings) {
    if (now - l.heartbeat > 60 * 60 * 1000) {
      listings.delete(id);
      for (const [aid, a] of applications) if (a.listingId === id) applications.delete(aid);
    }
  }
}
const live = (l, now) => now - l.heartbeat <= STALE_MS;

function publicListing(l, token) {
  const mine = l.owner === token;
  const apps = [...applications.values()].filter((a) => a.listingId === l.id);
  const app = apps.find((a) => a.owner === token);
  // The leader, then everyone who came in through the board, in the order they joined.
  const memberNames = [l.leader, ...apps.filter((a) => a.status === 'joined').sort((x, y) => x.joinedAt - y.joinedAt).map((a) => a.name)];
  // Who has taken each role: accepted and joined players.
  const roleHolders = {};
  for (const a of apps) if (a.role && (a.status === 'accepted' || a.status === 'joined')) roleHolders[a.role] = a.name;
  const members = Math.max(l.members, memberNames.length);
  return {
    id: l.id, raid: l.raid, mode: l.mode, size: l.size, world: l.world, region: WORLDS[l.world] ?? '',
    members, memberNames, roles: l.roles, roleHolders, full: members >= l.size,
    layout: l.layout, invocations: l.invocations, raidLevel: l.raidLevel,
    leader: l.leader, tags: l.tags, gear: l.gear, createdAt: l.createdAt, age: Math.max(0, Math.floor((Date.now() - l.createdAt) / 1000)), mine,
    myApplication: app ? app.status : null,
    leaderRuns: runsOf(l.owner),
  };
}
const publicApplication = (a) => ({ id: a.id, listingId: a.listingId, name: a.name, gear: a.gear, role: a.role ?? null, status: a.status,
  learner: !!a.learner, runs: runsOf(a.owner) });

const actions = {
  tags: () => ({
    tags: TAGS, raids: RAIDS, rooms: ROOMS, invocations: INVOCATIONS,
    exclusiveGroups: EXCLUSIVE_GROUPS, requires: REQUIRES, worlds: WORLDS, roles: ROLES,
  }),

  // Like the live board: one shared view (no caller details, no full parties, no gear).
  list: (b, token, now) => ({
    listings: [...listings.values()]
      .filter((l) => live(l, now) && (!b.raid || l.raid === b.raid))
      .sort((x, y) => y.createdAt - x.createdAt)
      .map((l) => publicListing(l, 'shared-board-view'))
      // A full party leaves the board until a place opens; its members see it through "status".
      .filter((l) => !l.full)
      .map(({ gear, mine, myApplication, ...rest }) => rest),
  }),

  // One party, with the leader's gear, when the plugin opens it.
  listing: (b, token, now) => {
    const l = listings.get(b.listingId);
    if (!l || !live(l, now)) refuse(404, 'That listing has closed.');
    return { listing: publicListing(l, 'shared-board-view') };
  },

  create: (b, token, now) => {
    if (!RAIDS[b.raid]) refuse(400, 'Pick a raid.');
    // Tombs of Amascut: the mode follows from the invocations, as it does in the game.
    const invocations = b.raid === 'TOA' ? cleanInvocations(b.invocations) : [];
    const level = raidLevel(invocations);
    const mode = b.raid === 'TOA' ? toaMode(level) : b.mode;
    if (!RAIDS[b.raid].includes(mode)) refuse(400, 'Pick a mode.');
    // Chambers of Xeric: challenge mode always has the same rooms, so only normal raids carry a layout.
    const layout = b.raid === 'COX' && mode === 'Normal' && Array.isArray(b.layout)
      ? b.layout.filter((r) => ROOM_IDS.has(r)).slice(0, MAX_LAYOUT_ROOMS) : [];
    // The leader chooses the world the party meets on; it must be a real one.
    if (!Number.isInteger(b.world) || !WORLDS[b.world]) refuse(400, 'Pick a world.');
    if (!/^[A-Za-z0-9-]{4,80}$/.test(String(b.passphrase ?? ''))) refuse(400, 'Party could not be created.');
    for (const [id, l] of listings) if (l.owner === token) listings.delete(id); // one listing each
    const l = {
      id: randomUUID(), owner: token, raid: b.raid, mode, layout, invocations, raidLevel: level,
      size: cleanInt(b.size, 2, 100, 5), members: 1, world: b.world,
      leader: cleanName(b.leader), tags: [...new Set(Array.isArray(b.tags) ? b.tags : [])].filter((t) => tagFits(t, b.raid)).slice(0, 10),
      roles: [...new Set(Array.isArray(b.roles) ? b.roles : [])].filter((r) => ROLES[b.raid].some((x) => x.id === r)),
      gear: cleanGear(b.gear), passphrase: String(b.passphrase), createdAt: now, heartbeat: now,
    };
    listings.set(l.id, l);
    return { listing: publicListing(l, token) };
  },

  // Leader check-in: keeps the listing alive and returns who has applied.
  heartbeat: (b, token, now) => {
    const l = listings.get(b.listingId);
    if (!l || l.owner !== token) refuse(404, 'That listing has closed.');
    l.heartbeat = now;
    l.members = cleanInt(b.members, 1, 100, l.members);
    return {
      listing: publicListing(l, token),
      applications: [...applications.values()]
        .filter((a) => a.listingId === l.id && a.status !== 'declined' && a.status !== 'kicked')
        .sort((x, y) => x.createdAt - y.createdAt).map(publicApplication),
    };
  },

  close: (b, token, now) => {
    const l = listings.get(b.listingId);
    if (l && l.owner === token) {
      // Closing because the raid started counts a finished run for the leader and everyone
      // who joined: only when someone joined, the listing is 2+ minutes old, and once per
      // player every 15 minutes.
      const joined = [...applications.values()].filter((a) => a.listingId === l.id && a.status === 'joined');
      if (b.started === true && joined.length && now - l.createdAt >= 2 * 60 * 1000) {
        for (const owner of new Set([l.owner, ...joined.map((a) => a.owner)])) {
          const r = runs.get(owner);
          if (!r) runs.set(owner, { runs: 1, lastRunAt: now });
          else if (now - r.lastRunAt >= 15 * 60 * 1000) runs.set(owner, { runs: r.runs + 1, lastRunAt: now });
        }
      }
      listings.delete(l.id);
      for (const [aid, a] of applications) if (a.listingId === l.id) applications.delete(aid);
    }
    return { ok: true };
  },

  apply: (b, token, now) => {
    const l = listings.get(b.listingId);
    if (!l || !live(l, now)) refuse(404, 'That listing has closed.');
    if (l.owner === token) refuse(400, 'That is your own listing.');
    const mine = [...applications.values()].filter((a) => a.owner === token);
    const existing = mine.find((a) => a.listingId === l.id);
    if (existing) return { application: publicApplication(existing) };
    if (mine.filter((a) => a.status === 'pending').length >= MAX_OPEN_APPLICATIONS) refuse(429, 'You have too many open applications.');
    // When the leader asked for roles, the applicant picks one that is still open.
    let role = null;
    if (l.roles.length) {
      if (!l.roles.includes(b.role)) refuse(400, 'Pick a role.');
      const taken = [...applications.values()].some((x) => x.listingId === l.id && x.role === b.role && (x.status === 'accepted' || x.status === 'joined'));
      if (taken) refuse(409, 'Someone already has that role.');
      role = b.role;
    }
    const a = {
      id: randomUUID(), owner: token, listingId: l.id, name: cleanName(b.name),
      gear: cleanGear(b.gear), role, status: 'pending', createdAt: now, learner: b.learner === true,
    };
    applications.set(a.id, a);
    return { application: publicApplication(a) };
  },

  withdraw: (b, token) => {
    // By id, or by listing when the client does not know the id yet.
    const a = applications.get(b.applicationId)
      ?? [...applications.values()].find((x) => x.owner === token && x.listingId === b.listingId);
    // A declined or removed player's record stays, so they cannot simply apply again.
    if (a && a.owner === token && a.status !== 'declined' && a.status !== 'kicked') applications.delete(a.id);
    return { ok: true };
  },

  decide: (b, token) => {
    const a = applications.get(b.applicationId);
    const l = a && listings.get(a.listingId);
    if (!a || !l || l.owner !== token) refuse(404, 'That application is gone.');
    if (a.status !== 'pending') refuse(400, 'That application has already been answered.');
    if (b.accept && a.role) {
      const taken = [...applications.values()].some((x) => x !== a && x.listingId === l.id && x.role === a.role && (x.status === 'accepted' || x.status === 'joined'));
      if (taken) refuse(409, 'Someone already has that role.');
    }
    a.status = b.accept ? 'accepted' : 'declined';
    return { application: publicApplication(a) };
  },

  // The accepted player tells the board they have joined the party.
  joined: (b, token, now) => {
    const a = applications.get(b.applicationId);
    if (!a || a.owner !== token) refuse(404, 'That application is gone.');
    if (a.status === 'accepted') {
      a.status = 'joined';
      a.joinedAt = now;
    }
    return { application: publicApplication(a) };
  },

  // The leader removes someone they accepted, whether or not they have joined yet.
  kick: (b, token) => {
    const a = applications.get(b.applicationId);
    const l = a && listings.get(a.listingId);
    if (!a || !l || l.owner !== token) refuse(404, 'That application is gone.');
    if (a.status === 'accepted' || a.status === 'joined') a.status = 'kicked';
    return { application: publicApplication(a) };
  },

  // Applicant check-in: the party passphrase is only handed over once accepted.
  status: (b, token, now) => ({
    applications: [...applications.values()]
      .filter((a) => a.owner === token)
      .map((a) => {
        const l = listings.get(a.listingId);
        const out = publicApplication(a);
        if (!l || !live(l, now)) out.status = 'closed';
        else if (a.status === 'accepted' || a.status === 'joined') out.passphrase = l.passphrase;
        if (l) out.listing = publicListing(l, token);
        return out;
      }),
  }),
};

export function handle(body, token, now = Date.now()) {
  sweep(now);
  if (!/^[A-Za-z0-9-]{16,64}$/.test(token ?? '')) refuse(401, 'Missing token.');
  const fn = actions[body?.action];
  if (!fn) refuse(400, 'Unknown action.');
  return fn(body, token, now);
}

export function reset() {
  listings.clear();
  applications.clear();
  runs.clear();
}

export function start(port = PORT) {
  const server = http.createServer((req, res) => {
    const send = (status, obj) => {
      res.writeHead(status, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify(obj));
    };
    if (req.method !== 'POST') return send(405, { error: 'POST only.' });
    let raw = '';
    req.on('data', (c) => {
      raw += c;
      if (raw.length > 20000) req.destroy();
    });
    req.on('end', () => {
      try {
        send(200, handle(JSON.parse(raw || '{}'), req.headers['x-rpf-token']));
      } catch (e) {
        if (e instanceof Refused) send(e.status, { error: e.message });
        else send(400, { error: 'Bad request.' });
      }
    });
  });
  server.listen(port, '127.0.0.1', () => console.log(`ForgeBingo Raid Finder test server on http://127.0.0.1:${port}`));
  return server;
}

if (process.argv[1] && import.meta.url.endsWith(process.argv[1].split(/[\\/]/).pop())) start();
