## Secure Key Storage (Brief Discussion)

This prototype uses a simple pre-shared key for demonstration.
In real Android apps, hardcoding keys is unsafe because APKs can be reverse engineered.

Recommended approach:
- Use Android Keystore to generate and store AES keys.
- Keys in Keystore are protected by the Android OS (and sometimes hardware-backed),
  reducing the risk of extraction.

Risks:
- Hardcoded keys can be extracted from the app.
- Storing keys in plain files/SharedPreferences is insecure.
- Reusing a fixed IV is unsafe (this prototype uses a random IV per message).
