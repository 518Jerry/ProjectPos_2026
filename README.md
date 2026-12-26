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
