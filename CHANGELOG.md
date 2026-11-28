# Changelog

All notable changes to PwR Flow are listed here. Versions follow [Semantic Versioning](https://semver.org/).

## [1.7.2] - 2026-11-28

### Added
- "Today's plan" home screen widget: up to three subjects with studied vs planned time; tap to
  open the weekly plan
- Export to Excel (CSV): daily summary with minutes per subject, all sessions, or practice exam
  sections; opens in Excel, Google Sheets and Numbers with Turkish characters intact
- One-time tips on the timer, tasks, stats, exams and plan screens; "Show tips again" in settings

## [1.7.0] - 2026-11-28

### Planning
- Weekly study plan: minutes per subject for each day, copy a day to weekdays or to every day
- "Today's plan" on the timer screen compares the plan with what you studied; tap a subject to
  pick it for the next session
- Recurring tasks: once, every day or every week; they come back on their own

### Motivation
- Weekly quests (Monday to Sunday, 50 XP each) next to the daily ones

### Practice exams
- Subject analysis: last net, change since the previous exam, average and best for each section,
  with the weakest section highlighted
- The net chart can show a single section

### Data
- Database schema 4 and backup schema 4 (plan and repeat rules); older backups still import

## [1.6.0] - 2026-11-28

### Focus
- Duration presets (25/5, 50/10, 90/15) on the timer screen
- Hard mode allows at most 2 pauses per session
- Background sounds during focus: white, pink or brown noise, generated on the device; they stop
  on pause, on breaks, and when a call or another app takes the audio

### Tasks and history
- Tasks can be edited and linked to a subject; picking a task also picks its subject
- Optional due dates; tasks are sorted by due date and overdue ones are highlighted
- Manual sessions can be edited; timed sessions can change their subject

### App
- Theme choice in settings: system, light or dark
- First launch asks for all timer permissions on one screen
- Tablets and landscape: side navigation rail, two-pane timer, readable width for lists
- Backups include task subjects, due dates, theme and sound (schema 3); older backups still import

## [1.5.0] - 2026-11-27

### Motivation
- Daily streak shown on the timer screen with this week's days; a streak freeze is earned every
  7 active days (max 2) and used automatically on a missed day
- XP and levels (1 XP per minute, bonuses for completed sessions, the daily goal and quests)
- Three daily quests, the same all day
- One-time celebration after a completed session (XP, streak, quests, confetti, haptic)
- Level card on the badges screen
- The daily reminder warns when a running streak is at risk

### Statistics
- Story-style recap of the selected period (total, top subjects, study clock, strongest day,
  streak and level), ending in the share card
- 24-hour study clock
- Change against the same stretch of the previous period
- The current streak counts streak freezes everywhere (timer, stats, widget)

### Reliability
- Automatic backups (daily or weekly) into a folder you choose, keeping the newest 5; a failed run
  is reported with a notification
- Device check screen: permission status with fix buttons, a shortcut to manufacturer background
  settings (Xiaomi, Huawei, Honor, Oppo, Realme, Vivo, Samsung) and a 1-minute test session that
  is not recorded
- TESTING.md checklist for real-device and closed testing

### Polish
- Launcher shortcuts: start focusing, add a practice exam
- Haptic feedback when a session starts
- Streak on the home screen widget
- Streak freezes are included in backups and merged without loss

## [1.0.0] - 2026-11-27

First public release. Fully offline: no internet permission, no account, no ads or analytics.

### Focus
- Pomodoro timer with adjustable focus and break lengths; break started with a button
- Priority Do Not Disturb during focus, previous mode restored afterwards
- Foreground service and backup alarm keep the timer correct even if the app is killed
- Long break after every N sessions (default 4 × 15 min)
- Hard mode: solve a multiplication to stop a session early
- Home screen widget and Quick Settings tile

### Planning
- Grade / target exam chosen on first launch (grades 5–12, graduate YKS, KPSS, ALES); subject list,
  practice exam types and exam countdown follow it
- Subjects per session, task list, daily goal, exam countdown, daily reminder

### Statistics
- Daily / weekly / monthly / yearly totals, heatmap, bar chart, streaks, most productive hour,
  per-subject breakdown, goal days
- Session history with manual entries
- Practice exam nets for LGS, TYT, AYT, YDT, KPSS, ALES and school/custom exams, with a progress chart
- 15 badges
- 9:16 share card (statistics only, never task titles)

### Data
- JSON export/import with a non-destructive merge
- Turkish (default) and English, light and dark theme
