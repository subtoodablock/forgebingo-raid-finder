# ForgeBingo Raid Finder: rules for editing

This repository is the **ForgeBingo Raid Finder** RuneLite plugin: a party panel
with tile pings, plus a board for finding raid groups. It is a **different plugin**
from the **ForgeBingo** clan-bingo plugin, even though both carry the ForgeBingo
name and their boards share one Supabase project. Keep them apart.

## The two plugins

| | ForgeBingo Raid Finder (this repo) | ForgeBingo (the bingo plugin) |
|---|---|---|
| Code | here | the ForgeBingo repo, `plugin/` |
| Java package | `com.forgebingo.raidfinder` | `com.forgebingo` |
| Settings group | `forgebingoraidfinder` | `forgebingo` |
| Party messages | `RpfBatchedChange`, `RpfTilePing`, `RpfRaidStats` | none |
| Server | edge function `raid-finder-api` | edge function `plugin-api` |
| Database | schema `raidfinder`, via `public.raidfinder_api` only | the bingo tables |

## Rules

1. **Never share code, names or settings with the bingo plugin.** Keep the package,
   the settings group and the `Rpf` party message names. Renaming any of them after
   release also wipes players' saved settings.
2. **The board talks only to `raid-finder-api`.** Never call `plugin-api`, and never
   add Raid Finder routes to it.
3. **Server code lives in the ForgeBingo repo, branch `raid-finder-server`**
   (`supabase/migrations/*_raid_finder.sql`, `supabase/functions/raid-finder-api/`,
   `supabase/tests/raid_finder_test.sql`). `dev-server/` here is only the local test
   copy: when a board rule, tag, role, invocation or world changes, change both, so
   they keep matching.
4. **The database side stays in its own schema.** Only `raidfinder.*` and
   `public.raidfinder_api`. No foreign keys to or from bingo tables, and the
   `raidfinder` schema is never exposed to the site's API. (A table linked to two
   bingo tables once broke every bingo page.)
5. **Live database changes need the owner's explicit "Apply it".** After applying,
   run `supabase/tests/raid_finder_test.sql` (it rolls back) and
   `node dev-server/live-smoke.mjs <board address>` (it cleans up), then check the
   logs for new errors.
6. **Keep polling gentle.** The board shares its server allowance with the bingo
   plugin. Do not lower the intervals in `BoardController` (list 20 s, status 15 s,
   check-in 20 s, or 45 s hidden) without checking usage first.
7. **Before every push:** `gradlew test` and `node dev-server/smoke.mjs` must pass.
   Check visible changes with `gradlew preview`.
8. **This repository is public.** No local paths, emails, keys or tokens in files or
   commits. Commits use the GitHub no-reply address set in this repo's git config.
9. **Imported code:** the files from Hub Party Panel (`party/`, the party half of
   the plugin class and `PartyView`) keep their BSD 2-Clause notices.
10. **The icon** comes from `scripts/draw-icon.ps1`: the ForgeBingo blood drop on
    crossed swords, which the owner chose. It is 15x15 art saved on a 16x16 canvas,
    because RuneLite shows sidebar icons at exactly 16x16.

## Owner's product decisions

- No chat between players. Leaders say what they need with tags only.
- The board's look follows the game's own raid boards (stone frame, party list,
  party page).
- The plugin must also work as a plain party panel, without the board.
