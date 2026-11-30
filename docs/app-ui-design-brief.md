# Esa's Money Tracker — complete app and UI reference for AI design

This document describes the current app so a designer or AI can understand it without screenshots or access to the code. Use it as the functional reference when creating alternative interfaces. The descriptions of the current UI come from the Android source code reviewed on 14 October 2026; they have not been verified against a running device. The proposed design directions and fictional example data are explicitly identified below.

## 1. Product purpose and context

**Esa's Money Tracker** is a personal Android app for recording money coming in, money going out, and money moving between the user's own accounts. It helps answer five everyday questions:

1. How much money do I have in total?
2. Where is that money: which bank or e-wallet, and how much cash?
3. What did I earn and spend this week or month?
4. What recurring expenses are coming next?
5. Does the balance in my records match the money I actually have?

The app is a local personal ledger. Users enter records themselves, while recurring bill plans can generate expense records automatically. A bank name in the app represents a place to track money; it does not mean the app is connected to that bank or can execute payments.

The visible interface is in **Bahasa Indonesia**. All amounts use **Indonesian rupiah**, as whole numbers with a period as the thousands separator: `Rp 1.250.000`. Income and other inflows appear as `+ Rp 1.250.000`; expenses appear as `- Rp 45.000`. Dates use Indonesian day and month labels, relative labels such as `Hari ini`, and a 24-hour clock. The app uses the phone's local time zone.

The implementation is native Android, using Kotlin, Jetpack Compose, Material 3, and local Room storage. Its minimum Android version is Android 8.0. The existing layouts are primarily single-column phone interfaces with vertical scrolling. Light and dark appearance follow the system theme.

The current app has no sign-in flow, bank connection flow, cloud account interface, multi-currency selector, or AI chat screen. When creating alternatives, preserve the existing features first and label any additional functionality as a proposal.

## 2. Core concepts and financial rules

### 2.1 Pockets and banks

There are two top-level **pockets**, called `kantong` in form copy:

| Pocket | Meaning | What the user sees |
| --- | --- | --- |
| `Online` | Money held in banks, e-wallets, or other tracked accounts | One combined balance on Home, with a bank count; a separate page lists its accounts |
| `Tunai` | Physical cash in the wallet | A cash balance on Home and a selectable pocket in forms |

Online money is normally divided into individually named accounts, for example BCA, Jago, and Dana. These all use the same bank-management interface even when the account is an e-wallet. Users choose a name, identifying color, and starting balance. There is no fixed limit implied by the UI's account list.

Each open bank's balance is calculated from its opening balance, manual adjustments, transaction inflows and outflows, and transfers entering or leaving it. Cash is calculated from its opening balance, cash transactions, and transfers to or from cash. Total balance is Online plus Tunai. A fallback row can show online records that have not been assigned to an account.

### 2.2 Opening balance

`Saldo awal` is money that already existed when tracking began. It increases the displayed balance but does not become an income record, appear in transaction history, or count toward weekly/monthly earned income.

An empty app asks for opening balances once. Existing data bypasses this setup when the app opens again. Starting with zero balances and no banks is allowed.

### 2.3 Ordinary transactions

An ordinary record, or `catatan`, is either:

| Type | Indonesian label | Financial effect |
| --- | --- | --- |
| Income | `Pemasukan` | Increases its pocket/account balance and earned-income total |
| Expense | `Pengeluaran` | Decreases its pocket/account balance and increases expenses |

Each ordinary record has a type, category, positive whole-rupiah amount, pocket, bank if Online, date and time, and a required description. Optional tags and receipt attachments provide additional context.

### 2.4 Categories and tags

Categories describe the kind of income or expense. The built-in categories are:

| Type | Label | Meaning | Current icon and light-mode tint |
| --- | --- | --- | --- |
| Income | `Gaji` | Salary | Payments icon, green |
| Income | `Pendapatan Lainnya` | Other income | Savings icon, teal |
| Expense | `Jajan` | Snacks or small discretionary purchases | Cookie icon, pink |
| Expense | `Operational` | Operational expenses | Lightning icon, slate |
| Expense | `Makan` | Meals | Restaurant icon, orange |
| Expense | `Langganan` | Subscriptions or recurring bills | Subscription icon, violet |
| Expense | `Kebutuhan` | Necessities | Home icon, blue |
| Expense | `Belanja` | Shopping | Shopping-bag icon, coral |
| Expense | `Lainnya` | Other expenses | Category icon, dark gray |

Users can create personal income or expense categories. Personal categories can be renamed, archived, and reactivated. Archiving removes them from new selections while keeping existing records and plans readable. Built-in categories do not expose rename/archive actions. Personal categories use a generic category icon and the income/expense color rather than a user-selected icon system.

Tags can connect records across categories and transaction types. For example, `Kerja` can group a work meal, transport expense, and freelance income. One record may have several tags. Tags are entered with commas, cleaned up, and deduplicated without case sensitivity. Existing tags appear as selectable suggestions. History can show all dates for a selected tag.

### 2.5 Transfers

`Pindah dana` records money moving between the user's own places:

| From | To | Meaning |
| --- | --- | --- |
| Bank | Another bank | Transfer between accounts |
| Tunai | Bank | Cash deposit, `Setor tunai` |
| Bank | Tunai | Cash withdrawal, `Tarik tunai` |

A transfer changes the source and destination balances but leaves the combined total unchanged. It is excluded from ordinary transaction history, earned-income totals, expense totals, category spending, and the latest-transaction card. It has its own history page. Transfer amounts are shown without a plus/minus sign and without implying income or expense.

Transfers in this app are **records of movement**, not instructions sent to a bank. There is no payment authorization or bank transfer execution screen.

### 2.6 Refunds and reimbursements

An expense can have linked `Refund` or `Reimbursemen` records. These are recorded only after money is received. Partial and multiple returns are allowed, but the combined returned amount cannot exceed the original expense. A return cannot be dated before the original expense.

A return increases the receiving cash/account balance, contributes zero earned income, and reduces net expenses on its receipt date. The receiving account may differ from the original expense's account. The return's category follows the original expense.

