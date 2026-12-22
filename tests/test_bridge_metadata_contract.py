from pathlib import Path
import unittest


ROOT = Path(__file__).resolve().parents[1]
PATCH = ROOT / "patches" / "openeuicc-dada.patch"


class BridgeMetadataContractTests(unittest.TestCase):
    def test_bridge_enriches_only_active_profiles_with_cached_metadata_fields(self):
        source = PATCH.read_text(encoding="utf-8")

        self.assertIn("private fun populateProfileTelephonyMetadata", source)
        self.assertIn('putString("phone_number",', source)
        self.assertIn('putString("network_types",', source)
        self.assertIn(
            'if (activeSlot != -1) populateProfileTelephonyMetadata(row, p.iccid)',
            source,
        )


if __name__ == "__main__":
    unittest.main()
