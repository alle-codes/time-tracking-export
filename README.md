# Time Tracking Export

A RuneLite plugin that writes the built-in **Time Tracking** plugin's farming patch and bird house data to a local
file as it changes, so tools outside the client can show up-to-date timers.

## Why

Time Tracking keeps what it sees in memory. RuneLite saves that to its own config file only every five minutes (and
when the client closes), so a timer shown outside the client can be minutes behind what you just planted or
harvested. This plugin writes the same data out within about a second of each change.

It reads nothing from the game itself. It copies what Time Tracking has already recorded, and it needs Time Tracking
to be enabled.

## What it writes

One file, rewritten whenever the data changes:

    <home>/.runelite/plugin-data/time-tracking-export/timetracking.properties

It is a Java properties file using the same keys as RuneLite's own profile config, so anything that can read one can
read the other:

    rsprofile.rsprofile.AbCd1234.displayName=Zezima
    rsprofile.rsprofile.AbCd1234.type=STANDARD
    timetracking.rsprofile.AbCd1234.11062.4774=32\:1700000000
    timetracking.rsprofile.AbCd1234.11062.4774.compost=ULTRACOMPOST
    timetracking.rsprofile.AbCd1234.birdhouse.1626=24\:1700000100
    timetracking.rsprofile.AbCd1234.autoweed=2

- `timetracking.<profile>.<region>.<varbit>` is a farming patch: its state value and the time (Unix seconds) Time
  Tracking last saw it.
- `timetracking.<profile>.birdhouse.<varp>` is a bird house space: its state value and the time it last changed.
- The other `timetracking.<profile>.*` keys are the per-account values Time Tracking stores alongside them (compost,
  protection, autoweed, the farming tick offset, and so on).
- `rsprofile.<profile>.displayName` and `.type` say which account a profile is.

Every account RuneLite knows about is included, sorted, so the same data always produces the same file. The file is
replaced in one step, so a reader never sees a half-written copy.

## Privacy

The file stays on your computer. The plugin makes no network requests and has no settings. Apart from the display
names of your own accounts, which RuneLite's config already holds, the file contains nothing that identifies you:
account and login hashes are not written.

## Limits

- It can only export what Time Tracking has seen, which means patches you have visited in this client.
- There is nothing to configure. To stop exporting, turn the plugin off; the file is left as it was.