Example: a purchase costs `Rp 300.000`, then `Rp 100.000` is refunded. The expense's lifetime net cost is `Rp 200.000`. If the purchase occurred last month and the refund arrives this month, last month's expense remains `Rp 300.000`; this month's expenses are reduced by `Rp 100.000`. A period or category can therefore have negative net expenses.

The original expense can show its original cost, total returned, remaining net cost, and linked returns. The return can link back to the original expense. Deleting an expense also moves its currently live linked returns to the bin; restoration validates the relationship before restoring it.

### 2.7 Recurring plans

`Langganan` describes recurring expense plans, including subscriptions, rent, internet bills, and fixed installments. A plan is not itself an expense record. When its due time arrives, the app generates a normal expense record.

Plans support monthly or weekly billing, a fixed amount, an expense category, a payment pocket/account, a billing time, and either unlimited repetition or a fixed total number of charges. Monthly dates range from 1–31; a date that does not exist in a shorter month is moved to that month's last day.

Due records are generated when the app launches, returns to the foreground, or catches up after a plan change. A bill due on the 2nd is dated to the 2nd even if the app is first reopened on the 5th. This is local record creation, not an automatic bank debit, payment confirmation, or background reminder service.

New plans begin tracking from creation rather than inventing earlier charges. Pausing and resuming omit the paused interval. Editing a plan changes future generated records and does not rewrite expenses already generated. A completed limited plan can be extended. Deleting a plan leaves its previously generated expenses in history.

Weekly-to-monthly averages use 52 weeks per year and 12 months per year. Forecast averages and actual calendar-month charges are different quantities and must be labeled clearly. Paused and completed plans are excluded from active recurring-cost totals.

### 2.8 Balance checks and corrections

`Cek saldo` compares the app's calculated balances against balances entered by the user after checking the actual bank, wallet, or e-wallet. It includes each open account plus Tunai. A blank row means that pocket was not checked; zero is a valid checked balance.

For a discrepancy, the user can enable or disable `Catat selisihnya`. Enabling it writes a normal income or expense record to reconcile the gap: `Pendapatan Lainnya` for more money than expected, `Lainnya` for less. These records affect history and analytics.

Saving a balance check also inserts a visible marker into transaction history. The marker records the date/time, checked pockets, app balances, actual balances, discrepancies, and whether adjustment records were created. The marker itself does not move money.

`Koreksi saldo` in a bank-management dialog is a separate operation. It changes the bank's adjustment amount directly, preserving the opening amount, and does not create the same ordinary history record or reconciliation marker.

### 2.9 Dates, editing, and deletion

Records distinguish three timestamps: when the money moved, when the record was created, and when it was last edited. History is sorted by the occurrence time. Correcting an amount or description keeps the record in its date position. Explicitly changing the occurrence date moves it to that date. Backdated and edited records have small markers and explanatory text when expanded.

Deleting a transaction or transfer immediately removes its effect from active balances and lists. It can be undone using `Urungkan` or restored from `Catatan terhapus` within 30 days. Restoration returns it to its occurrence-date position. Expired deleted data is cleaned up when the app performs housekeeping, including on launch and when opening the bin.

## 3. Navigation and screen inventory

The current app starts on Home after opening-balance setup. It has no persistent bottom navigation or side drawer. Home is the navigation hub, and secondary pages have a top-left back arrow.

```text
Empty app
  Opening balances / restore backup
    -> Home

Home
  Catat floating button
    -> Choose type
      -> Income or expense -> Choose category -> Transaction details -> Save
      -> Pindah Dana -> New transfer -> Save
  Online balance tile -> Uang online / banks
    -> Add or manage bank dialogs
    -> Cek saldo
    -> Pindah dana history -> New or edit transfer
  Recurring-bills card or header repeat icon -> Langganan
    -> New, edit, or extend recurring plan
  Header ellipsis -> Data & cadangan
    -> Export backup / export CSV / import backup
  Kelola kategori -> Category management
  Riwayat > Semua -> Riwayat lengkap
    -> Week paging or tag view
    -> Cek saldo
    -> Catatan terhapus -> Restore transaction or transfer
  History record -> Expand inline
    -> Ubah catatan
    -> Hapus with undo
    -> Record refund/reimbursement, if eligible
    -> Original expense, if this is a return
    -> Attachment viewer

Edit record
  -> Category management
  -> Add bank dialog
  -> Add refund / edit linked return / open original expense
  -> Attachment selection and preview
```

The cash tile on Home is informational and does not currently open a cash-management page. The latest-transaction card is also informational; inline actions are attached to history rows.

The distinct page families are setup, Home, transaction entry, transaction editing, full history, deleted records, banks, balance check, transfer history, transfer form, recurring-plan list, recurring-plan form, categories, refund form, and attachment viewer. Several families contain multiple steps, states, or dialogs.

## 4. Current visual system

The overall appearance is soft, rounded, and focused on readable money figures. The brand combines deep emerald green with gold accents. Income is green/mint, expense is coral/red, Online uses blue, and Tunai uses gold. Bank colors provide consistent account identity across pickers and lists.

| Element | Current treatment |
| --- | --- |
| Light background | Very pale gray-green, `#F3F7F5` |
| Light cards | White with a subtle gray-green 1 dp border |
| Light main text | Near-black green, `#0B1210` |
| Light primary action | Emerald, `#0C6455` |
| Income | `#10836A` in light mode; brighter mint in dark mode |
| Expense | `#C0392B` in light mode; lighter coral in dark mode |
| Online accent | Blue, `#3B82C4` |
| Cash/gold accent | `#C98A12` |
| Home header gradient | `#12836B` to `#0C6455` to `#08423F` |
| Dark background | Near-black green, `#0B1210` |
| Dark ordinary surface | `#121A18`; raised cards use `#1B2521` |
| Dark primary | Mint, `#5FCFAF` |

Most screens have approximately 16 dp horizontal margins, with 20 dp on setup and the Home header. Standard cards have 24 dp rounded corners and 18 dp internal padding. Fields and selection tiles commonly use 16–20 dp corners. Floating actions and small action pills are capsule-shaped or circular. The Home header has approximately 34 dp bottom corners.

Typography uses the system sans-serif family. Home's main balance is approximately 30 sp and bold. Other major figures and headings are commonly 20–24 sp; page titles are 19 sp semibold, section titles 16 sp semibold, body text 14–16 sp, supporting text 12 sp, and small labels 11–12 sp. Large figures have slightly tight letter spacing.

