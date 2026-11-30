# Copyable prompt for generating UI alternatives

Paste the following prompt into your design AI together with the complete contents of `app-ui-design-brief.md`. The reference brief is required for the detailed fields, secondary screens, and financial behavior.

---

You are a senior mobile product designer. Help me explore alternative interfaces for my existing Android app, **Esa's Money Tracker**, so I can compare them and decide which design I prefer. Read the attached app/UI reference brief as the source of truth. You should be able to understand the app entirely from that text.

The app is a local personal money tracker with an Indonesian-language interface and whole-rupiah amounts such as `Rp 1.250.000`. It tracks income, expenses, cash, multiple named banks/e-wallets, internal transfers, refunds/reimbursements, recurring bills and limited installments, balance reconciliation, categories/tags, receipts/PDF page images, recoverable deleted records, and backup import/export. Its financial-assistant card currently uses local deterministic analysis, not a remote AI service.

Generate **four substantially different UI directions**, keeping the existing functions available. I want to compare layout, navigation, information priority, density, interaction patterns, and visual style. A palette change alone is not a separate direction.

Use these starting concepts, adjusting them if you have a stronger idea:

1. **Calm daily ledger:** spacious, restrained, easy to scan; daily records and a clear balance are central.
2. **Finance dashboard:** strong figures and visual summaries; analytics, accounts, and recurring commitments are prominent.
3. **Accounts first:** clear bank/e-wallet/cash overview with easy transfers and balance checks; organize history and analysis around this structure.
4. **Guided recording:** optimized for entering records, with large actions, progressive fields, and friendly Indonesian copy.

For the first comparison, create the following for every direction:

- A short explanation of its organizing idea and intended user experience.
- A navigation map showing where all current features live.
- A populated Home screen at a consistent phone viewport, approximately 390 × 844 design pixels.
- The new-expense experience, including amount, category, cash/account, occurrence date/time, description, tags, and optional attachments. If it has multiple steps or a sheet, show enough states to explain it.
- An expanded history record with its full description, receipt preview, edit/delete controls, and refund action where appropriate.
- A comparison of the directions' strengths and tradeoffs, using the same criteria.

Use Bahasa Indonesia for UI labels and helpful English for your design explanation. Use the exact same fictional dataset from the reference brief in every direction:

- Snapshot: 14 October 2026 at 14:00 in Asia/Jakarta.
- Total balance: `Rp 8.510.000`; Online: `Rp 8.055.000`; Tunai: `Rp 455.000`.
- Banks: BCA `Rp 6.200.000`, Jago `Rp 1.680.000`, Dana `Rp 175.000`.
- Current week: 12–18 October; income `Rp 0`, gross expenses `Rp 190.000`, received returns `Rp 100.000`, net expenses `Rp 90.000`, net flow `- Rp 90.000`, four transaction records.
- October: income `Rp 5.750.000`, net expenses `Rp 740.000`, net flow `+ Rp 5.010.000`, nine transaction records.
- Active recurring monthly cost: `Rp 750.000`; next bill: Claude `Rp 400.000` on 20 October.
- Latest expense: Makan, Tunai, `Rp 45.000`, 14 October at 12:15, “Makan siang di kantin”, with a receipt.
- Original shopping expense: `Rp 300.000`, returned `Rp 100.000`, lifetime net cost `Rp 200.000`.
- Transfer volume this month: `Rp 700.000`, excluded from income/expense totals.

Preserve the financial distinctions:

- Opening balances increase available balance without becoming earned income.
- Transfers change account/cash balances while preserving total money; they must be distinguishable from expenses and income.
- Refunds increase available money and reduce expenses on the date received, without adding earned income. Negative net-expense categories are possible.
- Recurring plans forecast future costs; generated charges are normal expenses. Do not subtract forecasts from current balance or suggest the app executes bank payments.
- Ordinary edits preserve occurrence time unless the user explicitly changes it.
- Deleted records have undo/restore and a 30-day recovery limit.
- Balance checks preserve actual checked scope and identify unresolved gaps. Their markers are not transactions.
- Receipt thumbnails should help people recognize records; the viewer must support readable inspection.
- Immediate attachment changes on existing records must be disclosed if retained.
- Backups are importable JSON/ZIP; CSV is for external spreadsheet analysis.

You may reorganize the current long Home, add bottom navigation, move analytics to a dedicated page, or use sheets instead of pages. Explain the change and keep every existing function reachable. Label additional functionality as an optional proposal, including budgets, savings goals, remote AI chat, bank sync, notifications, or new search/filter systems.

Include accessibility and small-screen considerations: readable rupiah amounts, strong light/dark contrast, clear selected states, comfortable touch targets, long descriptions/account names, and keyboard visibility. Do not communicate money direction only through color.

If your tools support interactive mockups, build comparable clickable previews with a way to switch between the four directions. Otherwise, provide screen designs or precise text wireframes with interaction annotations. Use one consistent visual quality level and dataset for all options.

After I choose a direction, develop that choice into the remaining app screens and states: opening balances, full history/tag filtering, banks and management dialogs, transfer form/history, refunds, recurring-plan list/form, balance checks/markers, category management, attachments/viewer, bin, and backup. For now, complete the four-direction comparison before asking me to select one.
