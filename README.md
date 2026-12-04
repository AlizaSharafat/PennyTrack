# PennyTrack

Personal finance and budget tracker for Android, written in Java and XML.

## Features

- Firebase email/password sign up (name, gender, age, account name), log in, log out and password reset
- Five tabs with TabLayout + ViewPager2: Home, Debit, Credit, Budget, Reports
- Expenses and income stored in SQLite and synced to Firebase Realtime Database, so data follows the user to any device
- Categories created from the transaction form (name, icon, budget), with no separate category screen
- Monthly category budgets with an over-budget dialog (Change Budget, Proceed Anyway, Cancel)
- Search, filter (category, month, date) and sort on the Debit and Credit screens
- Reports with MPAndroidChart: income vs expenses, expense distribution, six-month trend, budget vs actual
- Notifications for 80% and exceeded budgets, monthly budget reminders and month-on-month spending increases

## Project structure

```
app/src/main/java/com/pennytrack/app/
  data/            SQLite helper, repository, Firebase sync, notification rules, models
  ui/auth/         Login and registration
  ui/home/         Home screen
  ui/transactions/ Debit and Credit screens (shared base fragment and filter)
  ui/budget/       Budget screen
  ui/reports/      Reports screen
  ui/notifications Notifications screen
  ui/dialogs/      Transaction, category, budget, warning and picker dialogs
  ui/adapters/     RecyclerView and Spinner adapters
  util/            Money and date formatting, category icons
```