Category icons normally sit in circular tinted backgrounds. Bank identities use small colored dots. Fields are generally outlined, with a white/dark raised surface. Selected options use a tinted fill and a stronger border. Standard primary form buttons are full-width, approximately 56 dp tall, emerald/mint, with a check icon. Loading replaces the icon/text with a spinner.

Home draws under the status bar; other pages use screen insets. Form pages scroll and adjust to the keyboard. The entry steps slide and fade horizontally. Expanded rows animate vertically. Spending bars animate when their values change.

These values describe the current visual treatment. Alternative designs can change the palette, shape, density, typography, and layout while keeping money semantics clear.

## 5. Home dashboard — exact hierarchy and behavior

Home is one long vertically scrolling screen. From top to bottom it contains:

### 5.1 Full-width balance header

A prominent emerald gradient region occupies the top. It has large rounded bottom corners and two faint decorative circles. Text and controls inside it are white or translucent white.

At the top-left is `Total Saldo`. At the top-right are two small round controls: a repeat icon opening Langganan, and an ellipsis opening Data & cadangan. Beneath the label is the largest money figure: total available tracked balance.

Two equal-width translucent tiles sit below the total. The left shows a lightning icon, `Online`, its balance, the number of banks, and a chevron; tapping it opens Uang online. The right shows a wallet icon, `Tunai`, and its balance. It is informational.

### 5.2 Category management link

Immediately after the header is a text button, `Kelola kategori`, opening category management.

### 5.3 Recurring-cost card

A full-width rounded card follows. With active recurring plans, it shows a repeat icon, `Pengeluaran pasti tiap bulan`, a prominent recurring monthly-cost figure in expense color, and a chevron. A divider separates the summary from the next bill's name, date, and relative due label. The whole card opens Langganan.

With no plans, it instead says `Langganan` and `Catat tagihan rutinmu sekali`, followed by a short explanation. It can also explain that all plans are paused or completed.

### 5.4 Analytics section

The section heading is `Analitik`, with subtitle `Ringkasan periode terpilih`. A trailing pill opens a menu with `Mingguan` and `Bulanan`. Weekly is the initial choice. The selector changes the current week/month analytics and assistant summary; it does not change the Home history into a monthly list.

The analytics card contains:

- An insights icon, `Minggu ini` or `Bulan ini`, the date range, and record count.
- Two side-by-side colored tiles: green income and coral expense. Expense becomes `Pengeluaran bersih` when the window includes returns.
- A full-width outlined `Selisih` row showing income minus net expenses with a signed amount.
- If returns exist, explanatory text with the returned amount received in that period.
- A spending-by-category list. Each row has a category icon, category label, money amount, and a thin horizontal bar.

The current bar widths compare each category's absolute amount against the largest absolute category amount. They are not percentages of total spending. Refund-heavy categories can have negative amounts, so retain signed values and avoid treating every bar as a positive expense share.

### 5.5 Financial assistant section

The heading is `Asisten keuangan`, with subtitle `Pola dan saran dari periode terpilih`. Its card shows a sparkle icon, `Ringkasan AI`, a `BETA` badge, and a caption identifying temporary local analysis.

This is a deterministic on-device summary in the current app. It is not a conversational assistant, remote language-model service, or a bank-data analysis feed.

The card has a narrative cash-flow summary, then available facts about the largest expense, a repeatedly recorded expense, largest income, and balance-check discrepancies. When applicable, it shows an estimated saved share of income, calculated from period cash flow. It ends with up to three suggestions under `Saran untukmu`. With no transactions, it explains that more data is needed. Facts are conditional; a design should not require nonexistent income or repeated expenses.

### 5.6 Latest transaction

If an active transaction exists, `Catatan terakhir` introduces a separate card. Its top row shows the category icon and category/account label, followed by a description limited to two lines. Below a divider are the occurrence date/time and a larger signed amount. This card summarizes the latest record by occurrence ordering and does not expose inline edit/delete controls.

### 5.7 This week's history

The `Riwayat` heading has a subtitle with `Minggu ini` and the Monday–Sunday range. A `Semua` pill opens full history. Day groups are newest first, with a day label on the left and signed daily net movement on the right. Records and balance-check markers are interleaved by occurrence/check time.

The exact record-row structure and expanded behavior are described in section 6.

### 5.8 Primary action and empty states

A persistent extended floating button sits at the bottom-right: plus icon and `Catat`. It opens the new-record flow. The scrolling content has additional bottom space so the button does not cover the last rows.

If this week has no records, Home shows a large receipt icon and either `Belum ada catatan` or `Belum ada catatan minggu ini`. New users are told to use Catat. Users with older data are offered the full-history button.

### 5.9 Text wireframe

```text
┌──────────────────────────────────────────┐
│ EMERALD GRADIENT HEADER                   │
│ Total Saldo                  [↻] [···]   │
│ Rp 8.510.000                             │
│ [ Online                 ][ Tunai      ] │
│ [ Rp 8.055.000   3 bank > ][ Rp 455.000 ] │
╰──────────────────────────────────────────╯
  Kelola kategori
  [ Pengeluaran pasti tiap bulan        > ]
  [ Rp 750.000                            ]
  [ Berikutnya Claude • Selasa, 20 Okt ... ]
  Analitik                    [Mingguan v]
  [ Minggu ini • 12–18 Okt • 4 catatan     ]
  [ Pemasukan       | Pengeluaran bersih  ]
  [ Rp 0            | Rp 90.000           ]
  [ Selisih                    - Rp 90.000 ]
  [ Pengeluaran bersih per kategori ...   ]
  Asisten keuangan
  [ Ringkasan AI                    BETA  ]
  [ Ringkasan, fakta, dan saran ...        ]
  Catatan terakhir
  [ Makan • Tunai / Makan siang ...       ]
  [ Rabu, 14 Okt • 12:15       - Rp 45.000 ]
  Riwayat                         [Semua >]
  Minggu ini • 12–18 Okt 2026
  Hari ini                     + Rp 55.000
  [ Makan • Tunai • 12:15      - Rp 45.000 ]
  [ Refund • Belanja • BCA     + Rp 100.000]
  ...
                                [+ Catat]
```

