# Architecture Decisions

Short, numbered records of decisions that change the shared kernel or contract surface.

| ADR | Status | Decision |
|---|---|---|
| [0001](0001-rust-kernel-cbor.md) | Accepted | Rust owns the trust-critical kernel; deterministic CBOR, CDDL, COSE, BLAKE3/Bao and a CBOR-LD interop projection form the machine truth layer |

## Rules

- One decision per record.
- State the context, the decision, the consequences and the rejected alternatives.
- A decision that changes a contract also changes `origin-contracts/` and adds a golden vector.
- Supersede rather than rewrite. Keep the old record for history.
- No calendar commitments. Exit criteria are evidence, not dates.
