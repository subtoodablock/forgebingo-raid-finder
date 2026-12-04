// One-off import of the member-card code from Hub Party Panel
// (https://github.com/TheStonedTurtle/party-panel, BSD 2-Clause).
// Copies data/ and ui/ into com.forgebingo.raidfinder.party, keeping every licence header.
// Usage: node scripts/import-party-panel.mjs <path to party-panel checkout>
import fs from 'node:fs';
import path from 'node:path';

const src = process.argv[2];
if (!src) throw new Error('pass the party-panel checkout path');
const here = path.resolve(path.dirname(new URL(import.meta.url).pathname.replace(/^\/([A-Za-z]:)/, '$1')), '..');
const javaIn = path.join(src, 'src/main/java/thestonedturtle/partypanel');
const resIn = path.join(src, 'src/main/resources/thestonedturtle/partypanel');
const javaOut = path.join(here, 'src/main/java/com/forgebingo/raidfinder/party');
const resOut = path.join(here, 'src/main/resources/com/forgebingo/raidfinder/party');

const skip = new Set(['ControlsPanel.java', 'PartyPanel.java', 'PartyPanelPlugin.java', 'PartyPanelConfig.java', 'PartyReminderOverlay.java']);

function walk(dir, out = []) {
  for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
    const p = path.join(dir, e.name);
    if (e.isDirectory()) walk(p, out); else out.push(p);
  }
  return out;
}

let n = 0;
for (const f of walk(javaIn)) {
  if (skip.has(path.basename(f))) continue;
  let text = fs.readFileSync(f, 'utf8');
  text = text
    .split('import thestonedturtle.partypanel.PartyPanelPlugin;').join('import com.forgebingo.raidfinder.party.PartyConstants;')
    .split('import thestonedturtle.partypanel.PartyPanelConfig;').join('import com.forgebingo.raidfinder.party.PartyCardSettings;')
    .split('thestonedturtle.partypanel').join('com.forgebingo.raidfinder.party')
    .split('PartyPanelPlugin.').join('PartyConstants.')
    .split('PartyPanelConfig').join('PartyCardSettings')
    .split('PartyBatchedChange').join('RpfBatchedChange');
  let rel = path.relative(javaIn, f).split('PartyBatchedChange').join('RpfBatchedChange');
  const dest = path.join(javaOut, rel);
  fs.mkdirSync(path.dirname(dest), { recursive: true });
  fs.writeFileSync(dest, text);
  n++;
}
for (const f of walk(resIn)) {
  if (path.basename(f) === 'icon.png') continue;
  const dest = path.join(resOut, path.relative(resIn, f));
  fs.mkdirSync(path.dirname(dest), { recursive: true });
  fs.copyFileSync(f, dest);
  n++;
}
console.log('copied', n, 'files');