The figures here use the fictional dataset in section 10. Some labels are shortened in this diagram; actual supporting copy can wrap or truncate as described above.

## 6. Transaction rows, details, and history

### 6.1 Collapsed record row

A row is organized for quick scanning. From left to right:

1. A circular category icon in a softly tinted background.
2. A flexible text column. Its first line gives category, bank/pocket, and time, separated by small dots. Backdated and edited records can add small clock/history and edit icons.
3. A second line gives the description, clipped to one line until expanded. If tags exist, another small line shows hashtags.
4. If attachments exist, a small real thumbnail appears beside the text. Additional attachments produce a `+N` overlay.
5. At the far right is the signed amount, green for inflows and red for expenses.

A return row identifies itself as Refund or Reimbursemen alongside the category, rather than looking like salary.

### 6.2 Expanded record row

Tapping the row expands it in place. Only one history item is expanded at a time. The row gains a raised rounded background; the description and tags become fully readable. Below it are a horizontal receipt-thumbnail strip, creation/backdating/edit metadata, and applicable return information.

An expense with received returns shows `Biaya awal`, `Kembali`, and `Bersih`. An eligible expense offers `Catat refund / reimbursemen`. A return offers `Lihat pengeluaran asal`. Two broad side-by-side actions, `Ubah` and `Hapus`, sit below the details. Ubah opens the edit page; Hapus removes it from active data and offers an undo snackbar.

### 6.3 Full history page

`Riwayat lengkap` has a back arrow, a subtitle saying records can be browsed week by week, a balance-check/bookmark action, and a bin control with an ordinary deleted-record count when available.

The scrolling content starts with `Kelola kategori` and, when tags exist, a horizontal tag-chip list introduced by `Kelompokkan berdasarkan tag`. `Semua` returns to the ordinary weekly view.

The weekly view has a centered relative week label and date range, flanked by previous/next buttons. It starts on the current week; newer paging stops there. Older paging stops at the oldest week containing records or a check marker. It can show an empty intermediate week.

A summary card shows income, expenses or net expenses, return information when relevant, record count, and signed net movement. Beneath it is a last-balance-check row with date/time and a `Cek` action. Then come day headers, record rows, and balance-check markers.

Selecting a tag replaces the week pager with `Tag: <name>` and `Semua tanggal`. It shows matching records across all dates and recalculates totals. Linked returns of tagged expenses are included even when the return's own tags differ. Check markers are omitted from this tag view. There is currently no general text-search field or arbitrary date-range filter.

### 6.4 Balance-check marker inside history

A check appears as a horizontal rule with a central pill: `Saldo dicek • <time>`. A short summary below states how many pockets matched or which discrepancies were found. It is visually different from a transaction.

Tapping the marker reveals its stored evidence: date/time, note, individual pocket comparisons, signed discrepancies, and information about reconciliation records. A `Hapus penanda` action opens a confirmation dialog. Removing the marker leaves any generated reconciliation transactions in history.

The marker helps explain which records were present at the check. Copy must respect the checked scope: a partial check does not verify every account, and a discrepancy left unreconciled should remain identifiable. When a generated reconciliation transaction has exactly the marker's timestamp, the marker sorts above it.

## 7. Transaction entry, editing, and refunds

### 7.1 New transaction: three-step flow

The top bar shows a back arrow, the current step title, `Langkah X dari 3`, and three slim progress segments. Choosing an option advances immediately. Back walks to the previous step before leaving the flow.

**Step 1 — `Catat transaksi`:** the prompt is `Mau mencatat apa?`. Large stacked selection cards offer green Pemasukan with an incoming arrow, coral Pengeluaran with an outgoing arrow, and, after an `atau` divider, Pindah Dana with a swap icon. Each has a short explanation and a chevron. Choosing a transfer leaves the three-step flow and opens its dedicated form.

**Step 2 — `Pilih kategori`:** the page asks which category fits the selected type. `Tambah / kelola kategori` opens category management. Active matching categories appear as stacked full-width rounded rows with tinted icons, names, and chevrons.

**Step 3 — `Detail transaksi`:** a scrollable form begins with a colored reminder of the chosen type and category. The amount input receives focus and uses a number keyboard. Fields appear in this order:

| Field | Behavior |
| --- | --- |
| `Nominal` | Required, more than zero; digits format to rupiah as entered |
| `Dari kantong mana?` | Two side-by-side options: Online and Tunai |
| `Bank yang mana?` | Conditional on Online; wrapped bank chips plus an add-bank option |
| `Kapan transaksinya terjadi?` | Defaults to Sekarang; opens date, then time selection |
| `Keterangan` | Required multiline description |
| `Tag (opsional)` | Comma-separated tags with existing-tag suggestions |
| `Lampiran (opsional)` | Thumbnails and Kamera, Galeri, PDF source buttons |
| Save | Full-width `Simpan Rp <amount>` button with saving state |

Online records require a bank. A sole open bank is automatically selected. With no accounts, users can add a bank from the form. Validation errors are shown after a save attempt. Successful save returns to Home.

### 7.2 Shared date/time control

The current date/time appears in a rounded outlined row with a clock icon and edit-calendar affordance. It shows a headline such as `Sekarang`, followed by the actual date and time. Tapping opens a calendar with `Lanjut ke jam`, then a 24-hour time dialog with `Simpan waktu`.

A manually chosen time gets a stronger border and supporting copy explaining where it will appear in history. New forms offer `Sekarang saja`; edit forms offer `Batalkan` to restore the original occurrence time.

### 7.3 Edit transaction page

`Ubah catatan` uses one long form rather than repeating the entry wizard. It begins with an audit-information card explaining when the record was created, entered late, or edited, and that saving ordinarily preserves its date position.

For an ordinary transaction, the form provides income/expense selection tiles, categories in a two-column chip grid, category management, amount, pocket/account, date/time, description, tags, and attachments.

For an expense, an additional area shows original cost, returned amount, net cost, an eligible add-return action, and links to existing returns. For a return, type/category controls are replaced by Refund/Reimbursemen chips and a link to the original expense; category follows that expense.

