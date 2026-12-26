# ProjectPos_2026

A single-register supermarket checkout for cash sales and receipt-based returns.
Each price includes tax. Quantities are whole units and prices are stored in fen.
The initial scope is a local classroom demonstration with six products.

## Acceptance plan

| Checkpoint | Story | Points | Acceptance condition |
| --- | --- | ---: | --- |
| S1.1 | A1 | 3 | Repeated scans accumulate without exceeding stock. |
| S1.2 | A2 | 3 | Cash covers the total or the sale stays open. |
| S1.3 | A3 | 2 | A paid sale issues a receipt and reduces inventory once. |
| S2.1 | B1 | 2 | A sale receipt identifies the original price and available units. |
| S2.2 | B2 | 3 | A partial return restores only accepted units and limits later refunds. |
| S2.3 | B3 | 3 | The cashier can complete both flows, inspect a receipt and restart. |

The three checkpoints per sprint are ordered work packages. The proposed timebox is
three days per sprint. Git records actual implementation checkpoints only.

## Build and run

Use JDK 17 or later. No downloads, services or third-party packages are required.

- Windows: double-click Demo.cmd for a fresh recording session or Run.cmd for persistent data.
- Test.cmd runs the 30 checks and the Swing walkthrough. The five screenshots go to build/screens.
- Other systems: run the commands below from the project directory.

```sh
mkdir -p build
javac --release 17 -encoding UTF-8 -d build src/pos/*.java test/pos/*.java
java -cp build pos.Checks
java -Djava.awt.headless=true -cp build pos.Walkthrough
java -cp build pos.Main --demo
```

Without --demo, transactions are stored in data/ledger.bin in the working directory.
Demo sessions use a new temporary directory on every launch. A lock prevents two copies
from writing to the same register. The file is a local teaching example. It needs a file
system that supports atomic moves. Avoid editing it or changing the six opening quantities.

## Reproduce a cash sale and return

1. Click + 1 next to Whole milk twice and Wheat bread once. The total is CNY 13.00.
2. Enter 10 and press Take payment. The till reports a shortage of 3.00. Replace 10
   with 20 and try again. S0001 shows change of 7.00 and milk stock falls to 10.
3. Press Start return with S0001 selected. Add one milk and confirm the cash refund.
   R0001 pays 3.50, leaving 9.50 net cash and 11 cartons.
4. Start another return on S0001. Try adding milk twice. The second click is rejected.
   Click Cancel basket to leave the first requested unit unposted.
5. Select a saved ID under History and click View receipt to reopen it.

## Design

PosView handles display and user input. Register coordinates the current Basket.
Line and Ticket represent immutable amounts and transaction records. Ledger calculates
availability from saved sales and returns. StoreFile replaces the snapshot before
Ledger publishes any change. Money converts between yuan text and integer fen.
The prototype assumes resellable units and a valid sale receipt. Card processing,
physical receipt printing and concurrent registers are outside the scope.
