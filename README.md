# Ritu Textiles — Rewards & Referral Wallet

Standalone Progressive Web App (PWA) for **Ritu Textiles, Jaipur** customer loyalty points, referrals, reward vouchers, and showroom staff point management.

## What's Inside
- **`index.html`** — Customer Rewards & Referral Wallet PWA
  - Phone-number login (no passwords, no app store)
  - `+100` Welcome Bonus & `?ref=RITU-XXXX` auto-filled referral bonus (`+150` each)
  - Tiers: **Silver** (`0–499`), **Gold** (`500–1,499`), **Jaipur Royal** (`1,500+`)
  - Reward voucher redemption (`RW-XXX-XXXX`) with pre-filled WhatsApp claim (`+91 63504 31733`)
  - Activity ledger + Light (Jaipur Heritage Ivory/Burgundy/Gold) & Dark (Midnight Slate/Gold) modes
- **`admin/index.html`** — Staff / Showroom Points Manager (Default PIN: `1234`)
  - Search members by phone, name, or referral code
  - Credit points automatically from **Bill Amount** (`5 pts per ₹100`, optional VIP bonus)
  - Manual add / deduct points & voucher redemption logging
  - Leaderboard summary stats (Members, Points Issued, Redeemed)
  - Export/Import all wallets as JSON + CSV export
- **`manifest.json` / `sw.js` / icons** — Installable offline-ready PWA

## Push to GitHub & Deploy on GitHub Pages
1. Create an empty repo at `https://github.com/new?name=ritu-rewards-wallet`.
2. Run inside this folder:
   ```bash
   git remote add origin https://github.com/AllThanksToMe/ritu-rewards-wallet.git
   git push -u origin main
   ```
3. In **Settings → Pages**, set Source to **`main` / `(root)`** and click Save.