The save button is disabled when there are no changes and says `Belum ada yang diubah`. Otherwise it shows the amount. Saving changes the record in place and adds edit metadata; explicitly changing its date changes its position. Missing records show `Catatan ini sudah tidak ada.` instead of a form.

Attachment changes on an existing record are saved immediately when added or removed, independently of the main save button. The current UI explains this beneath the attachment picker. A redesign should preserve that disclosure or explicitly propose changing the behavior.

### 7.4 Refund/reimbursement form

`Catat pengembalian` begins with a card containing the original expense's description, category/date, original cost, amount already returned, and remaining cost. An explanation says to record the return after receipt and states its effects on balance and net expenses.

The form then presents Refund/Reimbursemen chips, amount, receiving pocket, conditional bank picker, receipt date/time, description, optional tags, and `Simpan Refund` or `Simpan Reimbursemen`. It starts from the original expense's pocket/account and prefills a related description and tags where available.

The dedicated new-return form does not currently contain an attachment picker. Once saved, a return can be opened in the regular edit interface, which supports attachments. Missing or fully returned expenses display an explanatory unavailable state. Excess amounts and invalid dates are rejected with readable errors.

## 8. Account management, transfers, and balance checks

### 8.1 Opening-balance setup

The setup page has a savings icon inside a large rounded tinted square, the heading `Halo!`, and an explanation of two starting paths: enter initial balances or restore a backup.

The manual section is headed `Isi saldo awal`. It explains that starting balances do not count as income. Under Online, pending accounts appear as compact bordered rows with a colored dot, name, amount, and remove control. `Tambah bank` or `Tambah bank lain` opens a dialog for name, color, and initial amount. Since setup is starting from empty data, the already-counted-money question is absent.

Under Tunai is an amount field. A total-opening-balance row follows, then `Mulai mencatat`. Supporting copy allows empty values and zero balances. An `atau` divider introduces `Pulihkan dari cadangan`, explanatory text, and `Pilih berkas cadangan`. The picker accepts JSON and ZIP backups even though some current setup copy specifically mentions JSON. Import success opens the app with restored data.

### 8.2 Uang online page

The page title is `Uang online`, with subtitle `Bank, e-wallet, dan rekening`. Content is ordered as:

1. A Total online card with a large amount and account count.
2. A last-check card opening Cek saldo, showing when the last check happened and how many ordinary records have occurred since it.
3. A Pindah dana link with transfer count or introductory copy.
4. Any status message or migration hint.
5. A vertical list of open-account rows.
6. An unassigned-online-money row if needed, or an empty-account state.

Each account row is a rounded bordered card with its colored dot, name, active transaction count, balance, three-dot icon, and a slim bar representing its share of Online money. Negative balances use expense color. Tapping anywhere on the card opens its management dialog; it does not open a separate account-detail dashboard.

A bottom-right `Tambah bank` floating button is the main action. Nine identity colors are available: green, blue, violet, pink, red/coral, orange, teal, gold, and slate. The app suggests a color that helps distinguish the new account.

### 8.3 Bank dialogs

**Add bank:** name, color, and amount. If other accounts already exist, the dialog asks whether the money is additional or already included in the current total. Additional money increases Online. Already-included money requires a source bank and shifts the amount from that bank, preserving the Online total.

**Account actions:** `Koreksi saldo`, `Ubah nama & warna`, and `Hapus bank`.

**Rename/recolor:** changes the name and identifying color used elsewhere in the app.

**Correct balance:** shows the current figure, accepts a target figure, and explains the resulting rise or fall in Online. It stores an adjustment rather than changing the original opening balance.

**Remove/close:** asks where the money went. `Kurangi dari total online` removes the closed bank from current balance calculations. `Sudah dipindahkan ke bank lain` requires a destination, preserves the total, and reassigns related records, transfer endpoints, and recurring plans to it. The bank is archived. Under the drop-balance option, old history records remain readable with their bank reference. Under the move option, associated bank references are reassigned in the implementation; designs should not promise that every historical bank label stays unchanged in that branch.

Legacy data can initially be collected in one account named Online. The account page prompts the user to rename or split it; the hint disappears when that account is renamed or another bank is added.

### 8.4 Transfer history

The title is `Pindah dana`, with a subtitle explaining that this list is separate from income/expense history. A summary card shows `Dipindahkan bulan ini` and the total recorded transfer volume. This is a measure of movement, not net spending or growth in total assets.

All active transfers are listed by day, newest first. Day headers show transfer volume, rather than signed net income. Each row has a transfer-kind icon, source-to-destination route, occurrence time, note or transfer-kind label, and unsigned amount. Bank identities use consistent colors. Expanded rows reveal full notes, creation/edit metadata, and Ubah/Hapus. Deletion offers Urungkan.

A `Pindah dana` floating action creates a transfer. The empty state explains when to record moving money between accounts or cash.

### 8.5 Transfer form

New and edit forms use the same page layout. Editing additionally shows record-history metadata. The form contains:

- `Dari mana?`: wrapped chips for all open accounts plus Tunai, with the selected source's current balance below.
- A central `Tukar` control between rules, swapping source and destination.
- `Ke mana?`: destination chips excluding the source, with its balance below.
- `Berapa yang pindah?`: amount input and a `Semuanya` shortcut using the source's positive balance.
- A gold warning when the amount exceeds the recorded source balance. This warning allows saving because the recorded balance may be incomplete.
- `Kapan pindahnya?`: date/time control.
- `Catatan`: optional multiline note.
- Save and supporting text explaining that combined balance is unchanged.

Amount must be positive and endpoints must be different. With fewer than two possible endpoints, the screen explains that a bank must be added. There is no category selector, tag field, or attachment picker in the current transfer form. Editing disables saving when nothing changed.

### 8.6 Balance-check form

The title is `Cek saldo`, subtitle `Cocokkan catatan dengan saldo asli`. An introduction card explains the history marker and that unchecked accounts can be left blank. The user then chooses when the check occurred.

Under `Saldo asli tiap kantong`, each open bank and Tunai gets a card with identity, app-calculated balance, and an actual-balance input. Entered rows can be cleared. Matching rows say `Cocok` and `Tidak ada beda`; mismatched rows show signed differences.

