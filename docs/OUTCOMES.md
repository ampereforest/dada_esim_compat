# Evidence ledger and final local image identities

This is a sanitized derived ledger, not raw device logs or a new acceptance run.
Later results supersede only the named earlier failure; no blanket retroactive PASS.

| Result | Established | Not established |
| --- | --- | --- |
| R1 | Exact build guard, host/reversal and actual loaded phone DEX; map persistence | Every OEM writer fenced; pSIM1 service |
| R3 v2 | B1 correction,32 model tests/94 worlds; bounded method scope/reversal | Global preservation PASS (historical failure waived), deterministic DEX/global deadlock freedom |
| Enabled bridge-v2 |122 targeted synthetic assertions; R1/R3 retained, no new service names | Safe unrestricted stock Settings route UI |
| Task A / refresh2 | Route/profile/rename leases, explicit restoration, recorded current registration | Download/last-disable/all-switch/crash-free/call/data-transfer acceptance |
| Permanent Java | recovery006/provider007, genuine lifecycle+protected handoff observed on integration boots | Every UID1000 process uniquely identified as system_server |
| Native correction |35 synthetic assertions; real-init eSIM→pSIM2→eSIM COMMITTED/fresh map-port; childless restart/no journal change/no replay | Fresh permanent reflash; temporary root glue independence |
| ART | Three fresh-j1 variants/six full loads,24 shared VDEX byte equality;42 mapped loads;26 services CLC refreshes | Complete historical cache closure/in-place data cache compatibility |
| fsverity | Independently checked full selected companions with original unsigned mode | Signed OEM trust |
| Corrected EROFS/super | fsck/full mounted content+metadata,482 pins/144 links,all LP copies/slots/ranges | Policy neverallows/OEM AVB/new-super hardware boot |
| Earlier clean-data boot | Owner reports Enforcing,zero modules,automatic Java handoff; old native failed env lookup | Assistant-witnessed flashing or corrected-image reflash |
| Personal source rebuild | Fresh upstream/submodule fetch and patch check; release/native four-ABI build; RSA4096/v2/v3/16KiB ZIP checks; Android unit-test sources compile | Byte-identical historical APK, Android-test execution, signer/update compatibility or new device acceptance |
| Route guard UNKNOWN fix | Switch to eSIM from the failing state (TeleService slot 1 `UNKNOWN`, empty pSIM2): provider probe passed, owner logged `UNKNOWN active_port_card=ABSENT -> ABSENT` twice, route committed, toggle ON, no banner, all 3 eSIM profiles listed; switch back to pSIM2 also committed | Android unit-test execution; behaviour on other boards/slot geometries |

## Final local files (not distributed here)

| File | Bytes | SHA256 |
| --- | ---: | --- |
| `super.img` | 11811160064 | `c8e5b6088b1696720205466849850591f8e6bfd69e4e0041b2520e5e151da174` |
| `product.img` | 607887360 | `bd9e8114246321bafe19fcdcc140bffe44d078f140f57cf192fbd0ed28e570ab` |
| `system_ext.img` | 877346816 | `dde2977a8a496e890124af675d6258dcd826c8cc446ba3bc1dac042c4b9eeb98` |
| `system.img` | 4970340352 | `b4872d0c076b69afd5ca4d4674e72ddf1e898455e0829e0cc30f015a4bb2e99f` |
| original `vbmeta.img` flags1 | Original bytes | `e439204fcdbacfe3427f874c23bc15f56f9f92b301828f71b41a6e15025e755d` |
| original `vbmeta_system.img` flags0 | Original bytes | `b2b50c50d9c1adf6b50c118f091867225c916524edbeeb8f9f595ef68e090a3c` |

Corrected native binary SHA256:
`c807026fbe23a5d3371b37ba535c8fbcd22b37f0d255a4bacf4ab85c07854f79`.
RC SHA256: `bcf296f4ff3b229cb41551fcacc2a7d101dba7d76cca67aae695d657a9cbd112`.
CIL SHA256: `2d9f58d0dc29914a5ddc10092e0942edb336040c9f9703f5d8c1708f71876855`.
These reference identities are not promises of compiler-byte reproduction.

Original images, rejected flags3 copies, prior failure receipts, authoritative LP
capture and latest independent final verification are retained locally. Final
verification must authenticate all six files and405504-byte prefix, not only super.
The first final verification passed image checks then hit a create-only bookkeeping
`FileExistsError`; failed evidence was retained. An authenticated atomic receipt
update and complete retry passed with empty stderr. This bookkeeping correction
does not prove any new device behavior.
