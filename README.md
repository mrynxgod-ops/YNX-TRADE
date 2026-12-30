# YNX-TRADE

Android floating-window prototype for a future market-analysis signal assistant.

## Phase 1
- Kotlin Android app and dashboard
- User-enabled draggable floating button
- Floating signal panel with GET SIGNAL
- Foreground service notification
- GitHub Actions debug APK build

## Build
GitHub Actions builds on pushes to `main`. Open the Actions tab and download the `YNX-TRADE-debug-apk` artifact from a successful run.

Local build requires JDK 17 and Android SDK 35:
```bash
gradle assembleDebug
```

## Signal integrity
Phase 1 is the Android shell and floating UI. It does not yet connect to live OTC or real-market prices and does not generate real BUY/SELL signals. GET SIGNAL deliberately returns **NO TRADE** until a verified market feed and tested analysis engine are connected.

Phase 2 must add data-source validation, candle freshness checks, technical indicators, multi-timeframe rules, historical backtesting and paper-trading evaluation before real signals are enabled.

Never put Olymp Trade session cookies, API keys or passwords in the APK or public repository.