A mismatch reveals `Catat selisihnya` with an explanation and switch. It starts enabled. An optional check note comes next. A summary states how many pockets were checked, how many gap records will be created, and the combined discrepancy when applicable.

The main action says `Simpan penanda` when there are no gap records to create, or `Simpan penanda & catat N selisih`. At least one actual balance must be entered. Successful save returns to the page that opened the check. The time picker controls the marker's date; the compared app figures in this form are the current calculated balances, rather than a reconstructed historical balance at the chosen date.

## 9. Recurring plans, categories, attachments, bin, and backup

### 9.1 Recurring-plan list

`Langganan` has subtitle `Tagihan rutin yang tercatat sendiri`. Its summary card leads with monthly recurring cost in expense color, then weekly and yearly equivalents. It also describes charges due in the actual current month, the not-yet-due portion, and remaining commitments for limited plans where applicable.

`Daftar langganan` introduces the list, with counts of active, paused, and completed plans. Active plans precede paused/completed ones. A warning card appears when a payment bank has been closed and a plan has stalled.

Each plan card shows a category icon, name, schedule and account, per-charge amount, cycle unit, and a tinted status strip. Status can indicate the next due date, remaining charges, paused state, completed state, a missing bank, or a due record waiting to be generated.

Tapping expands details: recording time, category, monthly equivalent for weekly plans, generated-charge information, creation date, and limited-plan progress/end date where applicable. Actions are Ubah, Jeda or Lanjutkan, and Hapus. Completed plans offer Perpanjang instead of Ubah and have no pause control. Deletion offers an undo snackbar; generated expense records remain.

A bottom-right plus/`Langganan` button creates a plan. Empty-state copy explains recording a recurring bill once so due expenses can be generated later.

### 9.2 Recurring-plan form

`Langganan baru` and `Ubah langganan` contain a scrolling form in this order:

| Field | Current control |
| --- | --- |
| `Nama langganan` | Required single-line name, used as generated-expense description |
| `Nominal tiap tagihan` | Positive rupiah amount |
| `Ditagih berapa sering?` | Side-by-side Bulanan/Mingguan options |
| Monthly billing date | Chips for 1–31, with a short-month explanation for dates above 28 |
| Weekly billing day | Seven weekday choices |
| `Jam berapa dicatat?` | 24-hour time picker |
| `Sampai kapan?` | Terus menerus or Sekian kali |
| Limited-charge count | Numeric field, minus/plus controls, and presets |
| `Kategori` | Expense-category chips plus category-management link |
| `Dibayar dari mana?` | Online/Tunai, then conditional bank chips and add-bank control |
| Preview | Next due date/time/amount and recurring or limited-plan explanation |
| Save | Mulai langganan or Simpan perubahan |

Monthly count presets are 3, 6, 12, and 24; weekly presets are 4, 12, 26, and 52. The fixed count is the plan's total number of charges, including those already made when editing. It cannot be smaller than charges already generated and is limited to 600. Preview text explains remaining charges, final due date, and remaining total where applicable. Unchanged edits disable saving.

A plan whose payment bank was dropped stalls until another bank is chosen, then catches up on missed due records. A plan moved with its closing bank is repointed to the destination. This distinction is relevant to account-removal UI.

### 9.3 Category management

`Kategori` has a back arrow, explanatory text distinguishing categories and tags, income/expense filter chips, and `Tambah kategori`. Category cards show the name plus built-in, personal, or archived status. Personal cards offer Ubah nama and Arsipkan/Aktifkan.

The add/rename dialog has one name field, save/cancel actions, and validation. Names are limited to 50 characters and cannot duplicate a category name within the same type. Archive status remains visible in the category list.

### 9.4 Attachment selection and viewing

Transactions can have up to **10 attachment images**. Source buttons are Kamera, Galeri, and PDF. Camera uses the external camera application, gallery uses Android's photo picker, and PDF uses the document picker. A PDF becomes individual page images; each page uses a slot in the attachment limit.

Selected attachments appear as horizontally scrolling rounded thumbnails with small remove controls. Tapping a thumbnail in a form opens a dark fitted-image preview that can be dismissed. While a file is being prepared, source actions are disabled and `Menyiapkan lampiran…` is shown. At the limit, the picker explains that an attachment must be removed before adding another.

In history, a small thumbnail makes receipts recognizable without opening every record. Expanded rows show a larger horizontal strip. Opening a saved attachment enters a black full-screen viewer with close/back, filename or photo/page label, position such as `2 dari 3`, and a share control.

The viewer supports pinch zoom up to 6×, dragging while zoomed, and double-tap toggling between the fitted image and approximately 2.5× zoom. Multiple attachments are selected with the bottom thumbnail rail. It does not currently swipe between images. Sharing opens the Android share sheet with the rendered image; a PDF page is shared as an image.

Missing images display a placeholder/message. Receipts are preserved while a transaction is recoverable in the bin. New-record attachments are staged until the record is saved; existing-record attachment changes save immediately.

### 9.5 Deleted-record bin

`Catatan terhapus` has subtitle `Disimpan 30 hari, lalu hilang permanen`. It combines deleted transactions and transfers, ordered by deletion time. Each uses a dimmed version of its usual row, followed by deletion date/time, remaining days, and a prominent `Pulihkan` button. The remaining-time label becomes red near expiration.

Restoring removes the item from the bin, restores its balance effect, and returns it to its original history date. An invalid linked-return restoration can show an explanation. An empty bin has a trash icon and recovery guidance.

Deleted recurring plans are internally retained temporarily and can be restored through their immediate undo snackbar, but they are not listed in this money-record bin. The page currently has no manual empty-bin or delete-now controls.

### 9.6 Data & backup

`Data & cadangan` has subtitle `Ekspor dan impor catatanmu`. Its summary card lists stored transaction count, opening-balance total, bank count, attachment count/approximate size if present, and deleted transaction count if present.

The Ekspor section offers an importable backup plus spreadsheet export. If there are attachments, the primary backup action is `Simpan cadangan (.zip)`, carrying records, configuration, and attachment images. Without attachments, it is `Simpan cadangan (.json)`. `Simpan spreadsheet (.csv)` exports one row per transaction for Excel or Google Sheets. CSV is not a full backup and cannot be imported back; it does not reproduce the transfer/plan/check configuration or image files.

