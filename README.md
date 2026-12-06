# Kimchi

A quiet, dark, minimal self-care app for Android. Check in with how you feel, keep a few small daily goals, write, and breathe. No pet, no confetti, no account.

<p>
<img src="docs/today.png" width="24%"> <img src="docs/check-in.png" width="24%"> <img src="docs/insights.png" width="24%"> <img src="docs/journal.png" width="24%">
</p>

## Features

**Today**
- Mood check-ins on a five-step scale (Rough to Great), optional energy level, tags (Calm, Tired, Anxious, Rested and so on, plus your own) and a note. Check in as many times a day as you like.
- Daily goals scheduled for specific days of the week (every day, weekdays, weekends or any mix). Tap to complete, hold to edit. Reorder and archive goals without losing their history.
- Rest days: mark a day as rest and nothing is expected of you. Rest days never count against you.
- Go back to previous days to fill in what you missed.
- A daily reflection prompt that opens straight into the journal.
- A consistency note ("You showed up 5 of the last 7 days") instead of a streak that resets to zero.

**Journal**
- Free writing or prompted entries (about 40 prompts, written to be plain rather than saccharine).
- Grouped by month, with full-text search.

**Breathe**
- Five rhythms: Even (5.5/5.5), Longer exhale (4/6), Box (4/4/4/4), 4-7-8, and Double inhale.
- 1, 3, 5 or 10 minutes, with a slow expanding circle, a phase countdown and light haptics. Keeps the screen on while running.

**Insights**
- 7, 30 or 90 day views: average mood, check-ins, goal completion and entries.
- Mood over time, mood by day of week, a 15-week consistency grid, per-goal completion, and which tags tend to come with better or worse days.

**Widget**
- A small home-screen widget with today's goal progress and your latest check-in. Tap to open the app.

**Settings**
- One optional daily reminder at a time you choose, skipped if you've already checked in.
- Export a full JSON backup, restore from it, or export your journal as Markdown.
- All data stays on the device. No network permission is requested.

## What shaped it

The feature set follows what people commonly say about self-care pet apps: they value gentle, no-punishment habit tracking, mood check-ins, guided breathing and reflection prompts, but many adults find the pet and pastel style childish, wish habit history and mood trends were deeper, want to schedule goals on specific days, want rest days that don't break anything, and want to be able to export their data.

## Installing

Download [`apk/kimchi-1.0.0.apk`](apk/kimchi-1.0.0.apk?raw=1) on your phone and open it. Android will ask you to allow installs from your browser or file manager the first time.

Requires Android 8.0 or newer.

## Building

```
./gradlew assembleRelease
```

The release build is signed when these environment variables are set (in CI they come from repository secrets of the same names, with the keystore base64 encoded as `KIMCHI_KEYSTORE_B64`):

- `KIMCHI_KEYSTORE` path to the keystore
- `KIMCHI_KEYSTORE_PASSWORD`
- `KIMCHI_KEY_ALIAS`
- `KIMCHI_KEY_PASSWORD`

Without them the release APK is built unsigned. Every push to `main` builds the APK in GitHub Actions and keeps the latest build as a draft release.

Built with Kotlin and Jetpack Compose. Data is a single JSON file in app-private storage.
