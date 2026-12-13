# CRM Dock

The phone's Ronin CRM shortcut opens the existing first-party staff sign-in in the device browser. It neither captures the browser session nor marks Kingmaker connected. The Studio's OroSolu link remains independent.

## Connecting Kingmaker to Ronin CRM

Bind the verified Launcher account's immutable ID to an active Ronin CRM staff identity while that staff member is signed in. The CRM must verify both identities before creating the link. Do not link by email alone, copy the browser session, or put the existing Kingmaker master token on the phone. Resolve that link server-side for each request, after the normal paired-device check. Route through the linked staff identity's existing CRM permissions; revoke the link on disconnect or staff removal. Writes use the CRM's native action and approval rules. Never use the OroSolu connector as a fallback.

## First live check

1. Open Settings → CRM Dock and sign in with the existing Ronin staff account.
2. Link that staff account to the signed-in Launcher account; verify the Studio sees the account-bound link without receiving a CRM browser cookie.
3. Ask Kingmaker for an authorized Ronin Station item. Verify a receipt from the Ronin tenant and no request to OroSolu. Verify the same action is denied from a second, unlinked Launcher account and after revocation.
4. Confirm the separate OroSolu link still uses its own authenticated identity and cannot read the Ronin item.

The APK shortcut does not implement steps 2–4. The separate OroSolu tech-only signup uses the staged Launcher signup and verification routes and has not been deployed.