The Impor section offers `Pilih berkas cadangan`, accepting JSON or ZIP. Matching IDs update existing records and other records are added; importing the same backup again does not simply duplicate every record. Opening balances and included configuration are restored. Binned records are excluded from export, and attachment files travel in ZIP backups.

All file actions open Android's system file picker for the user to select a destination or source. There is no custom cloud-storage account or automatic sync UI. Actions are disabled while work is in progress; a colored banner reports success or an import/export problem.

## 10. Fictional, consistent data for comparing UI designs

Use the same data in every proposed design so visual preference is not influenced by different numbers. This is invented demonstration data, not extracted personal financial history. Assume a snapshot at **14 October 2026, 14:00, Asia/Jakarta**. The current week is 12–18 October; the month is October.

### 10.1 Starting balances

| Account | Opening amount | Suggested identity color |
| --- | --- | --- |
| BCA | Rp 2.000.000 | Blue |
| Jago | Rp 1.000.000 | Violet |
| Dana | Rp 200.000 | Teal |
| Tunai | Rp 300.000 | Gold |
| Total opening balance | **Rp 3.500.000** | — |

### 10.2 October transaction records

| Occurred | Record | Category | Account | Amount | Description |
| --- | --- | --- | --- | --- | --- |
| 1 Oct, 09:00 | Income | Gaji | BCA | + Rp 5.000.000 | Gaji Oktober |
| 2 Oct, 08:00 | Generated expense | Langganan | BCA | - Rp 100.000 | YouTube Premium |
| 5 Oct, 08:00 | Generated expense | Langganan | Jago | - Rp 250.000 | Internet rumah |
| 8 Oct, 10:00 | Income | Pendapatan Lainnya | Jago | + Rp 750.000 | Pembayaran proyek desain |
| 10 Oct, 14:00 | Expense | Belanja | BCA | - Rp 300.000 | Sepatu kerja |
| 12 Oct, 08:00 | Expense | Operational | Jago | - Rp 120.000 | Transport kerja |
| 13 Oct, 16:00 | Expense | Jajan | Dana | - Rp 25.000 | Kopi sore |
| 14 Oct, 10:00 | Refund linked to Sepatu kerja | Belanja | BCA | + Rp 100.000 | Refund sebagian sepatu kerja |
| 14 Oct, 12:15 | Expense | Makan | Tunai | - Rp 45.000 | Makan siang di kantin |

Optional visual detail: give Sepatu kerja and Transport kerja the tag `Kerja`, the freelance income `Kerja, Proyek desain`, and the lunch a visible receipt thumbnail. Mark Transport kerja as entered later and subsequently edited, without changing its occurrence date.

### 10.3 Transfers

| Occurred | Route | Amount | Note |
| --- | --- | --- | --- |
| 11 Oct, 09:00 | BCA → Jago | Rp 500.000 | Dana operasional |
| 13 Oct, 09:00 | Jago → Tunai | Rp 200.000 | Uang pegangan |

### 10.4 Resulting displayed balances

| Account/pocket | Current balance |
| --- | --- |
| BCA | Rp 6.200.000 |
| Jago | Rp 1.680.000 |
| Dana | Rp 175.000 |
| Online | **Rp 8.055.000** |
| Tunai | **Rp 455.000** |
| Total | **Rp 8.510.000** |

### 10.5 Analytics and forecast values

| Measure | Current week, 12–18 Oct | October |
| --- | --- | --- |
| Earned income | Rp 0 | Rp 5.750.000 |
| Gross expenses | Rp 190.000 | Rp 840.000 |
| Returns received | Rp 100.000 | Rp 100.000 |
| Net expenses | Rp 90.000 | Rp 740.000 |
| Income minus net expenses | - Rp 90.000 | + Rp 5.010.000 |
| Transaction count, including return | 4 | 9 |

Current-week category amounts are Operational `Rp 120.000`, Makan `Rp 45.000`, Jajan `Rp 25.000`, and Belanja `- Rp 100.000`. This intentionally exercises a negative category amount. The latest transaction is the lunch at 12:15. Today's net movement is `+ Rp 55.000`. October's transfer volume is `Rp 700.000`, excluded from these income/expense totals.

Use three active monthly plans: YouTube Premium `Rp 100.000` on the 2nd, Internet rumah `Rp 250.000` on the 5th, and Claude `Rp 400.000` on the 20th. Their current monthly recurring cost is `Rp 750.000`, with `Rp 400.000` still to come this month and Claude next due on 20 October. The first two plans existed before their October due times; Claude's plan exists before its upcoming due date. Upcoming charges are forecasts and have not yet reduced the displayed current balance.

For a matched-marker mockup, use a balance check on 13 October at 20:00 with BCA `Rp 6.100.000`, Jago `Rp 1.680.000`, Dana `Rp 175.000`, and Tunai `Rp 500.000`. Those were the balances before the next day's refund and lunch. It creates no adjustment records. Display the later two records above that marker.

For separate state explorations, create alternative scenarios for a mismatched balance, paused plan, completed installment, missing account, full attachment limit, and rejected return. Do not silently add these scenarios to the baseline dataset's totals.

## 11. States an alternative UI should cover

| Area | Necessary states |
| --- | --- |
| Setup | Zero start, several pending banks, importing, invalid backup |
| Home | Fresh empty data, no records this week but older data, populated week/month, no active recurring bills |
| Amounts | Zero balance, negative balance, large rupiah figures, negative period/category net expenses |
| New record | Income, expense, cash, Online with one/many/no banks, validation errors, saving, keyboard visible |
| History | Collapsed/expanded row, long description, multiple tags, backdated/edited record, one/multiple/missing receipts |
| Periods | Current week, older populated week, empty intermediate week, oldest boundary, tag across all dates |
| Returns | Partial, multiple, fully returned, invalid amount/date, original expense unavailable |
| Banks | No banks, several banks, direct correction, additional/already-counted funding, close-and-drop/close-and-move |
| Transfer | No usable route, chosen route, swap, entire-balance shortcut, source warning, unchanged edit |
| Check | Blank vs zero, partial check, matched, mismatch reconciled, mismatch left open, expanded marker |
| Recurring bills | Active monthly/weekly, limited plan, paused, completed, extended, bank missing, catch-up |
| Attachments | Processing, limit reached, fitted preview, zoomed viewer, several pages, missing image |
| Bin | Empty, several records/transfers, nearly expired, restored, restore refused |
| Backup | JSON without images, ZIP with images, CSV export, processing, successful import, failure |

