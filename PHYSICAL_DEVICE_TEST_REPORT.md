# PokéRealm 1.0.0 — Physical-Device Regression Test Report

**Application:** PokéRealm (`com.aistudio.pokerealm.vnxkpq`)  
**Target Version:** `1.0.0` (`versionCode = 4`)  
**Execution Date:** *Pending — No physical device connected in build container*  
**Device(s) Tested:** *None (fill in model, Android version, API level, RAM)*  
**APK Tested:** *`release/PokéRealm-1.0.0.apk` (awaiting permanent release signing)*  
**Summary:** **0 PASS / 0 FAIL / 30 NOT RUN**

> No physical Android device, Android emulator, or ADB access is available in the headless build container. Every scenario below is marked **`NOT RUN`** and must be executed manually on real Android hardware using the signed `1.0.0` APK before public distribution.

---

## 30-Scenario Regression Checklist

| Test ID | Scenario | Preconditions | Steps | Expected Result | Actual Result | Status | Evidence / Notes |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **PD-01** | Fresh installation | Device running Android 7.0+ (API 24+); no prior install | Download signed `PokéRealm-1.0.0.apk`, verify `SHA256SUMS.txt`, sideload via Files app | Installs cleanly with app label `PokéRealm` and custom adaptive icon | — | **NOT RUN** | — |
| **PD-02** | Existing installation & update | Prior release-signed build installed with saved progress | Install signed `1.0.0` (`versionCode = 4`) APK over existing build | Updates in-place; Room migrations (`1 → 7`) preserve trainer, party, bag & world state | — | **NOT RUN** | — |
| **PD-03** | First launch & splash | Fresh install | Launch PokéRealm from Android launcher | Edge-to-edge splash renders cleanly; auth/welcome screen displays without crashes | — | **NOT RUN** | — |
| **PD-04** | Starter selection & reset guard | New Guest save, then existing save | Enter trainer name, choose starter, confirm; later attempt New Journey | Starter added to party; attempting New Journey with existing save shows reset confirmation dialog | — | **NOT RUN** | — |
| **PD-05** | Pokémon capture & ownership | Active wild battle with Poké/Great/Ultra Balls | Throw ball during wild battle | Ball quantity decrements atomically; caught Pokémon added to party (or PC if 6/6) & Pokédex updated | — | **NOT RUN** | — |
| **PD-06** | Pokémon healing & rapid potion taps | Damaged Pokémon in party & multiple Potions; also 1 full-HP Pokémon | Rapidly tap Potion on damaged Pokémon; tap Potion on full-HP Pokémon | HP increases accurately with zero stale overwrite; exact potion count deducted; full-HP use blocked | — | **NOT RUN** | — |
| **PD-07** | Inventory & shop transactions | Open Poké Mart with sufficient & insufficient coins | Purchase items, test rapid taps, try purchasing over budget | Coins & inventory update atomically; insufficient-coin purchase rejected; no negative balances | — | **NOT RUN** | — |
| **PD-08** | Battle initiation & completion | Exploring tall grass / trainer tile | Trigger wild & trainer battles; win, flee (wild), and faint | Turn order respects speed/priority; PP & accuracy tracked; battle exits cleanly with XP/coin rewards | — | **NOT RUN** | — |
| **PD-09** | Type effectiveness & STAB | Party Pokémon with diverse move types | Use super-effective, not-very-effective, immune & STAB moves | Damage multipliers & combat feedback messages match 18×18 type chart | — | **NOT RUN** | — |
| **PD-10** | Move learning & replacement | Pokémon at threshold level with 4 existing moves | Level up Pokémon to learn a new move; test replace & decline | 4-move replacement modal appears; chosen slot updates (or current moves preserved on decline) | — | **NOT RUN** | — |
| **PD-11** | Evolution & branching evolution | Eligible Pokémon (level, item, friendship & branching e.g. Eevee) | Trigger standard and branching evolutions | Correct evolution path prompt displayed; species, stats & Pokédex update; item consumed once | — | **NOT RUN** | — |
| **PD-12** | Story progression & region unlocking | Classic Story Mode active | Attempt locked region before boss defeat; defeat boss, revisit gate | Locked region blocked until required boss defeated; unlocks persistently after victory | — | **NOT RUN** | — |
| **PD-13** | Boss challenges & one-time rewards | Regional boss available | Defeat boss; revisit/re-challenge boss | Badge & one-time reward awarded once; no duplicate badge or exploit on replay | — | **NOT RUN** | — |
| **PD-14** | Adventure exploration | Open Adventure Mode active | Move across interconnected biomes, enter houses, check World Map Atlas | Smooth D-Pad/tap-to-walk, accurate collision, working transitions & enterable interiors | — | **NOT RUN** | — |
| **PD-15** | NPC schedules & soft-lock guard | Open Adventure Mode with scheduled NPCs | Visit NPCs at active/inactive hours; test quest-ready NPC | NPC visibility follows real-world time; quest-ready NPCs remain accessible to prevent soft-locks | — | **NOT RUN** | — |
| **PD-16** | Weather transitions | Open Adventure Mode overworld | Observe weather shifts across session & in battle | Weather transitions independently of device clock; atmospheric particles & battle effects apply | — | **NOT RUN** | — |
| **PD-17** | Real-world clock & timezone changes | Device clock visible | Compare in-game clock to device time; change device timezone in Android Settings | In-game clock matches local device time (`Morning`/`Day`/`Evening`/`Night`) and updates immediately | — | **NOT RUN** | — |
| **PD-18** | Date & manual time changes | Android Settings → Date & time | Advance/rewind device date/time and resume app | Broadcast receiver & lifecycle refresh sync clock accurately without crashes or stuck spawns | — | **NOT RUN** | — |
| **PD-19** | Dungeon puzzles & treasure chests | Dungeon containing switches, key doors, boulders & chests | Solve puzzle; double-tap treasure chest during opening animation | Puzzle unlocks path persistently; chest opens once; double-tap grants zero duplicate loot | — | **NOT RUN** | — |
| **PD-20** | Quests & reward double-tap guard | Completable quest available | Claim quest reward with rapid double-tap; restart app | Reward granted exactly once; quest remains marked completed after restart | — | **NOT RUN** | — |
| **PD-21** | Local save persistence | Make progress (coins, items, catches, location) | Trigger manual save & auto-save; force-close & relaunch | All trainer stats, inventory, party, quests & coordinates match pre-close values | — | **NOT RUN** | — |
| **PD-22** | Offline operation | Enable Airplane Mode | Launch app in Guest & signed-in cached mode; browse Pokédex, battle, explore | App stays responsive; cached Pokédex/saves load cleanly; pending cloud sync flagged | — | **NOT RUN** | — |
| **PD-23** | Network recovery | Resume network after offline play (PD-22) | Disable Airplane Mode and observe sync indicator | ConnectivityMonitor triggers retry; queued cloud sync uploads cleanly | — | **NOT RUN** | — |
| **PD-24** | Firebase Google Sign-In | Release SHA-1/SHA-256 registered in Firebase Console | Tap Sign in with Google on Welcome screen (and Guest account link in Trainer tab) | Credential Manager completes sign-in cleanly; Firebase user session persists across restart | — | **NOT RUN** | — |
| **PD-25** | Cloud save synchronization | Signed-in Google account with large roster/Pokédex | Save to cloud; sign in on a second device (or fresh reinstall) | Chunked Firestore payload restores profile, badges, bag, party, Pokédex & Adventure state | — | **NOT RUN** | — |
| **PD-26** | Sync conflict handling | Divergent local & cloud `syncVersion` states | Trigger sync on conflict; test both `Use Cloud Save` and `Keep Local` | `SyncConflictDialog` appears; selected resolution applies accurately with zero data corruption | — | **NOT RUN** | — |
| **PD-27** | Sign-out & backup safety | Signed-in account with unsynced local changes | Attempt sign-out offline (backup failure) and online; verify account switching | Unsynced backup failure warns user safely; switching accounts isolates local save data | — | **NOT RUN** | — |
| **PD-28** | Credits screen & external links | Open **Settings → About & Legal → Credits & Acknowledgements** | Verify Free API Server, PokéAPI & Pokémon sections; tap both HTTPS links; scroll to bottom | Both links launch external browser (`https://free-api-server.vercel.app/` & `https://pokeapi.co/`); scrolling smooth in light & dark themes | — | **NOT RUN** | — |
| **PD-29** | Back navigation & screen rotation | Navigate nested screens (Settings → Credits, Store, House, Battle) | Press hardware/gesture Back; rotate portrait ↔ landscape (and split-screen/tablet if available) | Back pops one level cleanly (Credits → Settings → main); no state loss or layout clipping on rotation | — | **NOT RUN** | — |
| **PD-30** | Low-memory & process termination | Mid-session & during reward/save flow | Background app for extended period, trigger process death (`Don't keep activities` / low memory), resume | App restores gracefully without crashes, duplicate rewards, or corrupted Room database | — | **NOT RUN** | — |
