# Namma Santhe Ledger

Namma Santhe Ledger is a simplified digital khata Android app for weekly village market vendors. It helps vendors quickly record `Udari` credit, log repayments, search customers, and see pending dues at the end of the day.

## Features

- Home screen shows total outstanding dues.
- Daily summary shows today's credit sales and payments collected.
- Fast two-step transaction flow: choose or type customer, enter amount, then save.
- Large numeric keypad for quick market-day use.
- Searchable customer ledger by customer name.
- Room database stores customers and transactions locally.
- ViewModel calculates live balances from Room flows.
- Direct WhatsApp reminder opens the saved customer number with the due message filled in.
- Bottom navigation with Home, Customers, History, and Settings.
- Customer details screen shows outstanding balance, total udari, total paid, full history, WhatsApp reminder, and call action.
- Transaction History screen supports Today, Week, and Month filters with timestamps.
- Export ledger as shareable text or PDF.
- Floating Action Button jumps back to quick add.
- Dashboard includes greeting, today's date, animated summary cards, and recent transactions.
- Empty states show friendly guidance when the ledger has no customers or transactions.
- A 5-second loading screen appears before login.
- Admin login protects the ledger. Create an Admin ID and PIN on first launch.
- Reset Admin ID/PIN option is available from the admin login screen and requires the previous Admin ID plus previous PIN.
- PIN authentication stores a SHA-256 PIN hash in local preferences.
- Selecting a customer shows their latest previous transactions.
- Selecting a customer allows editing the customer name and phone number.
- Admin can delete an unwanted customer; Room cascades and removes that customer's transactions too.
- App theme can be changed between System default, Light mode, and Dark mode.
- Dark mode uses polished finance colors and dynamic color on Android 12+.
- English/Kannada label toggle is available in Settings.
- Settings includes shop name, vendor name, and market location profile fields.

## Tech Stack

- Kotlin
- Jetpack Compose
- Room DB
- AndroidX ViewModel
- Coroutines and Flow

## Run

1. Open this folder in Android Studio.
2. Let Gradle sync download dependencies.
3. Run the `app` configuration on an emulator or Android phone.

Package name: `com.example.nammasantheledger`

## Main Files

- `app/src/main/java/com/example/nammasantheledger/MainActivity.kt`
- `app/src/main/java/com/example/nammasantheledger/LedgerViewModel.kt`
- `app/src/main/java/com/example/nammasantheledger/data/LedgerDatabase.kt`
- `app/src/main/java/com/example/nammasantheledger/data/LedgerDao.kt`
- `app/src/main/java/com/example/nammasantheledger/data/LedgerRepository.kt`
