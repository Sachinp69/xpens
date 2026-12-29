# xpens

**Your spending, in categories you define.** An Android UPI expense tracker, in private beta with friends.

## Why I built it

UPI apps show a list of who you paid and how much. That doesn't answer the real question: **what did I spend it on?** xpens reads your payment SMS and groups spends into categories that make sense to you.

## What makes it different

Most UPI apps don't let you invent your own spend categories. In xpens you can create any category you like, such as "Chai breaks", "Flatmate dues" or "Weekend plans", and see exactly what each one costs you.

| | Typical UPI app | xpens |
|---|---|---|
| View | Transaction history | Totals by category |
| Categories | Missing or preset | Your own |
| Sources | Mainly its own payments | Payment SMS from your bank |

## Features

- Automatic expense detection from payment SMS
- Import of past transactions from existing SMS
- Custom categories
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
