<p align="center">
  <img src="./Logo.png" alt="Ledgedroid icon" width="256">
</p>

<h1 align="center">Ledgedroid</h1>

<p align="center">
  A small Android app for <a href="https://hledger.org">hledger</a> journals on your phone.
</p>

<p align="center">
  <a href="https://hledger.org/sponsor.html"><img src="https://img.shields.io/badge/Sponsor-hledger-ea4aaa?style=flat-square&logo=githubsponsors&logoColor=white" alt="Sponsor hledger"></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 8.0+">
  <a href="https://github.com/hnvy/ledgedroid/releases"><img src="https://img.shields.io/github/downloads/hnvy/ledgedroid/total?style=flat-square&logo=git&logoColor=white&label=Downloads" alt="Downloads"></a>
</p>

<p align="center">
  <a href="https://f-droid.org/packages/app.ledgedroid">
    <img src="https://fdroid.gitlab.io/artwork/badge/get-it-on.png"
         alt="Get it on F-Droid"
         height="80">
  </a>
</p>

## NOTE TO USER!
- Ledgedroid is based on hledger, which is free (beer and speech)
  software maintained by Simon et al. If Ledgedroid is useful to you,
  please consider [sponsoring
  hledger](https://hledger.org/sponsor.html).
  - Also consider giving a ⭐ (to help me get it accepted by F-Droid, Obtainium,
    etc. and hence giving you auto-update)
- Ledgedroid is not affiliated with hledger.
- You may find it useful to try out
  [Receiptdroid](https://github.com/hnvy/receiptdroid).
- The app icon was drawn using the beautiful
  [Aseprite](https://www.aseprite.org/). Buy it and you won't regret
  it!
- **In addition to GPL 3.0, finances generated from this project and
  its forks MUST go to hledger.**

## Is this... AI?

TL;DR mostly yes, and I'm sorry if it doesn't sit right with you. You're
welcome to take what you like from it and write your own version by
hand. It's all under GPL 3.0 :)

**Please note that Ledgedroid is not vibe-coded! Every design decision,
feature, and modifications was dictated by myself / other users. It is
probably why the app does not strike one as "AI slop".**

Besides, I'm not here to flog you anything... just sharing what I
think would be akin to "this helped me, maybe it'll help you too".

Longer version:

I used to love adding transactions to my hledger journal using my very
old vimscripts on phone.

That was until... I missed a few transactions, costing me an absolute
shed load of time to reconcile my ledger. ON MULTIPLE OCCASIONS! I
felt like I was looking for pennies in the sofa...

I work full-time and barely have bandwidth to learn Java / Kotlin to
make a half-decent app. I really tried to not succumb to the AI
pressure, but frankly the time lost reconciling was too much.

So anyway, with a bit of sample code / logic, I managed to get this.

I've been using it for some time and honestly... it's a joy.

Naturally, it's under the GPL 3.0 (+ finances must go to
hledger). Other than that, do what you want with it.

Is it a replacement to hledger? Absolutely not.

Will it save you time when adding transactions on-the-go whilst making
sure your balances are still not atrociously incorrect? Absolutely
yes*.

Any issues, please feel free to report.
<br>
<br>
<br>
Best wishes,

Harvey R., MD

## Quick glance

- Balance, forecast, balance sheet, income statement and budget
  reports, by period, with trend charts
- hledger queries like `desc:`, `amt:>100`, `tag:trip`, and many more
  typed straight into the filter
- Save commonly used reports/filters
- Set reminders for recurring payments and add them with **one click**
- A full entry form, an `hledger add`-style quick add, **templates**, a
  home screen **widget** and a **quick settings tile**
- Customisable **colours** for each account and its subaccounts
- Pin and hide accounts
- Keep your journal healthy with a **Check**
- **Rename** and **Recategorise** accounts, payees, and transactions
  rapidly
- Share text/SMS/notifications (eg from bank) and match transactions
  using RegEx patterns

<table>
  <tr>
    <td align="center" width="25%"><img src="./screenshots/Landing.png"><br><sub>Landing page</sub></td>
    <td align="center" width="25%"><img src="./screenshots/Account.png"><br><sub>Clicking on an account</sub></td>
    <td align="center" width="25%"><img src="./screenshots/Account_options.png"><br><sub>Account options</sub></td>
    <td align="center" width="25%"><img src="./screenshots/Filter_options.png"><br><sub>Filter options</sub></td>
  </tr>
</table>

<table align="center">
  <tr>
    <td align="center" width="25%"><img src="./screenshots/Settings.png"><br><sub>Settings page</sub></td>
    <td align="center" width="25%"><img src="./screenshots/Add.png"><br><sub>Add transaction form</sub></td>
    <td align="center" width="25%"><img src="./screenshots/QuickAdd.png"><br><sub>hledger-like quick add with an intelligent mode</sub></td>
  </tr>
</table>

<table align="center">
  <tr>
    <td align="center" width="50%"><img src="./screenshots/IncomeStatement.png"><br><sub>Income statement</sub></td>
    <td align="center" width="50%"><img src="./screenshots/Trends.png"><br><sub>Balance trend (by quarter)</sub></td>
  </tr>
</table>

## Comparison to other hledger apps

Ledgedroid has a lot of features. I can't say that I'm 'proud' of it, but it has certainly
helped me and I hope it helps you too.
* The other apps are great and fully deserve your donations.
* If Ledgedroid is useful to you, please consider [sponsoring hledger](https://hledger.org/sponsor.html).

| | **Ledgedroid** | **NanoLedger** | **MoLe** |
|---|---|---|---|
| **Purpose** | Viewer + editor focused on reports | Data-entry app | Android front end to hledger-web |
| **Where the data lives** | Local journal file, re-read when you return to the app (works with Syncthing, Dropbox etc.) | Local journal file | An hledger-web server |
| **Server need** | No; all offline | No; all offline | Yes (hledger-web 1.10 or 1.14+) |
| **Supported syntax** | Most of hledger's: periodic and auto posting rules, costs, assertions, virtual postings, `include`, `alias`, `apply account`, `P` prices, account types | ledger/hledger-like, not the full syntax | Whatever hledger-web parses, since hledger reads the file |
| **Balance reports** | `balance`, balance sheet, income statement, budget, multi-period columns, depth, `-H`, `-V`/`-X` valuation, `--forecast`, `--auto` | None; lists transactions only | Hierarchical account list with current balances (seems that reports are planned) |
| **Transaction list + search** | Per-account register with running balance, advanced In/Out split, advanced filters; search with hledger query terms | List of all transactions, search (including by amount) | Transaction list filtered by account name |
| **Adding transactions** | Full form, `hledger add`-style quick add, batch entry, amount arithmetic, autocomplete | Add form with autocomplete for payee, note and accounts | New-transaction form that auto-fills from earlier transactions |
| **Intelligent adding mode** | Feature-ful intelligent mode that allows for predictions and rapid completion of transactions | No | No |
| **Editing / deleting transactions** | Yes, except transactions with features the form can't show; one-tap status marking for any transaction; Undo | Yes | No (?) |
| **Templates + shortcuts** | Templates, home-screen widget, quick settings tile, app shortcuts, scheduled reminders, share a bank SMS into quick add (using RegEx!) | No, but some are planned | Templates matched against QR codes (clipboard and SMS matching planned) |
| **Journal maintenance** | Rename accounts, recategorise payees, journal health checks (`hledger check`-like) | No | Not applicable as it is done on the server |
| **Safety** | Automatic and scheduled backups, read-back check after every write, recovery copy if a write fails | No | Not applicable (hledger-web writes the file) |
| **Customisation** | Hide/pin accounts, saved reports, branch colours, amount bars, account types | Settings for different journal styles | Multiple profiles |
| **Min Android version** | 8.0 | 8.0 | 5.1 |

## Why no fancy graphs / stats?

I tried them, and they all looked ugly and generic and left too much
of a bad AI taste in my mouth.

Ledgedroid should do one thing, and one thing only.

## How to use it

- The main page shows all accounts and their respective balances. It's
  basically `hledger balance`.  For the income statement, balance
  sheet or budget, type `is` (`--incomestatement`), `bs`
  (`--balancesheet`) or `--budget` in the filter (see below). The
  starred **Income statement** chip shows `is` with one tap; tap it
  again to go back.
- There are "chips" at the top which allow you to sort and change the
  views as you please.
- The **Options** chips lets you do the following: apply auto postings
  (`--auto`), tree or list, balance at end of period (`-H`), show zero
  balances (`-E`), sort by amount (`-S`), convert to cost (`-B`), flip
  signs (`--invert`).
- There is a filter icon at the top (looks like a funnel). If you
  click it, a text area will appears allowing you to enter some common
  hledger commands (like `--incomestatement` or `is`, `--balancesheet`
  or `bs`, `--budget`). Tap ⓘ in it for a full list.
- **Saved reports** (⋮, or the starred chips above the report): save the
  current report, with its period, options and search, to come back to
  with one tap. The income statement comes as one.
- The magnifying glass is a search function. It searches every
  transaction, newest first. Plain words match descriptions, accounts,
  comments and amounts ("cafe", "4.50"); all the filter terms above
  work too.
- **Hiding accounts**: long-press › Hide removes an account and its
  subaccounts from every report and total (like `not:`). The bar
  showing the hidden count has **Show for now** / **Hide again**. **⋮ ›
  Hidden accounts…** manages the list: a switch and × per account, a
  switch for all, Unhide all (also in ⋮), a switch to turn off the
  bar, and **Keep hidden accounts in totals** (hides rows only; parents,
  totals and transaction lists still include them). The journal is NOT
  changed.
- **Pinning accounts**: long-press › **Pin to the top** lists an account
  under a star at the top of every report, with its total including
  subaccounts (per period, and with goals in the budget). In the tree
  it gets a star and a gold edge. Balance sheets and income statements
  only show pinned accounts that belong to them. **Hide pinned accounts
  at 0** (⋮ by the Pinned heading) omits those with nothing to show,
  and the heading counts them.
- Tap an account for its transactions with a running balance, and a
  transaction for its postings, comments, tags and journal text.
    - When an account has money going both ways in the period, buttons
      show one side, named by type: **In /
  Out** (assets), **Charges / Payments** (liabilities), **Spending /
  Refunds** (expenses), **Received / Reversed** (revenues), **Positive /
  Negative** (others), with counts. The total becomes that side's and
  the equivalent filter (`amt:<0`/`amt:>0`) is shown.
    - **Advanced filters** narrow the list by description or comment
      words, amount (at least/at most), status,
  other account, tag, currency and dates, with suggestions from the
  account's transactions. All must match; the total follows; **Clear**
  removes them. Sides and filters persist when you open a transaction
  and come back.
- **All transactions** (press on ⋮) shows every transaction in the
  journal, newest first, oldest first or as written in the file, with
  a filter box that takes the same words and terms as Search (`cafe`,
  `acct:food amt:>15`, `date:2026-10`, `tag:trip`). To keep a big
  journal quick, they're loaded a page at a time: choose how many
  (**25, 50, 100, 250, 500** at a time, remembered), and **Load more** for
  the next page.

## Adding, editing and deleting

Tap **+** to add a transaction. Fields autocomplete from the journal;
one amount can be left empty, and amounts can be sums (`12+8`) and
other basic arithmetics. It won't save until it balances. **✓✓** saves
and starts another.

**Quick add** (Settings) works like `hledger add`, one prompt at a time,
with Tab to cycle suggestions and Enter for defaults. Dates can be
`11-02`, `yesterday` or `-3`.

The transaction is appended to the end of the journal file, after a
blank line, in the journal's amount style, by default with the
amounts' decimal marks lined up at column 53:

    2026-10-27 Corner Cafe
        expenses:food:coffee                          $4.50
        assets:cash                                  $-4.50

The form's ⋮ menu changes this: turning off **Align amounts** puts a set
number of spaces after each account instead, and **Amount spacing…**
sets the number of spaces (at least two, so hledger can tell where the
account name ends) or the column, with a preview. **Write .00 on whole
amounts** (on by default) writes amounts at the commodity's usual
decimals, so `4` becomes `$4.00`; turned off, a whole amount (typed
with no decimals) stays whole, `$4`, while one with decimals still
gets the usual ones, `1.2` is `$1.20` (more decimals than usual are
kept). A calculated amount follows the same rule: whole if worked out
from whole amounts. Editing a transaction, and quick add, write it the
same way.

Tap a transaction to **Edit**, **Delete** or mark it **Pending** /
**Cleared**. Transactions with features the form can't represent (codes,
costs, assertions, virtual postings…) can be marked but not
edited. Changes are refused if the file changed elsewhere, and **Undo**
reverts the last one. Every write is verified, and the original is
restored if it fails.

**Templates** prefill the form; save from the form's ⋮, manage in the
main menu. Open the form from the widget, quick settings tile or app
shortcut.

In the form, Prices can be given with an amount (**@ Add a price** under
the amount).  This opens a Price field (`@ $1.10` is the price of each
unit, `@@ $99` of all of it; without `@`, of each); in quick add,
after the amount: `90 EUR @ $1.10`, `10 AAPL @@ $1500`. The
transaction balances at the price, so the amount left empty, or quick
add's amount that balances, is worked out at cost (`90 EUR @ $1.10`
balances with `$-99`).
  - Note that the prices are written after the amount, in the
    journal's style for their currency, and follow **Write .00 on whole
    amounts**; with **Align amounts**, the amounts still line up.
  - Transactions with prices can be edited, and a template keeps its
    prices. In Intelligent mode, a followed transaction's price comes
    with its amount. **Fields shown…** can hide the Add a price link; a
    price that's given always shows.

**Balance assertions** (`= $1,234.56`, and hledger's `==`, `=*`, `==*`)
work the same way: **= Assertion** under an amount in the form, or after
the amount (and price) in quick add, `$-12 = $943.00`. They're written
after the amount and price, read back to check, and transactions with
them can be edited. hledger checks them when it reads the journal; one
that doesn't hold shows as a warning (and in Journal health). An
assertion needs an amount written: without one, hledger would work the
amount out from it (a balance assignment), which the form doesn't do.

**Comments on accounts**: **; Comment** under an account in the form, or
`account ; comment` / `amount ; comment`in quick add, in any mode,
puts a comment on that posting's line (`payee ; comment` puts one on
the transaction). Editing a transaction shows the comments it has.

Under each posting, the links **@ Price · = Assertion · ; Comment** open
those fields; one that's filled in always shows, and **Fields shown…**
can hide each link.

To change or remove a transaction, tap it in an account's transaction
list, then **Edit** or **Delete**.  Editing rewrites only that
transaction's lines, in the format above, and deleting removes them
(and a blank line they leave doubled). Both refuse if the
transaction's lines have changed in the file since it was read, eg by
a sync, so reload first. Transactions with things the form can't
represent (codes, secondary dates, balance assignments (`=` with no
amount), virtual postings, per-posting status, lot prices, comments on
several lines) can't be edited in the app, and nothing can be changed
while auto postings are shown.

### **Intelligent mode**

This can be found in **Settings › Adding transactions**, and it makes
adding work like
[hledger-iadd](https://github.com/hpdeifel/hledger-iadd):

- In quick add, once there's a description, your most recent
  transaction with the same description (or else the same payee) is
  followed, and shown above the prompt: its next account is each
  account prompt's default, and its amount for that account each
  amount prompt's, as long as the new transaction still follows it
  (otherwise the amount that balances). Once the postings balance, no
  account is suggested, so Enter finishes.
- Suggestions match fuzzily and loosely and the most used come first:
  every word typed, anywhere (`cafe corner` finds Corner Cafe), or the
  starts of an account's parts (`e:f:c`, `efc` or `exfoco` find
  `expenses:food:coffee`). In quick add, the payee suggestions are
  whole descriptions, *most used* first.
- `text ; comment` adds a comment: to the transaction at the payee
  prompt, to the posting at an account or amount prompt.
- Before adding, a transaction just like one already in the journal
  (same date, description and postings) is pointed out.
- In the form, the same matching is used, and picking a payee while no
  accounts are entered fills them in from its last transaction, saying
  so under the payee.

## Extra bits

There are widgets which display the "add transaction" templates. There
are also Quick tiles to be added to the notification area.

## Backups

Choose the journal's folder in **Settings**. Options: regular backups, a
backup before each change (on by default), skip if unchanged, how many
to keep, and **Back up now**. Restore by copying a `.bak` file over the
journal.

## Reminders

You can give a template a schedule (Templates › ⋮ › Remind me…: every
N days, weeks or months, from a date). On the day, a notification
comes, unless a transaction with that payee is already in the journal;
tap it to add from the template (quick add or the form, as set). It's
in **Settings › Notifications**, checked a few times a day and when the
app opens.

## Sharing patterns

You can share a bank SMS, a notification's text or a note to
Ledgedroid, and quick add starts with the amount, currency, date and
payee it found as the first prompts' defaults. It knows common wording
(`charged $4.50 at Corner Cafe on 01/11/2026`, `INR 1,250.00 debited …
to SWIGGY on 31-Oct-26`); dates are read day first unless that can't
be a date, and currencies become the journal's own (`$` or
`USD`). **Settings › Share patterns** adds your own regular expressions,
tried first and in orderTheir named groups pick out each part of the transaction:
`(?<amount>…)`, `(?<currency>…)`, `(?<payee>…)`, `(?<date>…)`,
`(?<account>…)` and `(?<account2>…)` (the first account, and the
second, eg the bank), `(?<note>…)` (after the payee's `|`),
`(?<comment>…)`, `(?<tags>…)`, `(?<code>…)` (a reference, written
after the date as `(A1B2C3)`), and `(?<status>…)` (`*` or cleared, `!`
or pending). A group named `tag` and a name, like
`(?<tagCard>[0-9]{4})`, keeps a card's last four digits as the tag
`card:4821`. A pattern can also start from a template: what the
message captured (payee, note, comment, code, status, accounts,
amount) wins, and the template fills in the rest.

Amounts come in as money out (spending) unless the pattern says
**Amounts are money in** (refunds, salary): then the amount goes in
negative on the first account, and the second (the bank) balances
it. A `(?<credit>…)` group that matches, like
`(?<credit>CR|credited)`, turns the pattern's direction round. The
built-in reading knows money in too ("credited", "refund"…), and keeps
a card's last four digits (`card:4821`) and a reference number (as the
code). The **Try it** box shows what each message is read as,
direction included.

