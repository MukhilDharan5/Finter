# Finter

**Finter** is an offline-first, calculator-driven Android personal finance tracker built with Jetpack Compose, Material 3 Expressive, and a hardware-backed encrypted local vault.

---

## What It Does

Finter turns everyday expense and income tracking into a single fluid motion:

1. **Calculate** — Launch straight into a financial calculator to type an amount or compute an expression (splits, tips, taxes, discounts).
2. **Categorize** — Press `=` to smoothly slide away the keypad and reveal an expressive category picker with optional notes and date selection (or 1-tap instant logging).
3. **Inspect & Protect** — Review monthly spending breakdowns, search transactions in your encrypted ledger, and manage hardware-backed vault security, currencies, custom categories, and CSV exports.

---

## Why Finter?

- **Zero-Friction Capture**: Traditional finance apps bury logging behind slow forms. Because people already reach for a calculator to split bills or add tax, Finter makes the calculator the primary entry point—turning any result into a logged transaction in one flow.
- **Local-First Privacy by Default**: Financial records stay strictly on your device. Finter requests **no internet permission**, performs zero cloud sync, disables Android cloud/device-transfer backups for its database and preferences, and blocks screenshots and Recents previews (`FLAG_SECURE`) by default.
- **Cryptographic Storage & Exact Math**: Every entry is stored in an encrypted SQLCipher database whose 256-bit key is wrapped by the Android Keystore (preferring StrongBox HSM when available), while calculations run on `BigDecimal` and persist in integer minor units to avoid floating-point rounding drift.

---

## Features

- **Dual Calculator & Financial Tracker**
  - Top-right **Calc / Tracker** toggle to use Finter as a clean standalone calculator or switch seamlessly into financial logging with your active expression intact.
  - `BigDecimal` arithmetic (`+`, `−`, `×`, `÷`) with operator precedence, live expression preview, and context-aware percentages (e.g., `200+15% = 230`, `200−10% = 180`, `200×15% = 30`).
  - `Expense` / `Income` mode switch, live **Today** spend indicator, optional notes, date picker, and optional **1-Tap Instant Log**.
  - Fluid GPU-composited transitions and shape-morphing save confirmation.

- **Hardware-Backed Encrypted Vault**
  - **SQLCipher 4** (`AES-256-CBC + HMAC-SHA512`) Room database (`finter_vault.db`).
  - Random 256-bit database key and settings preferences wrapped at rest via **Android Keystore AES-256-GCM** (StrongBox HSM when supported, with Trusted Environment fallback).
  - Optional **Biometric / Device Credential Lock** (`BiometricPrompt`) that automatically re-locks when the app leaves the foreground.
  - **Screen Privacy** (`FLAG_SECURE`) toggle, live vault encryption telemetry, plaintext CSV export with confirmation warning, and full ledger clear option.

- **Encrypted Ledger & Analytics**
  - Month-by-month navigation with total spent, total income, net balance indicator, proportional category bar, and top-category share breakdown.
  - Day-grouped transaction history showing saved calculation expressions, notes, and one-tap deletion with **Undo** snackbar recovery.
  - Real-time search across category names, notes, and expressions, plus type and category filter chips.

- **Expressive Categories & Multi-Currency**
  - Pre-seeded expense (`Food`, `Travel`, `Mortgage`, `Hobby`, `Groceries`, `Utilities`, `Health`, `Coffee`) and income (`Salary`, `Freelance`, `Gift`) categories.
  - Custom category creator with Material 3 Expressive polygon shapes, icons, color tones, and category archiving.
  - Support for 8 currencies (`USD`, `EUR`, `GBP`, `INR`, `JPY`, `CAD`, `AUD`, `CHF`) with currency-accurate decimal handling.

---

## Future Plan: Unity Integration

Finter is planned to be **bridged with Unity** in the future:

- Companion repository: [MukhilDharan5/Unity](https://github.com/MukhilDharan5/Unity)

---

## Install

Requires Android 8.0+ (`minSdk 26`), JDK 17+, and Android Studio / Android SDK.

```bash
git clone <your-repo-url>
cd finter
./gradlew installDebug
```

Or open the project folder in **Android Studio** and click **Run**.
