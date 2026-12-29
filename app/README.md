# xpens

A personal Android app for tracking UPI expenses. Private beta, shared with friends.

## Why I built it

UPI makes paying so easy that it's hard to tell where the money goes. I wanted my spending logged automatically from bank SMS and grouped so I can see it at a glance.

## Features

- Automatic expense detection from payment SMS
- Import of past transactions from existing SMS
- Automatic categorisation (still being improved)
- Per-category totals, expandable to individual items
- Daily, weekly and monthly views with an overall total
- Charts and insights
- Bottom navigation and filters
- Payment notification with your most-used categories, plus "+" to add a new one

## Built with

Kotlin, Jetpack Compose, Room

## PS: the SMS permission

xpens needs SMS access to detect payments. Android may block this for apps installed from an APK. If it does:

1. Open **Settings > Apps > xpens**
2. Tap **⋮** (top right) > **Allow restricted settings**
3. Go to **Permissions > SMS** and allow it

Menu names vary by phone and Android version.