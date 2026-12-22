# MTG Swiss

An Android app for running casual Magic: The Gathering booster drafts with Swiss rounds. It replaces an older tournament app that is losing support.

## What's here

`engine/` holds the tournament rules as plain Kotlin with no Android code, so it can be tested on its own and reused by the app.

- **Event settings:** 4 to 16 players (8 by default), 1 to 4 rounds (3 by default), best of 1, 3 or 5.
- **Round 1** pairs across the table from the seats the organizer assigns (with 8 seats, 1-5, 2-6, 3-7, 4-8). With an odd count the last seat gets the bye.
- **Later rounds** go down the standings and pair each player with the highest-ranked player they haven't played. The bye goes to the lowest-ranked player who hasn't had one.
- **Results** must be entered for every match before the next round can be paired. A 0-0-0 result is rejected unless it's entered as an intentional draw.
- **Standings** follow the Magic Tournament Rules: match points, then opponents' match win rate, game win rate and opponents' game win rate, each with a 33% floor. Tied players share a rank.
- **Round clock:** 50 minutes, then a turn counter for turn 0 plus 5 extra turns.

`RealEventTest` replays a real 8-player draft and checks the final standings against what the old app showed.

## Running the tests

```
./gradlew :engine:test
```
