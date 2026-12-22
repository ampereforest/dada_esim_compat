import importlib.util
from pathlib import Path
import unittest


ROOT = Path(__file__).resolve().parents[1]


def metadata_module():
    spec = importlib.util.spec_from_file_location(
        "profile_metadata", ROOT / "scripts" / "profile_metadata.py"
    )
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


class ProfileMetadataTests(unittest.TestCase):
    def test_fresh_values_replace_unknown_cache(self):
        metadata = metadata_module()

        result = metadata.merge_metadata(
            {"phone_number": "Unknown", "network_types": "Unknown"},
            {"phone_number": "+1", "network_types": "5G/4G/3G/2G"},
        )

        self.assertEqual(result["phone_number"], "+1")
        self.assertEqual(result["network_types"], "5G/4G/3G/2G")

    def test_empty_fresh_values_preserve_saved_values(self):
        metadata = metadata_module()

        result = metadata.merge_metadata(
            {"phone_number": "+1", "network_types": "4G/3G/2G"},
            {"phone_number": "", "network_types": ""},
        )

        self.assertEqual(result["phone_number"], "+1")
        self.assertEqual(result["network_types"], "4G/3G/2G")

    def test_missing_values_are_unknown(self):
        metadata = metadata_module()

        result = metadata.merge_metadata({}, {})

        self.assertEqual(result, {"phone_number": "Unknown", "network_types": "Unknown"})


if __name__ == "__main__":
    unittest.main()