**Lookup tables** (in Share patterns, with a switch to turn them all
on or off) map a captured value to an account, so one pattern can
serve every card at a bank: a table reading the group `card` (from
`(?<card>[0-9]{4})`, or the card digits the built-in reading finds),
with rows `4821 → liabilities:visa` and `5678 → assets:current`, fills
Account 2 with the right paying account each time. A table reads any
named group (including tag groups like `tagCard`) and fills Account 1
or Account 2; values match ignoring case and spaces, whole (a row `21`
doesn't match `4821`). A looked-up account replaces what the group
captured, and wins over a template's account. Each table has its own
switch, and **Try it** shows what was looked up.

## Renaming and journal health

**Rename…** (long-press an account) renames it and its subaccounts
everywhere in the journal: postings, budget (`~`) and auto posting
rules, and account directives; pins, hiding and account types
follow. **Recategorise** (a payee's screen) moves that payee's postings
from one account to another. Both show every changed line first, and
offer Undo afterwards. Postings in included files, or written
differently through an `alias` or `apply account`, are listed rather
than changed.

**Journal health** (press on ⋮), like `hledger check`: accounts used but not
declared, payees not declared (once the journal declares some), dates
out of order within each file, and failed balance
assertions. **Declare** (or Declare all) adds the `account` or `payee`
directives after the existing ones, shown first; the others open the
transaction to fix.

## Journal support

Supported: `include`; market prices and
valuation (`-V`, `-X`); periodic rules (`~`) and auto posting
rules (`=`, with `*N` and `%account`, applied in order as in hledger);
transaction status, codes, secondary dates and comments; one inferred
amount per transaction, `@`/`@@` costs, `= == =* ==*` assertions and
assignments, `(virtual)` and `[balanced virtual]` postings; either
decimal mark, digit groups, left/right and quoted commodity symbols;
`account` (with `type:`), `commodity` (with `format`), `payee`,
`decimal-mark`, `D`, `Y`/`year`, `alias`, `apply account` and
`comment` directives. Comment lines under a posting belong to it. Query
terms: account patterns, `acct:`, `desc:`, `payee:`, `cur:`, `status:`,
`date:`, `amt:`, `tag:`, `depth:`, `not:` (not `date2:`, `code:`,
`real:`, `expr:` and the like).

Included files are read once the journal's folder is chosen in
**Settings › Included files** (Android only lets an app read files
it's given). Paths follow from the including file's folder, with `*`
and `?` in the last part; `apply account` and comment blocks end with
their file, as in hledger. Included files are read, not changed: their
transactions show everywhere, but edit them where they are.

Not supported: lots, timeclock and timedot.