Design mobile layouts with readable large figures, long account/category names, text scaling, clear tap targets, keyboard clearance, and light/dark contrast. These are design requirements for alternatives; they are not claims that every current component has already been usability-tested.

## 12. What must remain clear in every redesign

1. Current balance, period cash flow, transfer volume, and recurring forecasts are different measures.
2. Online is an aggregate of tracked accounts; Tunai is the cash pocket.
3. Every new Online transaction identifies an account.
4. Opening balances do not inflate earned income.
5. Transfers preserve total funds and are distinguishable from income and expense.
6. Returns increase available funds and reduce net expenses without becoming earned income.
7. Expense lifetime net cost and the refund's effect in its receipt period are both understandable.
8. Recurring plans generate expenses; they do not independently subtract a second copy of the money.
9. A generated bill does not mean the app executed a payment or verified the payment with a bank.
10. Editing normally preserves occurrence time; changing the date is an explicit action.
11. Ordinary deletion is recoverable, and the 30-day limit and restore action are visible.
12. Balance-check markers describe verified scope and unresolved discrepancies; they are not spending records.
13. Direct account correction and reconciliation through a history record remain distinguishable.
14. Archived categories remain readable in old data.
15. Attachments remain recognizable in history and readable in the viewer.
16. Immediate attachment edits are disclosed if that behavior is retained.
17. CSV export and importable backup serve different purposes.
18. The assistant's current local-analysis status is accurately communicated.

## 13. Proposed UI directions for preference exploration

The following are **design proposals**, not descriptions of existing layouts. Each should use the same dataset and feature rules.

| Direction | Core visual/layout idea | Main tradeoff to compare |
| --- | --- | --- |
| A — Calm daily ledger | Spacious neutral background, compact balance summary, recent records near the top, restrained color, quiet forecasts/insights | Faster daily checking versus less analytics visible at once |
| B — Finance dashboard | Strong numerical hierarchy, a compact account overview, more visual period summaries, prominent recurring commitments | Better overview versus increased visual density |
| C — Accounts first | Account cards and cash dominate, quick transfer/check actions, history and analytics on separate destinations | Easier account management versus less immediate transaction context |
| D — Guided recording | Large primary recording action, conversational field labels, streamlined category/account selection, progressive detail | Easier entry versus more steps for experienced users |

Each direction may change navigation, including proposing bottom tabs, a dedicated analytics page, a task menu, or sheets. Clearly identify these as new interface structures. Preserve access to the full feature set and show how the existing routes map to the proposal.

Request **structurally different** options: alter information hierarchy, navigation, density, interaction patterns, and emphasis as well as color. Cosmetic variations alone will not reveal which interface the user prefers.

For an initial comparison, show each direction's Home, new-expense experience, and expanded history record at the same phone size. After a favorite emerges, expand it to account management, transfers, recurring bills, refunds, check/balance states, bin, backup, and onboarding.

Keep features such as budgets, savings goals, remote AI chat, notifications, bank synchronization, biometric locking, and new search/filter systems labeled as optional additions if proposed. They are not part of the current feature baseline.

## 14. Indonesian label glossary

| Label | Meaning for a design AI |
| --- | --- |
| Total Saldo | Combined tracked money balance |
| Saldo awal | Opening balance |
| Online | Aggregated tracked bank/e-wallet accounts |
| Tunai | Physical cash |
| Catat | Record a new money event |
| Catatan | Transaction record/note |
| Pemasukan | Earned income, except separately identified returned-expense inflows |
| Pengeluaran | Expense |
| Pengeluaran bersih | Expenses after returns received in the selected period |
| Selisih | Difference; in analytics, income minus net expenses; in checking, actual minus app balance |
| Analitik | Analytics |
| Mingguan / Bulanan | Weekly / monthly |
| Riwayat | Current-week transaction history on Home |
| Riwayat lengkap | Full history with week paging or tag view |
| Semua | All; opens full history on Home, or clears tag selection in full history |
| Ubah | Edit |
| Hapus | Delete/remove; exact consequences depend on the item type |
| Urungkan | Undo the recent action |
| Pulihkan | Restore from deleted records or backup, depending on context |
| Catatan terhapus | Deleted-record bin |
| Pindah dana | Record an internal transfer |
| Setor tunai / Tarik tunai | Cash deposit / cash withdrawal |
| Cek saldo | Compare tracked and actual balances |
| Saldo dicek | Historical balance-check marker |
| Koreksi saldo | Direct bank balance adjustment |
| Langganan | Recurring expense plans |
| Pengeluaran pasti tiap bulan | Active recurring monthly-cost figure |
| Jatuh tempo | Due date/time |
| Jeda / Lanjutkan | Pause / resume a recurring plan |
| Selesai / Perpanjang | Completed / extend a limited plan |
| Terus menerus / Sekian kali | Repeat indefinitely / fixed total charge count |
| Kelola kategori | Manage categories |
| Arsipkan / Aktifkan | Archive / reactivate a personal category |
| Nominal | Money amount |
| Keterangan | Required transaction description |
| Catatan pemeriksaan | Optional balance-check note |
| Lampiran | Receipt/photo/rendered invoice attachments |
| Kamera / Galeri / PDF | Attachment source controls |
| Data & cadangan | Data export and backup page |
| Simpan | Save |
| Sekarang / Sekarang saja | Now / reset a new entry to now |
| Dibuat / Dicatat menyusul / Pernah diubah | Created / recorded after its occurrence / previously edited |

## 15. Source basis and limits

This brief was checked against the current navigation, screen composables, shared components, themes, UI-state/view-model behavior, financial domain models, repository operations, and README. Where comments or README wording differed from executable behavior, this document follows the implementation. It is documentation for design exploration, not a proposed code change or a device-tested visual audit.

All current-screen descriptions above are meant to stand alone. The shorter companion prompt, `ui-exploration-prompt.md`, instructs another AI how to use this reference to produce comparable interface alternatives.
