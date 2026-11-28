# Changelog

All notable changes to PwR Flow are listed here. Versions follow [Semantic Versioning](https://semver.org/).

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
