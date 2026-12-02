# Card Banking: Android app

A native Android customer app (Kotlin, Jetpack Compose, Material 3) on the same REST API as the Angular portal. You can log in, see your accounts and balances, and scroll through each account's transactions.

## What it does

- **Login** against `POST /api/auth/login`. It shows the server's own messages, such as "Invalid email or password" and the 423 lockout after 5 failed attempts. Admin logins are turned away, because the app is for customers.
- **Accounts** from `GET /api/accounts`: type, masked number, balance and a flag on frozen or closed accounts.
- **Transactions** from `GET /api/accounts/{id}/transactions`, 20 per page, loaded as you scroll.
- **Log out** ends the session at once and revokes the refresh token on the server in the background.

## How it works

| Concern | Approach |
| --- | --- |
| UI | Jetpack Compose, Material 3, Navigation Compose. Screens are stateless composables driven by a ViewModel's `StateFlow`. |
| HTTP | Retrofit + OkHttp + kotlinx.serialization. The wiring lives in `data/Network.kt`, which the tests use too. |
| Access token | `AuthInterceptor` adds the bearer token only to `/api/**` on the configured host, and never to login, sign-up, refresh or logout. |
| Token refresh | On a 401, `TokenAuthenticator` refreshes once and retries the request. The refresh is **single-flight**: account-service lets each refresh token be used once, and reusing one revokes the session, so concurrent 401s share one refresh call. |
| Session end | If the refresh token is rejected, the session clears and the app returns to the login screen. If the server is just unreachable, the session is kept so the user can retry. |
| Money | Balances arrive as exact decimal strings (`"5309.01"`) and are formatted with `BigDecimal`, never `Double`. Signed amounts show `+`/`-`, so the direction doesn't rely on color alone. |
| Errors | RFC 7807 problem details from the server become user-facing messages (`data/Errors.kt`). |
| Network security | Release builds are HTTPS-only. Debug builds allow plain HTTP only to `10.0.2.2` and `localhost`, for the local backend. |
| Token storage | Tokens are kept **in memory only**, so closing the app signs you out. Keeping the refresh token across restarts needs Android Keystore-backed storage, listed under next steps. |

## Run it

1. Start the backend (Java 21):

   ```bash
   cd services/account-service
   ./mvnw spring-boot:run        # Windows: .\mvnw.cmd spring-boot:run
   ```

2. Open the `mobile-android` folder in Android Studio and run the `app` configuration on an emulator.
   The debug build talks to `http://10.0.2.2:8080/`, which is your computer as seen from the emulator.

3. Tap **Use demo login** (debug builds only) to sign in as `alex.morgan@example.com`, one of account-service's demo customers.

**On a physical phone:** run `adb reverse tcp:8080 tcp:8080`, then set `cbp.apiBaseUrl=http://localhost:8080/` in `gradle.properties`.

## Tests

```bash
./gradlew testDebugUnitTest   # Windows: .\gradlew.bat testDebugUnitTest
```

Everything runs on the JVM, with no emulator needed:

- **Token refresh** (`TokenRefreshTest`), against a fake account-service on MockWebServer: the bearer header, refresh-and-retry on a 401, sign-out when the refresh is rejected, keeping the session when the server is down, and four concurrent 401s sharing **one** refresh.
- **Repository** (`RemoteBankRepositoryTest`): server messages for a wrong password, the 423 lockout and 500s; admins turned away with their token revoked; the session-expired and offline cases; logout revoking the token.
- **Interceptor rules** (`AuthInterceptorTest`): the token never goes to another host, port or scheme, or to the public auth endpoints.
- **ViewModels**, with a fake repository: login validation and errors, account loading and retry, and paging that stops after the last page and can retry a failed one.
- **Compose UI tests** on Robolectric: the login button enables only when the form is complete, server errors show, accounts render and open on tap, signed amounts display, and infinite scroll asks for the next page only until the last one.
- **Formatting**: currency with exact cents, signed amounts, unknown currencies, and dates in the phone's time zone.

CI (`.github/workflows/ci.yml`, job `mobile-android`) runs the tests, then Android lint, then builds the debug APK and uploads it as an artifact.

## Next steps

- Keep the refresh token across restarts in Android Keystore-backed encrypted storage, with a biometric prompt to unlock.
- Transfers with idempotency keys, once account-service has them (M2).
- Live fraud alerts over SSE from notification-service (M4).
- An instrumented end-to-end test on an emulator (UI Automator) against a running account-service.
