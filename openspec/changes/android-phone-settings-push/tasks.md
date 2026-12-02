## 1. Settings

- [x] 1.1 Gap analysis Settings vs web; Settings locale/country/providers/save already wired to `/api/profile` + providers. Lint-safe string handling done in theme pass. Residual: polish only.

## 2. Push backend

- [ ] 2.1 Design additive push register + send API; implement backend; verify with a scripted register/send against staging/prod. *(Plan in design.md; implement after FCM env ready.)*

## 3. Push Android

- [ ] 3.1 Wire FCM token + POST_NOTIFICATIONS + channel; verify background test notification on a real device. **Blocked:** Firebase dependency needs AGENTS approval (not in catalog).

## 4. Verify

- [x] 4.1 Update PLAN matrix Settings/push notes; Android assemble/lint/unit tests green (current stub path).
