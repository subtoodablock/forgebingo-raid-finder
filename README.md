# ForgeBingo Raid Finder

A RuneLite plugin by ForgeBingo: a party panel (live gear, inventory, prayers,
stats and tile pings) plus an opt-in bulletin board for finding raid groups
(Chambers of Xeric, Theatre of Blood, Tombs of Amascut, The Fractured Archive).

Status: in development. The board is live on the ForgeBingo server (its own
separate area, apart from the bingo). Not on the Plugin Hub yet.

## What it does

- **Board tab.** Browse groups, filter by raid, post your own. A listing shows
  the raid, mode, "3/5" players, world and the leader's requirement tags.
- **Tags.** Leaders pick from a fixed list (BIS, Scythe, Tbow, Torva, ZCB,
  Shadow, Fang, Bofa, 25+/50+/100+/250+ KC). Each tag shows a tick or cross
  against your own worn and carried items, and against each applicant's.
  There is no chat and no free text.
- **Raid details.** The board is drawn in the style of the game's own party
  boards. Four raids: Chambers of Xeric, Theatre of Blood, Tombs of Amascut and
  The Fractured Archive (normal only).
  - Chambers, normal mode: the leader builds the room layout by clicking rooms
    in order, or presses "Use scouted" to fill it in from the raid they have
    scouted (read from RuneLite's Chambers of Xeric plugin). Challenge mode has
    no layout.
  - Theatre: Entry, Normal or Hard Mode.
  - Tombs: the leader sets invocations on a grid like the game's. The raid
    level and mode (Entry, Normal, Expert) follow from them, with the game's
    rules on which invocations can be on together.
- **Apply and accept.** Applying sends your name, worn items, inventory and
  raid kill count to the leader. The leader accepts or declines. Once accepted
  you get a "Join party" button; one click puts you in the leader's RuneLite party.
- **Members and removing.** A party's page has tabs (Details, Members, and
  Invocations for Tombs). The leader's Members tab lists who is in the party and
  who wants to join, with a cross to remove anyone. A removed player's plugin
  leaves the RuneLite party and they cannot apply to that listing again. This is
  a soft removal: RuneLite parties have no kick, so someone who copied the
  passphrase by other means could rejoin the RuneLite party by hand.
- **How it runs and roles.** Leaders can say FFA, Splits, Learners welcome or
  Experienced only, and ask for roles (for example Mage, Ranger, Melee freeze).
  Applicants pick an open role; one player per role.
- **Requirement tags fit the raid.** Shadow and Fang only for Tombs, Scythe and
  Tbow for Chambers and Theatre. The Fractured Archive offers every tag until its
  gear needs are known.
- **Bank items.** When the bank is open, the plugin remembers which requirement
  items are in it (only those, per account). They count as met, marked "in bank".
- **Applicants at a glance.** Names are green when every checked requirement is
  met and red when one is missing. The leader's plugin looks up kill counts on
  the hiscores itself instead of trusting the applicant.
- **Region filter.** All regions with yours first, or one region at a time.
- **Hiding.** Hide a leader from their party page, or an applicant from the
  Members tab. Undo it in the plugin's settings (Hidden players).
- **Listings close themselves.** A full party leaves the board until a place
  opens. Chambers and Theatre listings are taken down when the raid starts
  (the game's start message for Chambers, the party status for Theatre).
- **After a restart** the board offers to put your listing back up.
- **Tombs check.** The game only exposes the total raid level, so Make party
  compares the invocation grid against it and says if they differ.
- **Presets.** Make party remembers the last settings you posted for each raid
  and fills them in. The Presets button saves named presets (up to 20: raid,
  mode, size, world, requirements, roles and Tombs invocations, never a Chambers
  layout) and loads one with a click. Stored in RuneLite's settings on your PC.
- **Notifications.** Leaders are told when someone applies; applicants when they
  are accepted or removed (through RuneLite's notification settings).
- **Party panel on its own.** The Party tab has Make party, Join party (type a
  passphrase), Rejoin last party, a click-to-copy passphrase and Leave, so the
  plugin works as a party panel without ever turning the board on. With the
  board off, the plugin opens on this tab.
- **Tile pings.** Hold Alt (changeable) and click a tile; the party sees it
  outlined in your colour for two seconds, with a sound. Its own message type,
  so RuneLite's Party plugin is not needed (it is off by default and its ping
  key starts unset).
- **Icons.** A crown for the party leader and a badge per role (Mage hat,
  Ranger arrow, Melee sword, Melee-freeze snowflake, Prep potion). A green or
  red dot on each listing says whether you meet its requirements.
- **Party tab.** One card per member with HP, prayer, spec, run energy and
  world, expanding to inventory, equipment, prayers and skills. The listing's
  item tags show as ticks under each member.

## Try it

    node dev-server/server.mjs        start the test server (port 8787)
    node dev-server/smoke.mjs         test the server's rules
    gradlew test                      unit tests
    gradlew preview --args="Leader"   the board on its own, as a made-up player
    gradlew run                       RuneLite with the plugin loaded

Run two previews with different names to play leader and applicant. In the real
client, turn on "Use the board server" in the plugin's settings (or press the
button in the panel).

## Layout

| Path | What |
| --- | --- |
| `src/main/java/com/forgebingo/raidfinder/core` | Server messages, the HTTP client, tag checks. No RuneLite code. |
| `.../board` | Board logic: polling, post, apply, accept, join. |
| `.../ui` | Board screens, the two-tab panel, the party tab. |
| `.../party` | Member cards, imported from Hub Party Panel. |
| `dev-server` | In-memory test server. The real server must answer the same requests. |

## Before release

- Build the real server and change the default address in `ForgeBingoRaidFinderConfig`.
- Test the party cards with two accounts in the same party.
- Pick the final name and icon.

## Credits

The party member cards (`com.forgebingo.raidfinder.party`, and the party half of the
plugin class and `PartyView`) come from
[Hub Party Panel](https://github.com/TheStonedTurtle/party-panel) by
TheStonedTurtle and contributors, BSD 2-Clause. Their copyright notices are kept
in each file. `scripts/import-party-panel.mjs` is how the files were brought in.
